import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { Api } from '../api/api';
import { createBranch } from '../api/fn/branch-resource/create-branch';
import { getAllBranches } from '../api/fn/branch-resource/get-all-branches';
import { createEmployee } from '../api/fn/employee-resource/create-employee';
import { getAllEmployees } from '../api/fn/employee-resource/get-all-employees';
import { updateBrand } from '../api/fn/my-company-resource/update-brand';
import { createServiceOffering } from '../api/fn/service-offering-resource/create-service-offering';
import { getAllServiceOfferings } from '../api/fn/service-offering-resource/get-all-service-offerings';
import { BranchDto, EmployeeDto, ServiceOfferingDto } from '../api/models';
import { AuthService } from '../core/auth.service';
import { DEFAULT_BRAND, MAX_RADIUS, MIN_RADIUS, contrast, validateBrand } from '../core/brand';
import { ThemeService } from '../core/theme.service';

const FIELD = 'mt-1 w-full rounded-brand border border-line bg-card px-3 py-2 focus-visible:outline-2 focus-visible:outline-brand';
const SUBMIT = 'rounded-brand bg-brand px-4 py-2.5 font-bold text-white hover:opacity-90 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand';

/** CU2: branches, employees and services (owner and manager), and the brand of the company (owner). Everyone else reads. */
@Component({
  selector: 'as-setup-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1 class="text-3xl font-semibold tracking-tight">Configuración</h1>
    @if (!canSetup()) {
      <p data-testid="read-only" class="mt-3 text-ink-soft">Solo un dueño o un encargado puede cambiar esta configuración.</p>
    }
    @if (message()) {
      <p role="alert" class="mt-4 rounded-brand border border-terracotta-ink bg-white px-3 py-2 text-terracotta-ink">{{ message() }}</p>
    }

    <section class="mt-8" aria-labelledby="branches-title">
      <h2 id="branches-title" class="text-xl font-semibold">Sucursales</h2>
      <ul data-testid="branches" class="mt-3 divide-y divide-line rounded-brand border border-line bg-card">
        @for (b of branches(); track b.id) {
          <li class="px-4 py-2.5"><span class="font-bold">{{ b.name }}</span>@if (b.address) {<span class="text-ink-soft"> · {{ b.address }}</span>}</li>
        } @empty {
          <li class="px-4 py-3 text-ink-soft">Todavía no hay sucursales.</li>
        }
      </ul>
      @if (canSetup()) {
        <form data-testid="new-branch" class="mt-3 flex flex-wrap items-end gap-3" (submit)="addBranch($event)" novalidate>
          <label class="text-sm font-bold">Nombre <input name="name" class="{{ field }}" [value]="branchName()" (input)="branchName.set($any($event.target).value)" /></label>
          <label class="text-sm font-bold">Dirección <input name="address" class="{{ field }}" [value]="branchAddress()" (input)="branchAddress.set($any($event.target).value)" /></label>
          <button type="submit" class="{{ submit }}">Agregar sucursal</button>
        </form>
      }
    </section>

    <section class="mt-10" aria-labelledby="employees-title">
      <h2 id="employees-title" class="text-xl font-semibold">Profesionales</h2>
      <ul data-testid="employees" class="mt-3 divide-y divide-line rounded-brand border border-line bg-card">
        @for (e of employees(); track e.id) {
          <li class="px-4 py-2.5"><span class="font-bold">{{ e.displayName }}</span><span class="text-ink-soft"> · {{ e.branch.name }}</span></li>
        } @empty {
          <li class="px-4 py-3 text-ink-soft">Todavía no hay profesionales.</li>
        }
      </ul>
      @if (canSetup()) {
        <form data-testid="new-employee" class="mt-3 flex flex-wrap items-end gap-3" (submit)="addEmployee($event)" novalidate>
          <label class="text-sm font-bold">Nombre <input name="name" class="{{ field }}" [value]="employeeName()" (input)="employeeName.set($any($event.target).value)" /></label>
          <label class="text-sm font-bold">Sucursal
            <select name="branch" class="{{ field }}" (change)="employeeBranch.set($any($event.target).value ? +$any($event.target).value : null)">
              <option value="">Elegir…</option>
              @for (b of branches(); track b.id) {
                <option [value]="b.id">{{ b.name }}</option>
              }
            </select>
          </label>
          <button type="submit" class="{{ submit }}">Agregar profesional</button>
        </form>
      }
    </section>

    <section class="mt-10" aria-labelledby="services-title">
      <h2 id="services-title" class="text-xl font-semibold">Servicios</h2>
      <ul data-testid="services" class="mt-3 divide-y divide-line rounded-brand border border-line bg-card">
        @for (s of services(); track s.id) {
          <li class="px-4 py-2.5"><span class="font-bold">{{ s.name }}</span><span class="text-ink-soft"> · {{ s.durationMinutes }} min · $ {{ s.price }}</span></li>
        } @empty {
          <li class="px-4 py-3 text-ink-soft">Todavía no hay servicios.</li>
        }
      </ul>
      @if (canSetup()) {
        <form data-testid="new-service" class="mt-3 flex flex-wrap items-end gap-3" (submit)="addService($event)" novalidate>
          <label class="text-sm font-bold">Nombre <input name="name" class="{{ field }}" [value]="serviceName()" (input)="serviceName.set($any($event.target).value)" /></label>
          <label class="text-sm font-bold">Minutos <input name="minutes" type="number" min="5" step="5" class="{{ field }} w-28" [value]="serviceMinutes()" (input)="serviceMinutes.set($any($event.target).value)" /></label>
          <label class="text-sm font-bold">Precio <input name="price" type="number" min="0" class="{{ field }} w-32" [value]="servicePrice()" (input)="servicePrice.set($any($event.target).value)" /></label>
          <button type="submit" class="{{ submit }}">Agregar servicio</button>
        </form>
      }
    </section>

    @if (isOwner()) {
      <section class="mt-10" aria-labelledby="brand-title">
        <h2 id="brand-title" class="text-xl font-semibold">Marca de {{ theme.company()?.name }}</h2>
        <p class="mt-1 text-ink-soft">El color y las esquinas se ven en todo el panel. Tiene que leerse bien: se mide el contraste antes de guardar.</p>
        <form data-testid="brand" class="mt-3 grid gap-6 rounded-brand border border-line bg-card p-4 md:grid-cols-2" (submit)="saveBrand($event)" novalidate>
          <div class="space-y-4">
            <label class="block text-sm font-bold">Color
              <input name="color" type="color" class="mt-1 block h-11 w-24 cursor-pointer rounded-brand border border-line bg-card" [value]="color()" (input)="changeBrand($any($event.target).value, radius())" />
              <span class="mt-1 block font-normal tabular-nums text-ink-soft">{{ color().toUpperCase() }} · contraste {{ ratioWhite() }} con texto blanco</span>
            </label>
            <label class="block text-sm font-bold">Esquinas: {{ radius() }} px
              <input name="radius" type="range" [min]="minRadius" [max]="maxRadius" class="mt-1 block w-full accent-[var(--brand)]" [value]="radius()" (input)="changeBrand(color(), +$any($event.target).value)" />
            </label>
            @if (problem()) {
              <p data-testid="brand-problem" role="status" class="rounded-brand border border-terracotta-ink px-3 py-2 text-terracotta-ink">{{ problem() }}</p>
            }
            @if (saved()) {
              <p data-testid="brand-saved" role="status" class="rounded-brand border border-brand px-3 py-2">Marca guardada.</p>
            }
            <button type="submit" [disabled]="busy()" class="{{ submit }} disabled:opacity-60">Guardar marca</button>
          </div>
          <div data-testid="preview" class="space-y-3 rounded-brand border border-line bg-paper p-4" [style.--brand]="color()" [style.--radius.px]="radius()">
            <p class="text-sm font-bold text-ink-soft">Así se verá</p>
            <button type="button" class="rounded-brand bg-brand px-4 py-2 font-bold text-white">Reservar</button>
            <p><span class="chip chip-CONFIRMED"><span aria-hidden="true">✓</span>Confirmada</span></p>
            <p class="font-bold text-brand">Texto con el color de la marca</p>
          </div>
        </form>
      </section>
    }
  `,
})
export class SetupPage implements OnInit {
  private readonly api = inject(Api);
  private readonly auth = inject(AuthService);
  protected readonly theme = inject(ThemeService);

  protected readonly field = FIELD;
  protected readonly submit = SUBMIT;
  protected readonly minRadius = MIN_RADIUS;
  protected readonly maxRadius = MAX_RADIUS;

  protected readonly branches = signal<BranchDto[]>([]);
  protected readonly employees = signal<EmployeeDto[]>([]);
  protected readonly services = signal<ServiceOfferingDto[]>([]);
  protected readonly message = signal<string | null>(null);
  protected readonly busy = signal(false);

  protected readonly branchName = signal('');
  protected readonly branchAddress = signal('');
  protected readonly employeeName = signal('');
  protected readonly employeeBranch = signal<number | null>(null);
  protected readonly serviceName = signal('');
  protected readonly serviceMinutes = signal('');
  protected readonly servicePrice = signal('');

  protected readonly color = signal<string>(this.theme.company()?.brandColor ?? DEFAULT_BRAND.color);
  protected readonly radius = signal<number>(this.theme.company()?.radiusPx ?? DEFAULT_BRAND.radius);
  protected readonly saved = signal(false);
  private readonly serverProblem = signal<string | null>(null);

  private readonly roles = computed(() => this.auth.session()?.roles ?? []);
  protected readonly isOwner = computed(() => this.roles().includes('ROLE_OWNER'));
  protected readonly canSetup = computed(() => this.isOwner() || this.roles().includes('ROLE_MANAGER'));
  protected readonly problem = computed(() => this.serverProblem() ?? (this.isValidHex(this.color()) ? validateBrand(this.color(), this.radius()) : null));
  protected readonly ratioWhite = computed(() => contrast(this.color(), '#FFFFFF').toFixed(2).replace('.', ','));

  constructor() {
    // The company may arrive after the page opened (a reload loads it in the shell): the form follows the brand in force.
    effect(() => {
      const company = this.theme.company();
      if (company?.brandColor) this.color.set(company.brandColor);
      if (company?.radiusPx) this.radius.set(company.radiusPx);
    });
  }

  private isValidHex = (value: string) => /^#[0-9A-Fa-f]{6}$/.test(value);

  async ngOnInit() {
    const [branches, employees, services] = await Promise.all([
      this.api.invoke(getAllBranches),
      this.api.invoke(getAllEmployees, { size: 200 }),
      this.api.invoke(getAllServiceOfferings),
    ]);
    this.branches.set(branches);
    this.employees.set(employees);
    this.services.set(services);
  }

  protected async addBranch(event: Event) {
    event.preventDefault();
    const name = this.branchName().trim();
    if (!name) return this.message.set('Escribí el nombre de la sucursal.');
    await this.attempt('la sucursal', async () => {
      const created = await this.api.invoke(createBranch, { body: { name, address: this.branchAddress().trim() || undefined } });
      this.branches.update(list => [...list, created]);
      this.branchName.set('');
      this.branchAddress.set('');
    });
  }

  protected async addEmployee(event: Event) {
    event.preventDefault();
    const name = this.employeeName().trim();
    const branch = this.employeeBranch();
    if (!name || branch === null) return this.message.set('Escribí el nombre del profesional y elegí su sucursal.');
    await this.attempt('el profesional', async () => {
      const created = await this.api.invoke(createEmployee, { body: { displayName: name, active: true, branch: { id: branch } as BranchDto } });
      this.employees.update(list => [...list, created]);
      this.employeeName.set('');
    });
  }

  protected async addService(event: Event) {
    event.preventDefault();
    const name = this.serviceName().trim();
    const minutes = Number(this.serviceMinutes());
    if (!name || !Number.isInteger(minutes) || minutes <= 0) return this.message.set('Escribí el nombre del servicio y su duración en minutos.');
    await this.attempt('el servicio', async () => {
      const created = await this.api.invoke(createServiceOffering, { body: { name, durationMinutes: minutes, price: Number(this.servicePrice()) || 0, active: true } });
      this.services.update(list => [...list, created]);
      this.serviceName.set('');
      this.serviceMinutes.set('');
      this.servicePrice.set('');
    });
  }

  protected changeBrand(color: string, radius: number) {
    this.color.set(color);
    this.radius.set(radius);
    this.saved.set(false);
    this.serverProblem.set(null);
  }

  protected async saveBrand(event: Event) {
    event.preventDefault();
    this.saved.set(false);
    if (this.problem()) return;
    this.busy.set(true);
    try {
      const company = await this.api.invoke(updateBrand, { body: { brandColor: this.color().toUpperCase(), radiusPx: this.radius() } });
      this.theme.set(company);
      this.serverProblem.set(null);
      this.saved.set(true);
    } catch (error) {
      this.serverProblem.set(error instanceof HttpErrorResponse && error.status === 400 ? 'El servidor no aceptó esa marca. Probá con un color más oscuro.' : 'No pudimos guardar la marca. Probá de nuevo.');
    } finally {
      this.busy.set(false);
    }
  }

  private async attempt(what: string, work: () => Promise<void>) {
    this.message.set(null);
    try {
      await work();
    } catch (error) {
      this.message.set(error instanceof HttpErrorResponse && error.status === 403 ? 'No tenés permiso para cambiar esto.' : `No pudimos agregar ${what}. Probá de nuevo.`);
    }
  }
}
