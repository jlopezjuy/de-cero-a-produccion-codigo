import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { Api } from '../api/api';
import { createBooking } from '../api/fn/booking-resource/create-booking';
import { getAllBookings } from '../api/fn/booking-resource/get-all-bookings';
import { partialUpdateBooking } from '../api/fn/booking-resource/partial-update-booking';
import { getAllBranches } from '../api/fn/branch-resource/get-all-branches';
import { createCustomer } from '../api/fn/customer-resource/create-customer';
import { getAllCustomers } from '../api/fn/customer-resource/get-all-customers';
import { getAllEmployees } from '../api/fn/employee-resource/get-all-employees';
import { getAllServiceOfferings } from '../api/fn/service-offering-resource/get-all-service-offerings';
import { BookingDto, BranchDto, CustomerDto, EmployeeDto, ServiceOfferingDto } from '../api/models';
import { BookingStatus, STATUS_ICON, STATUS_LABEL, nextStatuses } from '../core/booking-status';
import { addDays, dayRange, formatTime, toInstant, todayIn } from '../core/schedule';
import { ThemeService } from '../core/theme.service';

const ACTION_LABEL: Record<BookingStatus, string> = {
  PENDING: 'Dejar pendiente',
  CONFIRMED: 'Confirmar',
  COMPLETED: 'Marcar atendida',
  NO_SHOW: 'No vino',
  CANCELLED: 'Cancelar',
};

const FIELD = 'mt-1 w-full rounded-brand border border-line bg-card px-3 py-2 focus-visible:outline-2 focus-visible:outline-brand';

