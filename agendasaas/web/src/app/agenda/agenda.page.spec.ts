import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, TestRequest, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { provideApiConfiguration } from '../api/api-configuration';
import { BookingDto } from '../api/models';
import { ThemeService } from '../core/theme.service';
import { AgendaPage } from './agenda.page';

const ZONE = 'America/Argentina/Buenos_Aires'; // UTC-3
const DAY = '2026-12-04';
const CENTRO = { id: 1, name: 'Centro' };
const PALERMO = { id: 2, name: 'Palermo' };
const LUCIA = { id: 11, displayName: 'Lucía Paz', active: true, branch: CENTRO };
const TOMAS = { id: 12, displayName: 'Tomás Rey', active: true, branch: CENTRO };
const ANA = { id: 13, displayName: 'Ana Ruiz', active: true, branch: PALERMO };
const CORTE = { id: 21, name: 'Corte clásico', durationMinutes: 30, price: 8000, active: true };
const BARBA = { id: 22, name: 'Corte y barba', durationMinutes: 45, price: 12000, active: true };
const MARTIN = { id: 31, fullName: 'Martín Gómez' };

const booking = (overrides: Partial<BookingDto> = {}): BookingDto => ({
  id: 100,
  startAt: '2026-12-04T13:00:00Z', // 10:00 in Buenos Aires
  endAt: '2026-12-04T13:30:00Z',
  status: 'CONFIRMED',
  branch: CENTRO,
  employee: LUCIA,
  service: CORTE,
  customer: MARTIN,
  ...overrides,
});

