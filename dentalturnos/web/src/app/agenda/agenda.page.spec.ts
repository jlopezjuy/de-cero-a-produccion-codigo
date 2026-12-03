import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { beforeEach, describe, expect, it } from 'vitest';
import { provideApiConfiguration } from '../api/api-configuration';
import { AppointmentDto } from '../api/models/appointment-dto';
import { DentistDto } from '../api/models/dentist-dto';
import { clinicDate, dayBounds } from '../core/clinic-time';
import { AgendaPage } from './agenda.page';

const LUCIA: DentistDto = { id: 1, firstName: 'Lucía', lastName: 'Ferreyra', licenseNumber: 'MP-1', active: true };
const MARTIN: DentistDto = { id: 2, firstName: 'Martín', lastName: 'Sosa', licenseNumber: 'MP-2', active: true };
const RETIRED: DentistDto = { id: 3, firstName: 'Paula', lastName: 'Iglesias', licenseNumber: 'MP-3', active: false };

function appointment(id: number, dentist: DentistDto, startUtc: string, minutes: number, patient: string, status: AppointmentDto['status'] = 'BOOKED'): AppointmentDto {
  const end = new Date(Date.parse(startUtc) + minutes * 60_000).toISOString();
  const [firstName, ...rest] = patient.split(' ');
  return {
    id,
    dentist,
    startAt: startUtc,
    endAt: end,
    status,
    reason: 'Control',
    patient: { id, documentNumber: String(id), firstName, lastName: rest.join(' ') },
    office: { id: 1, name: 'Consultorio 1' } as never,
  };
}

describe('AgendaPage', () => {
  let fixture: ComponentFixture<AgendaPage>;
  let http: HttpTestingController;

  const text = () => (fixture.nativeElement as HTMLElement).textContent ?? '';
  const column = (name: string) => [...(fixture.nativeElement as HTMLElement).querySelectorAll('[data-testid="dentist-column"]')].find(c => c.textContent?.includes(name));

  // whenStable() would wait for requests the test has not answered yet, so let the event loop turn instead.
  async function settle() {
    await new Promise(resolve => setTimeout(resolve, 0));
    fixture.detectChanges();
  }

  async function open(date: string) {
    fixture = TestBed.createComponent(AgendaPage);
    fixture.componentRef.setInput('start', date);
    fixture.detectChanges();
    await settle();
  }

  async function answer(appointments: AppointmentDto[], dentists: DentistDto[] = [LUCIA, MARTIN, RETIRED]) {
    http.expectOne(r => r.url === '/api/dentists').flush(dentists);
    http.expectOne(r => r.url === '/api/appointments').flush(appointments);
    await settle();
    fixture.detectChanges();
  }

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideApiConfiguration(''), provideHttpClient(), provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
  });

  it('asks for the clinic day, not the UTC day', async () => {
    await open('2027-04-05');

    const request = http.expectOne(r => r.url === '/api/appointments');
    expect(request.request.params.get('startAt.greaterThanOrEqual')).toBe('2027-04-05T03:00:00.000Z');
    expect(request.request.params.get('startAt.lessThan')).toBe('2027-04-06T03:00:00.000Z');
    expect(request.request.params.get('sort')).toBe('startAt,asc');
    request.flush([]);
    http.expectOne(r => r.url === '/api/dentists').flush([]);
  });

  it('opens on today when the route gives no date', async () => {
    fixture = TestBed.createComponent(AgendaPage);
    // The router binds a missing query parameter as undefined, which must not replace the default.
    fixture.componentRef.setInput('start', undefined);
    fixture.detectChanges();
    await settle();

    const request = http.expectOne(r => r.url === '/api/appointments');
    expect(request.request.params.get('startAt.greaterThanOrEqual')).toBe(dayBounds(clinicDate(new Date())).from);
    request.flush([]);
    http.expectOne(r => r.url === '/api/dentists').flush([]);
    await settle();
    expect(text()).not.toContain('Invalid');
  });

  it('shows one column per active dentist, with each appointment under its dentist', async () => {
    await open('2027-04-05');
    await answer([
      appointment(1, LUCIA, '2027-04-05T12:00:00Z', 30, 'Graciela Benítez'),
      appointment(2, MARTIN, '2027-04-05T13:00:00Z', 60, 'Marta Villalba', 'CONFIRMED'),
    ]);

    expect(column('Ferreyra')?.textContent).toContain('Graciela Benítez');
    expect(column('Ferreyra')?.textContent).not.toContain('Marta Villalba');
    expect(column('Sosa')?.textContent).toContain('Marta Villalba');
    expect(column('Sosa')?.textContent).toContain('Confirmado');
    expect(column('Iglesias')).toBeUndefined();
  });

  it('still shows an appointment whose dentist is no longer active', async () => {
    await open('2027-04-05');
    await answer([appointment(1, RETIRED, '2027-04-05T12:00:00Z', 30, 'Sofía Medina')]);

    expect(column('Iglesias')?.textContent).toContain('Sofía Medina');
    expect(text()).toContain('1 turnos');
  });

  it('shows the time in the clinic zone', async () => {
    await open('2027-04-05');
    await answer([appointment(1, LUCIA, '2027-04-05T12:30:00Z', 30, 'Graciela Benítez')]);

    expect(column('Ferreyra')?.textContent).toContain('09:30');
  });

  it('keeps an evening appointment that falls on the next UTC day', async () => {
    await open('2027-04-05');
    await answer([appointment(1, LUCIA, '2027-04-06T01:30:00Z', 30, 'Tomás Aguirre')]);

    expect(column('Ferreyra')?.textContent).toContain('22:30');
    expect(column('Ferreyra')?.textContent).toContain('Tomás Aguirre');
  });

  it('marks cancelled appointments as cancelled', async () => {
    await open('2027-04-05');
    await answer([appointment(1, LUCIA, '2027-04-05T12:00:00Z', 30, 'Hernán Paz', 'CANCELLED')]);

    expect(column('Ferreyra')?.textContent).toContain('Cancelado');
  });

  it('says so when the day has no appointments', async () => {
    await open('2027-04-05');
    await answer([]);

    expect(text()).toContain('No hay turnos para este día');
  });

  it('shows an error with a retry, and retrying loads the day', async () => {
    await open('2027-04-05');
    http.expectOne(r => r.url === '/api/dentists').flush([LUCIA]);
    http.expectOne(r => r.url === '/api/appointments').flush({}, { status: 500, statusText: 'Server Error' });
    await settle();
    fixture.detectChanges();

    expect(text()).toContain('No pudimos cargar la agenda');
    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('[data-testid="retry"]')!.click();
    await settle();
    fixture.detectChanges();
    await answer([appointment(1, LUCIA, '2027-04-05T12:00:00Z', 30, 'Graciela Benítez')]);

    expect(text()).toContain('Graciela Benítez');
  });

  it('moves to the next day', async () => {
    await open('2027-04-05');
    await answer([]);

    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('[data-testid="next-day"]')!.click();
    fixture.detectChanges();
    await settle();

    const request = http.expectOne(r => r.url === '/api/appointments');
    expect(request.request.params.get('startAt.greaterThanOrEqual')).toBe('2027-04-06T03:00:00.000Z');
    request.flush([]);
  });
});
