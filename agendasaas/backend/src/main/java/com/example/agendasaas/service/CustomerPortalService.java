package com.example.agendasaas.service;

import com.example.agendasaas.domain.Booking;
import com.example.agendasaas.domain.Company;
import com.example.agendasaas.domain.Customer;
import com.example.agendasaas.domain.Employee;
import com.example.agendasaas.domain.ServiceOffering;
import com.example.agendasaas.domain.enumeration.BookingStatus;
import com.example.agendasaas.domain.enumeration.Weekday;
import com.example.agendasaas.repository.BookingRepository;
import com.example.agendasaas.repository.BranchRepository;
import com.example.agendasaas.repository.CompanyRepository;
import com.example.agendasaas.repository.CustomerRepository;
import com.example.agendasaas.repository.EmployeeRepository;
import com.example.agendasaas.repository.ServiceOfferingRepository;
import com.example.agendasaas.repository.WorkingHoursRepository;
import com.example.agendasaas.security.SecurityUtils;
import com.example.agendasaas.security.TenantMismatchException;
import com.example.agendasaas.security.TenantResolver;
import com.example.agendasaas.service.FreeSlots.Busy;
import com.example.agendasaas.service.FreeSlots.Window;
import com.example.agendasaas.service.dto.CatalogDTO;
import com.example.agendasaas.service.dto.MyBookingDTO;
import com.example.agendasaas.service.dto.NewBookingRequest;
import com.example.agendasaas.service.dto.PublicCompanyDTO;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * What a customer can do in their own company: look at the catalogue, find a free slot, book it, list and cancel
 * their bookings. Every query goes through the tenant filter, so another company's rows do not exist here; what is
 * left to check is that a booking belongs to this customer.
 */
@Service
@Transactional
public class CustomerPortalService {

    private final CompanyRepository companies;
    private final BranchRepository branches;
    private final EmployeeRepository employees;
    private final ServiceOfferingRepository offerings;
    private final WorkingHoursRepository hours;
    private final BookingRepository bookings;
    private final CustomerRepository customers;
    private final BookingService bookingService;
    private final TenantResolver tenants;
    private final TenantGuard guard;
    private final Clock clock;

