import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { beforeEach, describe, expect, it } from 'vitest';
import { provideApiConfiguration } from '../api/api-configuration';
import { AvailabilitySlotDto } from '../api/models/availability-slot-dto';
import { DentistDto } from '../api/models/dentist-dto';
import { OfficeDto } from '../api/models/office-dto';
import { AvailabilityPage } from './availability.page';

const LUCIA: DentistDto = { id: 1, firstName: 'Lucía', lastName: 'Ferreyra', licenseNumber: 'MP-1', active: true };
const MARTIN: DentistDto = { id: 2, firstName: 'Martín', lastName: 'Sosa', licenseNumber: 'MP-2', active: true };
const RETIRED: DentistDto = { id: 3, firstName: 'Paula', lastName: 'Iglesias', licenseNumber: 'MP-3', active: false };
const OFFICE_1: OfficeDto = { id: 1, name: 'Consultorio 1' };
const OFFICE_2: OfficeDto = { id: 2, name: 'Consultorio 2' };

// The list endpoint only fills the dentist's id and last name, like the real one.
const slot = (id: number, dentist: DentistDto, dayOfWeek: AvailabilitySlotDto['dayOfWeek'], startTime: string, endTime: string, office = OFFICE_1): AvailabilitySlotDto => ({
  id,
  dayOfWeek,
  startTime,
  endTime,
  slotMinutes: 30,
  dentist: { id: dentist.id, lastName: dentist.lastName } as DentistDto,
  office,
});

