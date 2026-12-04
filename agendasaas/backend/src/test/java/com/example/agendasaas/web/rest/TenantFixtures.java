package com.example.agendasaas.web.rest;

import com.example.agendasaas.domain.*;
import com.example.agendasaas.domain.enumeration.BookingStatus;
import com.example.agendasaas.domain.enumeration.MemberRole;
import com.example.agendasaas.domain.enumeration.Weekday;
import com.example.agendasaas.repository.UserRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Test data for the tenancy tests. These tests are not @Transactional on purpose: the filter is applied when a
 * Hibernate session opens, so what matters is what each request sees after the data is committed. Fixtures are
 * written without a token, which the test configuration treats as the root tenant (no filtering).
 */
class TenantFixtures {

    static final String PASSWORD = "a-long-test-password";

    private final EntityManager em;
    private final TransactionTemplate tx;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private int counter;

    TenantFixtures(EntityManager em, PlatformTransactionManager transactionManager, UserRepository users, PasswordEncoder encoder) {
        this.em = em;
        this.tx = new TransactionTemplate(transactionManager);
        this.users = users;
        this.encoder = encoder;
    }

    <T> T inTx(Supplier<T> work) {
        return tx.execute(status -> work.get());
    }

    void inTx(Runnable work) {
        tx.executeWithoutResult(status -> work.run());
    }

    /** Everything one company owns, by id. */
    record World(Long company, Long branch, Long employee, Long service, Long customer, Long booking, Long hours) {}

    Long company(String name) {
        return inTx(() -> {
            Company company = new Company().name(name).slug("slug-" + (++counter) + "-" + System.nanoTime() % 100000).timezone("America/Argentina/Buenos_Aires").active(true);
            em.persist(company);
            return company.getId();
        });
    }

    /** A real account (password hashed) that works for the company with the given role. Returns its login. */
    String member(Long companyId, String login, MemberRole role) {
        inTx(() -> {
            User user = users.findOneByLogin(login).orElseGet(() -> {
                User created = UserResourceIT.createEntity();
                created.setLogin(login);
                created.setPassword(encoder.encode(PASSWORD));
                created.setActivated(true);
                return users.save(created);
            });
            em.persist(new Membership().role(role).active(true).company(em.getReference(Company.class, companyId)).user(user));
        });
        return login;
    }

    /** An account with no membership at all. */
    String loner(String login) {
        inTx(() ->
            users.findOneByLogin(login).orElseGet(() -> {
                User created = UserResourceIT.createEntity();
                created.setLogin(login);
                created.setPassword(encoder.encode(PASSWORD));
                created.setActivated(true);
                return users.save(created);
            })
        );
        return login;
    }

    World world(Long companyId, String label) {
        return inTx(() -> {
            Company company = em.getReference(Company.class, companyId);
            Branch branch = new Branch().name(label + " branch").company(company);
            em.persist(branch);
            Employee employee = new Employee().displayName(label + " employee").active(true).company(company).branch(branch);
            em.persist(employee);
            ServiceOffering service = new ServiceOffering().name(label + " service").durationMinutes(30).price(new BigDecimal("10.00")).active(true).company(company);
            em.persist(service);
            Customer customer = new Customer().fullName(label + " customer").company(company);
            em.persist(customer);
            WorkingHours hours = new WorkingHours().weekday(Weekday.MONDAY).startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(18, 0)).company(company).employee(employee);
            em.persist(hours);
            Booking booking = new Booking()
                .startAt(Instant.parse("2030-01-07T12:00:00Z"))
                .endAt(Instant.parse("2030-01-07T12:30:00Z"))
                .status(BookingStatus.CONFIRMED)
                .company(company)
                .branch(branch)
                .employee(employee)
                .service(service)
                .customer(customer);
            em.persist(booking);
            return new World(companyId, branch.getId(), employee.getId(), service.getId(), customer.getId(), booking.getId(), hours.getId());
        });
    }

    /** What is stored for an entity, read as root (no filtering). Null when the row does not exist. */
    <T> T stored(Class<T> type, Long id) {
        return inTx(() -> {
            em.clear();
            return em.find(type, id);
        });
    }

    <T> List<T> all(Class<T> entity) {
        return inTx(() -> {
            em.clear();
            return em.createQuery("select e from " + entity.getSimpleName() + " e order by e.id", entity).getResultList();
        });
    }

    long count(Class<?> entity) {
        return inTx(() -> em.createQuery("select count(e) from " + entity.getSimpleName() + " e", Long.class).getSingleResult());
    }

    List<Long> idsOf(Class<?> entity) {
        return inTx(() -> em.createQuery("select e.id from " + entity.getSimpleName() + " e order by e.id", Long.class).getResultList());
    }

    /** Removes everything the tenancy tests commit, children first. */
    void clean() {
        inTx(() -> {
            for (String entity : List.of("Booking", "WorkingHours", "Customer", "ServiceOffering", "Employee", "Branch", "Membership", "Company")) {
                em.createQuery("delete from " + entity).executeUpdate();
            }
            em.createQuery("delete from User u where u.login like 'tn-%'").executeUpdate();
        });
    }
}
