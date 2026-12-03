import { ChangeDetectionStrategy, Component, computed, inject, resource, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api } from '../api/api';
import { createAvailabilitySlot } from '../api/fn/availability-slot-resource/create-availability-slot';
import { deleteAvailabilitySlot } from '../api/fn/availability-slot-resource/delete-availability-slot';
import { getAllAvailabilitySlots } from '../api/fn/availability-slot-resource/get-all-availability-slots';
import { getAllDentists } from '../api/fn/dentist-resource/get-all-dentists';
import { getAllOffices } from '../api/fn/office-resource/get-all-offices';
import { AvailabilitySlotDto } from '../api/models/availability-slot-dto';

type Day = AvailabilitySlotDto['dayOfWeek'];

const DAYS: { value: Day; label: string }[] = [
  { value: 'MONDAY', label: 'Lunes' },
  { value: 'TUESDAY', label: 'Martes' },
  { value: 'WEDNESDAY', label: 'Miércoles' },
  { value: 'THURSDAY', label: 'Jueves' },
  { value: 'FRIDAY', label: 'Viernes' },
  { value: 'SATURDAY', label: 'Sábado' },
  { value: 'SUNDAY', label: 'Domingo' },
];

const MIN_SLOT_MINUTES = 10;
const hhmm = (time: string) => time.slice(0, 5);

@Component({
  selector: 'dt-availability-page',
  imports: [FormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './availability.page.html',
})
export class AvailabilityPage {
  private readonly api = inject(Api);

  protected readonly dentists = resource({ loader: () => this.api.invoke(getAllDentists, {}) });
  protected readonly offices = resource({ loader: () => this.api.invoke(getAllOffices, {}) });
  protected readonly slots = resource({ loader: () => this.api.invoke(getAllAvailabilitySlots, { eagerload: true }) });

  protected readonly dayOptions = DAYS;
  protected readonly hhmm = hhmm;

  protected readonly activeDentists = computed(() => (this.dentists.value() ?? []).filter(d => d.active));
  private readonly chosenDentist = signal<number | null>(null);
  protected readonly dentistId = computed(() => this.chosenDentist() ?? this.activeDentists()[0]?.id ?? null);
  protected readonly dentist = computed(() => this.activeDentists().find(d => d.id === this.dentistId()) ?? null);

  protected readonly day = signal<Day>('MONDAY');
  protected readonly start = signal('09:00');
  protected readonly end = signal('13:00');
  protected readonly minutes = signal(30);
  private readonly chosenOffice = signal<number | null>(null);
  protected readonly officeId = computed(() => this.chosenOffice() ?? this.offices.value()?.[0]?.id ?? null);

  protected readonly formError = signal<string | null>(null);
  protected readonly saving = signal(false);
  protected readonly confirming = signal<number | null>(null);

  protected readonly failed = computed(() => [this.dentists, this.offices, this.slots].some(r => r.status() === 'error'));

  /** Monday to Saturday always; Sunday only when someone works that day. */
  protected readonly week = computed(() => {
    const mine = (this.slots.value() ?? [])
      .filter(s => s.dentist.id === this.dentistId())
      .sort((a, b) => a.startTime.localeCompare(b.startTime));
    return DAYS.map(d => ({ ...d, slots: mine.filter(s => s.dayOfWeek === d.value) })).filter(d => d.value !== 'SUNDAY' || d.slots.length > 0);
  });
  protected readonly hasSlots = computed(() => this.week().some(d => d.slots.length > 0));

  protected chooseDentist(value: string) {
    this.chosenDentist.set(Number(value));
    this.confirming.set(null);
  }

  protected chooseOffice(value: string) {
    this.chosenOffice.set(Number(value));
  }

  protected async add(event: Event) {
    event.preventDefault();
    const error = this.validate();
    this.formError.set(error);
    const dentist = this.dentist();
    const office = this.offices.value()?.find(o => o.id === this.officeId());
    if (error || !dentist || !office) return;

    this.saving.set(true);
    try {
      await this.api.invoke(createAvailabilitySlot, {
        body: { dayOfWeek: this.day(), startTime: this.start(), endTime: this.end(), slotMinutes: this.minutes(), dentist, office },
      });
      this.slots.reload();
    } catch {
      this.formError.set('No pudimos guardar la franja. Revisá los datos y probá de nuevo.');
    } finally {
      this.saving.set(false);
    }
  }

  protected askRemove(id: number) {
    this.confirming.set(id);
  }

  protected async remove(id: number) {
    this.confirming.set(null);
    try {
      await this.api.invoke(deleteAvailabilitySlot, { id });
      this.slots.reload();
    } catch {
      this.formError.set('No pudimos quitar la franja. Probá de nuevo.');
    }
  }

  protected retry() {
    this.dentists.reload();
    this.offices.reload();
    this.slots.reload();
  }

  private validate(): string | null {
    if (!this.start() || !this.end()) return 'Completá la hora de inicio y la de fin.';
    if (this.end() <= this.start()) return 'La hora de fin debe ser posterior a la de inicio.';
    if (!(this.minutes() >= MIN_SLOT_MINUTES)) return `Cada turno debe durar al menos ${MIN_SLOT_MINUTES} minutos.`;
    return null;
  }
}