/** The agenda of a branch for one day (CU6) and the form to add a booking. Hours are those of the company, not the browser's. */
@Component({
  selector: 'as-agenda-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section aria-labelledby="agenda-title">
      <div class="flex flex-wrap items-end gap-4">
        <h1 id="agenda-title" class="mr-auto text-3xl font-semibold tracking-tight">Agenda</h1>

        <label class="text-sm font-bold">Sucursal
          <select name="branch" class="{{ field }} min-w-40" (change)="chooseBranch($any($event.target).value)">
            @for (b of branches(); track b.id) {
              <option [value]="b.id" [selected]="b.id === branchId()">{{ b.name }}</option>
            }
          </select>
        </label>

        <div class="flex items-end gap-2">
          <button type="button" class="rounded-brand border border-line bg-card px-3 py-2 font-semibold hover:bg-brand-soft" (click)="moveDay(-1)" aria-label="Día anterior">←</button>
          <label class="text-sm font-bold">Día
            <input name="date" type="date" class="{{ field }}" [value]="date()" (input)="chooseDate($any($event.target).value)" />
          </label>
          <button type="button" class="rounded-brand border border-line bg-card px-3 py-2 font-semibold hover:bg-brand-soft" (click)="moveDay(1)" aria-label="Día siguiente">→</button>
          <button type="button" class="rounded-brand border border-line bg-card px-3 py-2 font-semibold hover:bg-brand-soft" (click)="today()">Hoy</button>
        </div>
      </div>

      <ul class="mt-6 divide-y divide-line rounded-brand border border-line bg-card" data-testid="bookings">
        @for (b of bookings(); track b.id) {
          <li data-booking class="flex flex-wrap items-center gap-x-6 gap-y-2 px-4 py-3">
            <p class="w-40 whitespace-nowrap text-lg font-semibold tabular-nums">{{ time(b.startAt) }}<span class="text-ink-soft"> – {{ time(b.endAt) }}</span></p>
            <div class="min-w-48 flex-1">
              <p class="font-bold">{{ b.customer.fullName }}</p>
              <p class="text-ink-soft">{{ b.service.name }} · {{ b.employee.displayName }}</p>
            </div>
            <span class="chip chip-{{ b.status }}"><span aria-hidden="true">{{ icon(b.status) }}</span>{{ label(b.status) }}</span>
            <div class="flex gap-2">
              @for (next of nextOf(b.status); track next) {
                <button type="button" [attr.data-status]="next" [disabled]="busy()" class="rounded-brand border border-line bg-card px-3 py-1.5 text-sm font-semibold hover:bg-brand-soft disabled:opacity-60 focus-visible:outline-2 focus-visible:outline-brand" (click)="setStatus(b, next)">{{ action(next) }}</button>
              }
            </div>
          </li>
        } @empty {
          <li class="px-4 py-8 text-center text-ink-soft" data-testid="empty">{{ loading() ? 'Cargando…' : 'No hay reservas este día en esta sucursal.' }}</li>
        }
      </ul>
    </section>

    <section class="mt-10" aria-labelledby="new-title">
      <h2 id="new-title" class="text-xl font-semibold">Nueva reserva</h2>
      <form data-testid="new-booking" class="mt-3 grid gap-4 rounded-brand border border-line bg-card p-4 sm:grid-cols-2 lg:grid-cols-5" (submit)="submit($event)" novalidate>
        <label class="text-sm font-bold">Cliente
          <select name="customer" class="{{ field }}" (change)="customerId.set(toId($any($event.target).value))">
            <option value="">Elegir…</option>
            @for (c of customers(); track c.id) {
              <option [value]="c.id" [selected]="c.id === customerId()">{{ c.fullName }}</option>
            }
          </select>
        </label>
        <label class="text-sm font-bold">Servicio
          <select name="service" class="{{ field }}" (change)="serviceId.set(toId($any($event.target).value))">
            <option value="">Elegir…</option>
            @for (s of services(); track s.id) {
              <option [value]="s.id" [selected]="s.id === serviceId()">{{ s.name }} ({{ s.durationMinutes }} min)</option>
            }
          </select>
        </label>
        <label class="text-sm font-bold">Profesional
          <select name="employee" class="{{ field }}" (change)="employeeId.set(toId($any($event.target).value))">
            <option value="">Elegir…</option>
            @for (e of employeesOfBranch(); track e.id) {
              <option [value]="e.id" [selected]="e.id === employeeId()">{{ e.displayName }}</option>
            }
          </select>
        </label>
        <label class="text-sm font-bold">Hora
          <input name="time" type="time" step="300" class="{{ field }}" [value]="time_()" (input)="time_.set($any($event.target).value)" />
        </label>
        <div class="flex items-end">
          <button type="submit" [disabled]="busy()" class="w-full rounded-brand bg-brand px-4 py-2.5 font-bold text-white hover:opacity-90 disabled:opacity-60 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand">Reservar</button>
        </div>
      </form>

      <form data-testid="new-customer" class="mt-3 flex flex-wrap items-end gap-3 text-sm" (submit)="addCustomer($event)" novalidate>
        <label class="font-bold">¿Cliente nuevo?
          <input name="customer-name" class="{{ field }}" placeholder="Nombre y apellido" [value]="newCustomerName()" (input)="newCustomerName.set($any($event.target).value)" />
        </label>
        <label class="font-bold">Teléfono
          <input name="customer-phone" class="{{ field }}" [value]="newCustomerPhone()" (input)="newCustomerPhone.set($any($event.target).value)" />
        </label>
        <button type="submit" class="rounded-brand border border-line bg-card px-3 py-2 font-semibold hover:bg-brand-soft">Agregar cliente</button>
      </form>

      @if (message()) {
        <p role="alert" class="mt-4 rounded-brand border border-terracotta-ink bg-white px-3 py-2 text-terracotta-ink">{{ message() }}</p>
      }
    </section>
  `,
})
export class AgendaPage implements OnInit {
  private readonly api = inject(Api);
  private readonly theme = inject(ThemeService);
  private requestNumber = 0;

  protected readonly field = FIELD;
  protected readonly date = signal(todayIn(this.theme.timeZone()));
  protected readonly branches = signal<BranchDto[]>([]);
  protected readonly employees = signal<EmployeeDto[]>([]);
  protected readonly services = signal<ServiceOfferingDto[]>([]);
  protected readonly customers = signal<CustomerDto[]>([]);
  protected readonly bookings = signal<BookingDto[]>([]);
  protected readonly branchId = signal<number | null>(null);
  protected readonly loading = signal(true);
  protected readonly busy = signal(false);
  protected readonly message = signal<string | null>(null);

  protected readonly customerId = signal<number | null>(null);
  protected readonly serviceId = signal<number | null>(null);
  protected readonly employeeId = signal<number | null>(null);
  protected readonly time_ = signal('');
  protected readonly newCustomerName = signal('');
  protected readonly newCustomerPhone = signal('');

  protected readonly employeesOfBranch = computed(() => this.employees().filter(e => e.branch.id === this.branchId() && e.active));

  async ngOnInit() {
    const [branches, employees, services, customers] = await Promise.all([
      this.api.invoke(getAllBranches),
      this.api.invoke(getAllEmployees, { size: 200 }),
      this.api.invoke(getAllServiceOfferings),
      this.api.invoke(getAllCustomers, { size: 200, sort: ['fullName,asc'] }),
    ]);
    this.branches.set(branches);
    this.employees.set(employees);
    this.services.set(services.filter(s => s.active));
    this.customers.set(customers);
    this.branchId.set(branches[0]?.id ?? null);
    await this.reload();
  }

  protected toId = (value: string) => (value ? Number(value) : null);
  protected time = (instant: string) => formatTime(instant, this.theme.timeZone());
  protected label = (status: BookingStatus) => STATUS_LABEL[status];
  protected icon = (status: BookingStatus) => STATUS_ICON[status];
  protected action = (status: BookingStatus) => ACTION_LABEL[status];
  protected nextOf = (status: BookingStatus) => nextStatuses(status);

  protected async chooseBranch(value: string) {
    this.branchId.set(Number(value));
    this.employeeId.set(null);
    await this.reload();
  }

  protected async chooseDate(value: string) {
    if (!value) return;
    this.date.set(value);
    await this.reload();
  }

  protected moveDay(days: number) {
    return this.chooseDate(addDays(this.date(), days));
  }

  protected today() {
    return this.chooseDate(todayIn(this.theme.timeZone()));
  }

  /** Loads the day of the selected branch. Only the answer to the latest question is kept. */
  private async reload() {
    const branch = this.branchId();
    if (branch === null) {
      this.loading.set(false);
      return;
    }
    const mine = ++this.requestNumber;
    this.loading.set(true);
    const { from, to } = dayRange(this.date(), this.theme.timeZone());
    try {
      const found = await this.api.invoke(getAllBookings, { 'branchId.equals': branch, 'startAt.greaterThanOrEqual': from, 'startAt.lessThan': to, size: 200, sort: ['startAt,asc'] });
      if (mine === this.requestNumber) this.bookings.set(found);
    } finally {
      if (mine === this.requestNumber) this.loading.set(false);
    }
  }

  protected async setStatus(booking: BookingDto, status: BookingStatus) {
    this.busy.set(true);
    this.message.set(null);
    try {
      const updated = await this.api.invoke(partialUpdateBooking, { id: booking.id!, body: { id: booking.id, status } as BookingDto });
      this.bookings.update(list => list.map(b => (b.id === updated.id ? updated : b)));
    } catch {
      this.message.set('No pudimos cambiar el estado. Probá de nuevo.');
    } finally {
      this.busy.set(false);
    }
  }

  protected async submit(event: Event) {
    event.preventDefault();
    const service = this.services().find(s => s.id === this.serviceId());
    if (!this.customerId() || !service || !this.employeeId() || !this.time_() || this.branchId() === null) {
      this.message.set('Completá cliente, servicio, profesional y hora.');
      return;
    }
    const zone = this.theme.timeZone();
    const startAt = toInstant(this.date(), this.time_(), zone);
    const endAt = new Date(Date.parse(startAt) + service.durationMinutes * 60_000).toISOString();
    this.busy.set(true);
    this.message.set(null);
    try {
      await this.api.invoke(createBooking, {
        body: { startAt, endAt, status: 'PENDING', branch: { id: this.branchId()! }, employee: { id: this.employeeId()! }, service: { id: service.id! }, customer: { id: this.customerId()! } } as BookingDto,
      });
      this.time_.set('');
      await this.reload();
    } catch (error) {
      this.message.set(
        error instanceof HttpErrorResponse && error.status === 409
          ? 'Ese profesional ya tiene una reserva en ese horario. Elegí otra hora u otro profesional.'
          : 'No pudimos guardar la reserva. Revisá los datos y probá de nuevo.',
      );
    } finally {
      this.busy.set(false);
    }
  }

  protected async addCustomer(event: Event) {
    event.preventDefault();
    const fullName = this.newCustomerName().trim();
    if (!fullName) {
      this.message.set('Escribí el nombre del cliente.');
      return;
    }
    try {
      const created = await this.api.invoke(createCustomer, { body: { fullName, phone: this.newCustomerPhone().trim() || undefined } });
      this.customers.update(list => [...list, created].sort((a, b) => a.fullName.localeCompare(b.fullName, 'es')));
      this.customerId.set(created.id ?? null);
      this.newCustomerName.set('');
      this.newCustomerPhone.set('');
      this.message.set(null);
    } catch {
      this.message.set('No pudimos agregar el cliente. Probá de nuevo.');
    }
  }
}