describe('AgendaPage', () => {
  let fixture: ComponentFixture<AgendaPage>;
  let http: HttpTestingController;

  const el = () => fixture.nativeElement as HTMLElement;
  const q = <T extends Element>(selector: string) => el().querySelector<T>(selector);
  const qa = <T extends Element>(selector: string) => Array.from(el().querySelectorAll<T>(selector));
  const settle = async () => {
    await new Promise(resolve => setTimeout(resolve, 0));
    fixture.detectChanges();
  };
  const type = async (selector: string, value: string) => {
    const field = q<HTMLInputElement | HTMLSelectElement>(selector)!;
    field.value = value;
    field.dispatchEvent(new Event(field instanceof HTMLSelectElement ? 'change' : 'input'));
    await settle();
  };
  const bookingRequests = () => http.match(r => r.url === '/api/bookings' && r.method === 'GET');

  async function open(bookings: BookingDto[] = [booking()]) {
    http.expectOne(r => r.url === '/api/branches').flush([CENTRO, PALERMO]);
    http.expectOne(r => r.url === '/api/employees').flush([LUCIA, TOMAS, ANA]);
    http.expectOne(r => r.url === '/api/service-offerings').flush([CORTE, BARBA]);
    http.expectOne(r => r.url === '/api/customers').flush([MARTIN]);
    await settle();
    await type('input[name=date]', DAY);
    answerBookings(bookings);
    await settle();
  }

  /** Answers every pending bookings query, the earlier ones (for the day the page opened on) with nothing. */
  function answerBookings(bookings: BookingDto[]) {
    const requests = bookingRequests();
    requests.slice(0, -1).forEach(r => r.flush([]));
    requests.at(-1)?.flush(bookings);
  }

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [
        provideApiConfiguration(''),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: ThemeService, useValue: { timeZone: signal(ZONE), company: signal({ id: 1, name: 'Barbería Norte' }) } },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(AgendaPage);
    fixture.detectChanges();
    await settle();
  });

  afterEach(() => {
    // Every request the page made was answered by the test.
    http.verify();
  });

  it('asks for the bookings of the whole day of the company in the first branch', async () => {
    http.expectOne(r => r.url === '/api/branches').flush([CENTRO, PALERMO]);
    http.expectOne(r => r.url === '/api/employees').flush([LUCIA]);
    http.expectOne(r => r.url === '/api/service-offerings').flush([CORTE]);
    http.expectOne(r => r.url === '/api/customers').flush([MARTIN]);
    await settle();
    await type('input[name=date]', DAY);

    const requests = bookingRequests(); // the page also asked for today when the branches arrived: only the last answer counts
    const request = requests.at(-1)!;
    requests.slice(0, -1).forEach(r => r.flush([]));
    expect(request.request.params.get('branchId.equals')).toBe('1');
    expect(request.request.params.get('startAt.greaterThanOrEqual')).toBe('2026-12-04T03:00:00.000Z');
    expect(request.request.params.get('startAt.lessThan')).toBe('2026-12-05T03:00:00.000Z');
    request.flush([]);
  });

  it('lists the bookings with the hour of the company, who, what and the state in words', async () => {
    await open([booking(), booking({ id: 101, startAt: '2026-12-04T14:00:00Z', endAt: '2026-12-04T14:45:00Z', status: 'PENDING', service: BARBA, employee: TOMAS })]);

    const rows = qa('[data-booking]');
    expect(rows).toHaveLength(2);
    expect(rows[0].textContent).toContain('10:00');
    expect(rows[0].textContent).toContain('Lucía Paz');
    expect(rows[0].textContent).toContain('Corte clásico');
    expect(rows[0].textContent).toContain('Martín Gómez');
    expect(rows[0].textContent).toContain('Confirmada');
    expect(rows[1].textContent).toContain('11:00');
    expect(rows[1].textContent).toContain('Pendiente');
  });

  it('says so when the day is empty', async () => {
    await open([]);

    expect(qa('[data-booking]')).toHaveLength(0);
    expect(q('[data-testid=empty]')!.textContent).toContain('No hay reservas');
  });

  it('asks again when the branch changes', async () => {
    await open();

    await type('select[name=branch]', '2');

    const [request] = bookingRequests();
    expect(request.request.params.get('branchId.equals')).toBe('2');
    request.flush([]);
  });

  it('offers only the next states of a pending booking and sends the one chosen', async () => {
    await open([booking({ status: 'PENDING' })]);
    const actions = qa<HTMLButtonElement>('[data-booking] button[data-status]').map(b => b.dataset['status']);
    expect(actions).toEqual(['CONFIRMED', 'CANCELLED']);

    q<HTMLButtonElement>('button[data-status=CONFIRMED]')!.click();
    await settle();

    const patch = http.expectOne('/api/bookings/100');
    expect(patch.request.method).toBe('PATCH');
    expect(patch.request.body).toEqual({ id: 100, status: 'CONFIRMED' });
    patch.flush(booking({ status: 'CONFIRMED' }));
    await settle();
    expect(q('[data-booking]')!.textContent).toContain('Confirmada');
  });

  it('a finished booking has no buttons', async () => {
    await open([booking({ status: 'COMPLETED' }), booking({ id: 102, status: 'NO_SHOW' }), booking({ id: 103, status: 'CANCELLED' })]);

    expect(qa('[data-booking] button[data-status]')).toHaveLength(0);
  });

  describe('new booking', () => {
    async function fill() {
      await type('select[name=customer]', '31');
      await type('select[name=service]', '22'); // 45 minutes
      await type('select[name=employee]', '12');
      await type('input[name=time]', '10:30');
    }

    it('only offers the employees of the selected branch', async () => {
      await open();

      const names = qa<HTMLOptionElement>('select[name=employee] option').map(o => o.textContent!.trim());

      expect(names).toContain('Lucía Paz');
      expect(names).toContain('Tomás Rey');
      expect(names).not.toContain('Ana Ruiz');
    });

    it('sends the company-zone time as an instant and ends the booking when the service ends', async () => {
      await open();
      await fill();

      q<HTMLFormElement>('form[data-testid=new-booking]')!.dispatchEvent(new Event('submit'));
      await settle();

      const post = http.expectOne(r => r.url === '/api/bookings' && r.method === 'POST');
      expect(post.request.body).toMatchObject({
        startAt: '2026-12-04T13:30:00.000Z',
        endAt: '2026-12-04T14:15:00.000Z',
        status: 'PENDING',
        branch: { id: 1 },
        employee: { id: 12 },
        service: { id: 22 },
        customer: { id: 31 },
      });
      post.flush(booking({ id: 200 }), { status: 201, statusText: 'Created' });
      await settle();
      answerBookings([booking({ id: 200 })]);
    });

    it('explains a 409 in words and keeps what was typed', async () => {
      await open();
      await fill();

      q<HTMLFormElement>('form[data-testid=new-booking]')!.dispatchEvent(new Event('submit'));
      await settle();
      http.expectOne(r => r.url === '/api/bookings' && r.method === 'POST').flush({ title: 'Conflict' }, { status: 409, statusText: 'Conflict' });
      await settle();

      expect(q('[role=alert]')!.textContent).toContain('ya tiene una reserva');
      expect(q<HTMLInputElement>('input[name=time]')!.value).toBe('10:30');
    });

    it('does not send anything while the form is incomplete', async () => {
      await open();
      await type('input[name=time]', '10:30');

      q<HTMLFormElement>('form[data-testid=new-booking]')!.dispatchEvent(new Event('submit'));
      await settle();

      http.expectNone(r => r.url === '/api/bookings' && r.method === 'POST');
      expect(q('[role=alert]')!.textContent).toContain('Completá');
    });
  });
});
