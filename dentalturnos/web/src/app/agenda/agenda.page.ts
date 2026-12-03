import { ChangeDetectionStrategy, Component, computed, inject, input, linkedSignal, resource } from '@angular/core';
import { Api } from '../api/api';
import { getAllAppointments } from '../api/fn/appointment-resource/get-all-appointments';
import { getAllDentists } from '../api/fn/dentist-resource/get-all-dentists';
import { AppointmentDto } from '../api/models/appointment-dto';
import { DentistDto } from '../api/models/dentist-dto';
import { clinicDate, clinicMinutes, dayBounds, shiftDay } from '../core/clinic-time';
import { STATUS_LABEL } from '../core/status';

const SLOT = 30;
const ROW_PX = 44;
const DEFAULT_OPEN = 8 * 60;
const DEFAULT_CLOSE = 18 * 60;

const DAY_FORMAT = new Intl.DateTimeFormat('es-AR', { weekday: 'long', day: 'numeric', month: 'long', timeZone: 'UTC' });

const hhmm = (minutes: number) => `${String(Math.floor(minutes / 60)).padStart(2, '0')}:${String(minutes % 60).padStart(2, '0')}`;

interface Block {
  appointment: AppointmentDto;
  start: string;
  top: number;
  height: number;
  patient: string;
}

@Component({
  selector: 'dt-agenda-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './agenda.page.html',
})
export class AgendaPage {
  private readonly api = inject(Api);

  /** The clinic day to open (yyyy-mm-dd), bound from the `start` query parameter. Missing means today in clinic time. */
  readonly start = input<string | undefined>();
  protected readonly date = linkedSignal(() => this.start() ?? clinicDate(new Date()));

  protected readonly dentists = resource({ loader: () => this.api.invoke(getAllDentists, {}) });
  protected readonly appointments = resource({
    params: () => this.date(),
    loader: ({ params: date }) => {
      const { from, to } = dayBounds(date);
      return this.api.invoke(getAllAppointments, {
        'startAt.greaterThanOrEqual': from,
        'startAt.lessThan': to,
        size: 200,
        sort: ['startAt,asc'],
      });
    },
  });

  protected readonly statusLabel = STATUS_LABEL;
  protected readonly title = computed(() => {
    const text = DAY_FORMAT.format(new Date(`${this.date()}T00:00:00Z`));
    return text.charAt(0).toUpperCase() + text.slice(1);
  });

  protected readonly failed = computed(() => this.dentists.status() === 'error' || this.appointments.status() === 'error');
  protected readonly loading = computed(() => !this.failed() && (this.dentists.isLoading() || this.appointments.isLoading()));
  protected readonly empty = computed(
    () => !this.failed() && !this.loading() && (this.appointments.value() ?? []).length === 0,
  );

  /** The grid covers the usual day and grows when an appointment falls outside it. */
  protected readonly range = computed(() => {
    const minutes = (this.appointments.value() ?? []).flatMap(a => [clinicMinutes(a.startAt), clinicMinutes(a.endAt) || 24 * 60]);
    const open = Math.min(DEFAULT_OPEN, ...minutes.map(m => Math.floor(m / 60) * 60));
    const close = Math.max(DEFAULT_CLOSE, ...minutes.map(m => Math.ceil(m / 60) * 60));
    return { open, close };
  });

  protected readonly rows = computed(() => {
    const { open, close } = this.range();
    return Array.from({ length: (close - open) / SLOT }, (_, i) => open + i * SLOT);
  });
  protected readonly gridHeight = computed(() => this.rows().length * ROW_PX);

  protected readonly columns = computed(() => {
    const { open } = this.range();
    const all = this.appointments.value() ?? [];
    // Active dentists always get a column; an inactive one gets it only on days when they still have appointments.
    const withAppointments = new Set(all.map(a => a.dentist.id));
    const shown = (this.dentists.value() ?? []).filter((d: DentistDto) => d.active || withAppointments.has(d.id));
    return shown.map(dentist => ({
      dentist,
      blocks: all
        .filter(a => a.dentist.id === dentist.id)
        .map((a): Block => {
          const startMin = clinicMinutes(a.startAt);
          const endMin = clinicMinutes(a.endAt) || 24 * 60;
          return {
            appointment: a,
            start: hhmm(startMin),
            top: ((startMin - open) / SLOT) * ROW_PX,
            height: Math.max(((endMin - startMin) / SLOT) * ROW_PX, ROW_PX / 2),
            patient: `${a.patient.firstName ?? ''} ${a.patient.lastName ?? ''}`.trim() || `DNI ${a.patient.documentNumber}`,
          };
        }),
    }));
  });

  protected readonly summary = computed(() => {
    const active = (this.appointments.value() ?? []).filter(a => a.status !== 'CANCELLED');
    return { total: active.length, pending: active.filter(a => a.status === 'BOOKED').length };
  });

  protected readonly hhmm = hhmm;

  protected go(days: number) {
    this.date.update(d => shiftDay(d, days));
  }

  protected today() {
    this.date.set(clinicDate(new Date()));
  }

  protected retry() {
    this.dentists.reload();
    this.appointments.reload();
  }
}
