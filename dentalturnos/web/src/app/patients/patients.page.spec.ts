import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { beforeEach, describe, expect, it } from 'vitest';
import { provideApiConfiguration } from '../api/api-configuration';
import { PatientDto } from '../api/models/patient-dto';
import { PatientsPage } from './patients.page';

const patient = (id: number, firstName: string, lastName: string, documentNumber: string, extra: Partial<PatientDto> = {}): PatientDto => ({
  id,
  firstName,
  lastName,
  documentNumber,
  ...extra,
});

describe('PatientsPage', () => {
  let fixture: ComponentFixture<PatientsPage>;
  let http: HttpTestingController;

  const el = () => fixture.nativeElement as HTMLElement;
  const settle = async () => {
    await new Promise(resolve => setTimeout(resolve, 0));
    fixture.detectChanges();
  };
  const reply = async (body: PatientDto[], total = body.length) => {
    http.expectOne(r => r.url === '/api/patients/search').flush(body, { headers: { 'X-Total-Count': String(total) } });
    await settle();
  };
  const search = async (term: string) => {
    const input = el().querySelector<HTMLInputElement>('input[type=search]')!;
    input.value = term;
    input.dispatchEvent(new Event('input'));
    el().querySelector<HTMLFormElement>('form')!.dispatchEvent(new Event('submit'));
    await settle();
  };

  beforeEach(async () => {
    TestBed.configureTestingModule({ providers: [provideApiConfiguration(''), provideHttpClient(), provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(PatientsPage);
    fixture.detectChanges();
    await settle();
  });

  it('opens with the first page of patients', async () => {
    const request = http.expectOne(r => r.url === '/api/patients/search');
    expect(request.request.params.get('q')).toBe('');
    expect(request.request.params.get('page')).toBe('0');
    expect(request.request.params.get('size')).toBe('20');
    request.flush([], { headers: { 'X-Total-Count': '0' } });
  });

  it('lists name, document number and contact data', async () => {
    await reply([patient(1, 'Graciela', 'Benítez', '20111222', { email: 'graciela@example.com', phone: '3515550101' })]);

    expect(el().textContent).toContain('Benítez, Graciela');
    expect(el().textContent).toContain('20111222');
    expect(el().textContent).toContain('graciela@example.com');
    expect(el().textContent).toContain('3515550101');
  });

  it('shows a dash for missing contact data instead of "undefined"', async () => {
    await reply([patient(1, 'Tomás', 'Aguirre', '30555666')]);

    expect(el().textContent).not.toContain('undefined');
    expect(el().textContent).not.toContain('null');
  });

  it('searches with what the user typed and goes back to the first page', async () => {
    await reply([]);
    await search('  benítez ');

    const request = http.expectOne(r => r.url === '/api/patients/search');
    expect(request.request.params.get('q')).toBe('benítez');
    expect(request.request.params.get('page')).toBe('0');
    request.flush([], { headers: { 'X-Total-Count': '0' } });
  });

  it('says what was searched when nothing matches', async () => {
    await reply([]);
    await search('zzz');
    await reply([]);

    expect(el().textContent).toContain('No encontramos pacientes que coincidan con «zzz»');
  });

  it('says so when there are no patients at all', async () => {
    await reply([]);

    expect(el().textContent).toContain('Todavía no hay pacientes cargados');
  });

  it('shows the range and moves to the next page', async () => {
    await reply(Array.from({ length: 20 }, (_, i) => patient(i + 1, 'Ana', `Apellido${i}`, `1000${i}`)), 45);

    expect(el().textContent).toContain('1–20 de 45');
    expect(el().querySelector<HTMLButtonElement>('[data-testid=prev-page]')!.disabled).toBe(true);
    el().querySelector<HTMLButtonElement>('[data-testid=next-page]')!.click();
    await settle();

    const request = http.expectOne(r => r.url === '/api/patients/search');
    expect(request.request.params.get('page')).toBe('1');
    request.flush([patient(21, 'Ana', 'Zeta', '20000')], { headers: { 'X-Total-Count': '45' } });
    await settle();
    expect(el().textContent).toContain('21–21 de 45');
  });

  it('a new search from a later page starts again at the first page', async () => {
    await reply(Array.from({ length: 20 }, (_, i) => patient(i + 1, 'Ana', `Apellido${i}`, `1000${i}`)), 45);
    el().querySelector<HTMLButtonElement>('[data-testid=next-page]')!.click();
    await settle();
    await reply([patient(21, 'Ana', 'Zeta', '20000')], 45);

    await search('benítez');

    const request = http.expectOne(r => r.url === '/api/patients/search');
    expect(request.request.params.get('page')).toBe('0');
    request.flush([], { headers: { 'X-Total-Count': '0' } });
  });

  it('does not offer a next page on the last page', async () => {
    await reply([patient(1, 'Ana', 'Zeta', '1')], 1);

    expect(el().querySelector<HTMLButtonElement>('[data-testid=next-page]')!.disabled).toBe(true);
  });

  it('shows an error with a retry', async () => {
    http.expectOne(r => r.url === '/api/patients/search').flush({}, { status: 500, statusText: 'Server Error' });
    await settle();

    expect(el().querySelector('[role=alert]')?.textContent).toContain('No pudimos cargar los pacientes');
    el().querySelector<HTMLButtonElement>('[data-testid=retry]')!.click();
    await settle();
    await reply([patient(1, 'Ana', 'Zeta', '1')]);

    expect(el().textContent).toContain('Zeta, Ana');
  });
});