describe('AvailabilityPage', () => {
  let fixture: ComponentFixture<AvailabilityPage>;
  let http: HttpTestingController;

  const el = () => fixture.nativeElement as HTMLElement;
  const settle = async () => {
    await new Promise(resolve => setTimeout(resolve, 0));
    fixture.detectChanges();
  };
  const day = (name: string) => [...el().querySelectorAll('[data-testid=day]')].find(d => d.getAttribute('aria-label') === name);
  const setField = (selector: string, value: string) => {
    const input = el().querySelector<HTMLInputElement | HTMLSelectElement>(selector)!;
    input.value = value;
    input.dispatchEvent(new Event(input instanceof HTMLSelectElement ? 'change' : 'input'));
  };
  const submit = async () => {
    el().querySelector<HTMLFormElement>('form')!.dispatchEvent(new Event('submit'));
    await settle();
  };

  async function load(slots: AvailabilitySlotDto[]) {
    http.expectOne(r => r.url === '/api/dentists').flush([LUCIA, MARTIN, RETIRED]);
    http.expectOne(r => r.url === '/api/offices').flush([OFFICE_1, OFFICE_2]);
    http.expectOne(r => r.url === '/api/availability-slots').flush(slots);
    await settle();
  }

  beforeEach(async () => {
    TestBed.configureTestingModule({ providers: [provideApiConfiguration(''), provideHttpClient(), provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(AvailabilityPage);
    fixture.detectChanges();
    await settle();
  });

  it('shows the weekly slots of the first active dentist, by day, with times as HH:mm', async () => {
    await load([
      slot(1, LUCIA, 'MONDAY', '09:00:00', '13:00:00'),
      slot(2, LUCIA, 'MONDAY', '15:00:00', '18:00:00'),
      slot(3, MARTIN, 'TUESDAY', '14:00:00', '18:00:00'),
    ]);

    expect(day('Lunes')?.textContent).toContain('09:00–13:00');
    expect(day('Lunes')?.textContent).toContain('15:00–18:00');
    expect(day('Lunes')?.textContent).toContain('Consultorio 1');
    expect(day('Martes')?.textContent).not.toContain('14:00');
  });

  it('puts the slots of a day in time order', async () => {
    await load([slot(2, LUCIA, 'MONDAY', '15:00:00', '18:00:00'), slot(1, LUCIA, 'MONDAY', '09:00:00', '13:00:00')]);

    const text = day('Lunes')!.textContent!;
    expect(text.indexOf('09:00')).toBeLessThan(text.indexOf('15:00'));
  });

  it('shows another dentist when selected', async () => {
    await load([slot(1, LUCIA, 'MONDAY', '09:00:00', '13:00:00'), slot(3, MARTIN, 'TUESDAY', '14:00:00', '18:00:00')]);

    setField('select[name=dentist]', '2');
    await settle();

    expect(day('Martes')?.textContent).toContain('14:00–18:00');
    expect(day('Lunes')?.textContent).not.toContain('09:00');
  });

  it('offers only active dentists', async () => {
    await load([]);

    const options = [...el().querySelectorAll('select[name=dentist] option')].map(o => o.textContent);
    expect(options.join('|')).toContain('Ferreyra');
    expect(options.join('|')).not.toContain('Iglesias');
  });

  it('says so when the dentist has no slots', async () => {
    await load([slot(3, MARTIN, 'TUESDAY', '14:00:00', '18:00:00')]);

    expect(el().textContent).toContain('no tiene franjas cargadas');
  });

  it('adds a slot for the selected dentist and shows it', async () => {
    await load([]);
    setField('select[name=day]', 'WEDNESDAY');
    setField('input[name=start]', '08:00');
    setField('input[name=end]', '12:00');
    setField('input[name=minutes]', '20');
    setField('select[name=office]', '2');
    await submit();

    const request = http.expectOne(r => r.url === '/api/availability-slots' && r.method === 'POST');
    expect(request.request.body).toMatchObject({
      dayOfWeek: 'WEDNESDAY',
      startTime: '08:00',
      endTime: '12:00',
      slotMinutes: 20,
      dentist: { id: 1 },
      office: { id: 2 },
    });
    request.flush({ ...slot(9, LUCIA, 'WEDNESDAY', '08:00:00', '12:00:00', OFFICE_2), slotMinutes: 20 });
    await settle();
    http.expectOne(r => r.url === '/api/availability-slots' && r.method === 'GET').flush([slot(9, LUCIA, 'WEDNESDAY', '08:00:00', '12:00:00', OFFICE_2)]);
    await settle();

    expect(day('Miércoles')?.textContent).toContain('08:00–12:00');
  });

  it('does not send a slot that ends before it starts', async () => {
    await load([]);
    setField('input[name=start]', '12:00');
    setField('input[name=end]', '09:00');
    await submit();

    http.expectNone(r => r.method === 'POST');
    expect(el().querySelector('[role=alert]')?.textContent).toContain('La hora de fin debe ser posterior a la de inicio');
  });

  it('does not send slots shorter than ten minutes', async () => {
    await load([]);
    setField('input[name=start]', '08:00');
    setField('input[name=end]', '12:00');
    setField('input[name=minutes]', '5');
    await submit();

    http.expectNone(r => r.method === 'POST');
    expect(el().querySelector('[role=alert]')?.textContent).toContain('al menos 10 minutos');
  });

  it('reports a rejected slot without losing the form', async () => {
    await load([]);
    setField('input[name=start]', '08:00');
    setField('input[name=end]', '12:00');
    await submit();
    http.expectOne(r => r.method === 'POST').flush({}, { status: 400, statusText: 'Bad Request' });
    await settle();

    expect(el().querySelector('[role=alert]')?.textContent).toContain('No pudimos guardar la franja');
    expect(el().querySelector<HTMLInputElement>('input[name=start]')!.value).toBe('08:00');
  });

  it('removes a slot only after a second click', async () => {
    await load([slot(1, LUCIA, 'MONDAY', '09:00:00', '13:00:00')]);

    el().querySelector<HTMLButtonElement>('[data-testid=remove]')!.click();
    await settle();
    http.expectNone(r => r.method === 'DELETE');

    el().querySelector<HTMLButtonElement>('[data-testid=confirm-remove]')!.click();
    await settle();
    http.expectOne(r => r.url === '/api/availability-slots/1' && r.method === 'DELETE').flush(null);
    await settle();
    http.expectOne(r => r.url === '/api/availability-slots' && r.method === 'GET').flush([]);
    await settle();

    expect(day('Lunes')?.textContent).not.toContain('09:00');
  });

  it('shows an error with a retry when loading fails', async () => {
    http.expectOne(r => r.url === '/api/dentists').flush({}, { status: 500, statusText: 'Server Error' });
    http.expectOne(r => r.url === '/api/offices').flush([]);
    http.expectOne(r => r.url === '/api/availability-slots').flush([]);
    await settle();

    expect(el().querySelector('[role=alert]')?.textContent).toContain('No pudimos cargar la disponibilidad');
    el().querySelector<HTMLButtonElement>('[data-testid=retry]')!.click();
    await settle();
    await load([slot(1, LUCIA, 'MONDAY', '09:00:00', '13:00:00')]);

    expect(day('Lunes')?.textContent).toContain('09:00–13:00');
  });
});