    public CustomerPortalService(
        CompanyRepository companies,
        BranchRepository branches,
        EmployeeRepository employees,
        ServiceOfferingRepository offerings,
        WorkingHoursRepository hours,
        BookingRepository bookings,
        CustomerRepository customers,
        BookingService bookingService,
        TenantResolver tenants,
        TenantGuard guard,
        Clock clock
    ) {
        this.companies = companies;
        this.branches = branches;
        this.employees = employees;
        this.offerings = offerings;
        this.hours = hours;
        this.bookings = bookings;
        this.customers = customers;
        this.bookingService = bookingService;
        this.tenants = tenants;
        this.guard = guard;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public CatalogDTO catalog() {
        return new CatalogDTO(
            PublicCompanyMapper.toDto(company()),
            branches.findAll().stream().map(b -> new CatalogDTO.Branch(b.getId(), b.getName(), b.getAddress())).toList(),
            employees
                .findAll()
                .stream()
                .filter(e -> Boolean.TRUE.equals(e.getActive()))
                .map(e -> new CatalogDTO.Professional(e.getId(), e.getDisplayName(), e.getBranch() == null ? null : e.getBranch().getId()))
                .toList(),
            offerings
                .findAll()
                .stream()
                .filter(s -> Boolean.TRUE.equals(s.getActive()))
                .map(s -> new CatalogDTO.Service(s.getId(), s.getName(), s.getDurationMinutes(), s.getPrice()))
                .toList()
        );
    }

    @Transactional(readOnly = true)
    public List<Instant> availability(Long serviceId, Long professionalId, LocalDate date) {
        return freeStarts(activeProfessional(professionalId), activeService(serviceId), date);
    }

    public MyBookingDTO book(NewBookingRequest request) {
        Customer customer = currentCustomer();
        Employee professional = activeProfessional(request.professionalId());
        ServiceOffering service = activeService(request.serviceId());
        LocalDate day = request.startAt().atZone(zone()).toLocalDate();
        if (!freeStarts(professional, service, day).contains(request.startAt())) {
            throw new ConflictException("That time is not available.");
        }
        Booking booking = new Booking()
            .startAt(request.startAt())
            .endAt(request.startAt().plus(Duration.ofMinutes(service.getDurationMinutes())))
            .status(BookingStatus.PENDING)
            .company(guard.companyReference(tenants.resolveCurrentTenantIdentifier()))
            .branch(professional.getBranch())
            .employee(professional)
            .service(service)
            .customer(customer);
        return toDto(bookingService.create(booking));
    }

    @Transactional(readOnly = true)
    public List<MyBookingDTO> mine() {
        return bookings.findOfCustomer(currentCustomer().getId()).stream().map(CustomerPortalService::toDto).toList();
    }

    public MyBookingDTO cancel(Long id) {
        Long customerId = currentCustomer().getId();
        Booking booking = bookings
            .findById(id)
            .filter(b -> b.getCustomer() != null && customerId.equals(b.getCustomer().getId()))
            .orElseThrow(() -> new ResourceNotFoundException("Unknown booking"));
        boolean open = booking.getStatus() == BookingStatus.PENDING || booking.getStatus() == BookingStatus.CONFIRMED;
        if (!open || !booking.getStartAt().isAfter(clock.instant())) {
            throw new ConflictException("This booking can no longer be cancelled.");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        return toDto(bookings.saveAndFlush(booking));
    }

    private List<Instant> freeStarts(Employee professional, ServiceOffering service, LocalDate date) {
        ZoneId zone = zone();
        List<Window> windows = hours
            .findByEmployeeIdAndWeekday(professional.getId(), Weekday.valueOf(date.getDayOfWeek().name()))
            .stream()
            .map(h -> new Window(h.getStartTime(), h.getEndTime()))
            .toList();
        List<Busy> busy = bookings
            .findActiveBetween(professional.getId(), date.atStartOfDay(zone).toInstant(), date.plusDays(1).atStartOfDay(zone).toInstant())
            .stream()
            .map(b -> new Busy(b.getStartAt(), b.getEndAt()))
            .toList();
        return FreeSlots.compute(date, zone, windows, busy, service.getDurationMinutes(), clock.instant());
    }

    private Employee activeProfessional(Long id) {
        return employees.findById(id).filter(e -> Boolean.TRUE.equals(e.getActive())).orElseThrow(() -> new UnknownReferenceException("booking", "professional"));
    }

    private ServiceOffering activeService(Long id) {
        return offerings.findById(id).filter(s -> Boolean.TRUE.equals(s.getActive())).orElseThrow(() -> new UnknownReferenceException("booking", "service"));
    }

    private Customer currentCustomer() {
        String login = SecurityUtils.getCurrentUserLogin().orElseThrow(TenantMismatchException::new);
        return customers.findOneByUserLogin(login).orElseThrow(() -> new ResourceNotFoundException("Unknown customer"));
    }

    private Company company() {
        Long id = tenants.resolveCurrentTenantIdentifier();
        if (id == null || id <= 0) {
            throw new TenantMismatchException();
        }
        return companies.findById(id).orElseThrow(TenantMismatchException::new);
    }

    private ZoneId zone() {
        return ZoneId.of(company().getTimezone());
    }

    private static MyBookingDTO toDto(Booking b) {
        return new MyBookingDTO(
            b.getId(),
            b.getStartAt(),
            b.getEndAt(),
            b.getStatus(),
            b.getService().getName(),
            b.getEmployee().getDisplayName(),
            b.getBranch() == null ? null : b.getBranch().getName()
        );
    }

    /** Kept here so the public and the member views of the brand cannot drift apart. */
    static final class PublicCompanyMapper {

        private PublicCompanyMapper() {}

        static PublicCompanyDTO toDto(Company c) {
            return new PublicCompanyDTO(
                c.getName(),
                c.getSlug(),
                c.getTimezone(),
                c.getBrandColor() == null ? BrandRules.DEFAULT_COLOR : c.getBrandColor(),
                c.getRadiusPx() == null ? BrandRules.DEFAULT_RADIUS : c.getRadiusPx()
            );
        }
    }
}
