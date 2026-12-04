import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { provideApiConfiguration } from '../api/api-configuration';
import { AuthService } from '../core/auth.service';
import { ThemeService } from '../core/theme.service';
import { SetupPage } from './setup.page';

const CENTRO = { id: 1, name: 'Centro', address: 'Av. Mitre 120' };
const LUCIA = { id: 11, displayName: 'Lucía Paz', active: true, branch: CENTRO };
const CORTE = { id: 21, name: 'Corte clásico', durationMinutes: 30, price: 8000, active: true };

describe('SetupPage', () => {
  let fixture: ComponentFixture<SetupPage>;
  let http: HttpTestingController;
  const theme = { timeZone: signal('America/Argentina/Buenos_Aires'), company: signal({ id: 1, name: 'Barbería Norte', brandColor: '#3A5BA0', radiusPx: 8 }), set: vi.fn() };

  const el = () => fixture.nativeElement as HTMLElement;
  const q = <T extends Element>(selector: string) => el().querySelector<T>(selector);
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
  const submit = async (selector: string) => {
    q<HTMLFormElement>(selector)!.dispatchEvent(new Event('submit'));
    await settle();
  };

  async function open(role: string) {
    TestBed.configureTestingModule({
      providers: [
        provideApiConfiguration(''),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: ThemeService, useValue: theme },
        { provide: AuthService, useValue: { session: signal({ login: 'someone', companyId: 1, roles: ['ROLE_USER', role] }) } },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(SetupPage);
    fixture.detectChanges();
    await settle();
    http.expectOne('/api/branches').flush([CENTRO]);
    http.expectOne(r => r.url === '/api/employees').flush([LUCIA]);
    http.expectOne('/api/service-offerings').flush([CORTE]);
    await settle();
  }

  beforeEach(() => theme.set.mockClear());
  afterEach(() => http.verify());

  it('lists the branches, the employees and the services of the company', async () => {
    await open('ROLE_OWNER');

    expect(q('[data-testid=branches]')!.textContent).toContain('Centro');
    expect(q('[data-testid=employees]')!.textContent).toContain('Lucía Paz');
    expect(q('[data-testid=services]')!.textContent).toContain('Corte clásico');
    expect(q('[data-testid=services]')!.textContent).toContain('30 min');
  });

  it('shows staff the lists but no forms to change them', async () => {
    await open('ROLE_STAFF');

    expect(q('[data-testid=branches]')).not.toBeNull();
    expect(q('form[data-testid=new-branch]')).toBeNull();
    expect(q('form[data-testid=new-employee]')).toBeNull();
    expect(q('form[data-testid=new-service]')).toBeNull();
    expect(q('form[data-testid=brand]')).toBeNull();
    expect(q('[data-testid=read-only]')!.textContent).toContain('dueño o un encargado');
  });

  it('lets a manager set up the company but not change the brand', async () => {
    await open('ROLE_MANAGER');

    expect(q('form[data-testid=new-branch]')).not.toBeNull();
    expect(q('form[data-testid=brand]')).toBeNull();
  });

  it('adds a branch and shows it', async () => {
    await open('ROLE_OWNER');
    await type('form[data-testid=new-branch] input[name=name]', 'Palermo');
    await type('form[data-testid=new-branch] input[name=address]', 'Honduras 4800');

    await submit('form[data-testid=new-branch]');

    const post = http.expectOne('/api/branches');
    expect(post.request.method).toBe('POST');
    expect(post.request.body).toEqual({ name: 'Palermo', address: 'Honduras 4800' });
    post.flush({ id: 2, name: 'Palermo', address: 'Honduras 4800' }, { status: 201, statusText: 'Created' });
    await settle();
    expect(q('[data-testid=branches]')!.textContent).toContain('Palermo');
  });

  it('adds an employee to a branch and a service with its duration', async () => {
    await open('ROLE_OWNER');
    await type('form[data-testid=new-employee] input[name=name]', 'Tomás Rey');
    await type('form[data-testid=new-employee] select[name=branch]', '1');
    await submit('form[data-testid=new-employee]');
    const employee = http.expectOne(r => r.url === '/api/employees' && r.method === 'POST');
    expect(employee.request.body).toEqual({ displayName: 'Tomás Rey', active: true, branch: { id: 1 } });
    employee.flush({ id: 12, displayName: 'Tomás Rey', active: true, branch: CENTRO }, { status: 201, statusText: 'Created' });
    await settle();

    await type('form[data-testid=new-service] input[name=name]', 'Perfilado');
    await type('form[data-testid=new-service] input[name=minutes]', '20');
    await type('form[data-testid=new-service] input[name=price]', '5000');
    await submit('form[data-testid=new-service]');
    const service = http.expectOne(r => r.url === '/api/service-offerings' && r.method === 'POST');
    expect(service.request.body).toEqual({ name: 'Perfilado', durationMinutes: 20, price: 5000, active: true });
    service.flush({ id: 22, name: 'Perfilado', durationMinutes: 20, price: 5000, active: true }, { status: 201, statusText: 'Created' });
    await settle();

    expect(q('[data-testid=employees]')!.textContent).toContain('Tomás Rey');
    expect(q('[data-testid=services]')!.textContent).toContain('Perfilado');
  });

  it('does not send an incomplete form', async () => {
    await open('ROLE_OWNER');

    await submit('form[data-testid=new-branch]');
    await submit('form[data-testid=new-service]');

    http.expectNone(r => r.method === 'POST');
    expect(el().textContent).toContain('Escribí el nombre');
  });

  describe('brand', () => {
    it('shows the current colour and a preview', async () => {
      await open('ROLE_OWNER');

      expect(q<HTMLInputElement>('input[name=color]')!.value).toBe('#3a5ba0');
      expect(q('[data-testid=preview]')).not.toBeNull();
    });

    it('fills the form with the brand of the company when it arrives after the page opened (a reload)', async () => {
      await open('ROLE_OWNER');

      theme.company.set({ id: 1, name: 'Barbería Norte', brandColor: '#0B6E4F', radiusPx: 4 });
      await settle();

      expect(q<HTMLInputElement>('input[name=color]')!.value).toBe('#0b6e4f');
      expect(q<HTMLInputElement>('input[name=radius]')!.value).toBe('4');
      theme.company.set({ id: 1, name: 'Barbería Norte', brandColor: '#3A5BA0', radiusPx: 8 });
    });

    it('refuses a colour that is too light, says the contrast, and sends nothing', async () => {
      await open('ROLE_OWNER');
      await type('input[name=color]', '#ffd166');

      expect(q('[data-testid=brand-problem]')!.textContent).toMatch(/contraste es \d,\d\d/);

      await submit('form[data-testid=brand]');
      http.expectNone(r => r.method === 'PUT');
    });

    it('saves a readable colour and repaints the page with it', async () => {
      await open('ROLE_OWNER');
      await type('input[name=color]', '#0b6e4f');
      await type('input[name=radius]', '4');

      await submit('form[data-testid=brand]');

      const put = http.expectOne('/api/my-company/brand');
      expect(put.request.method).toBe('PUT');
      expect(put.request.body).toEqual({ brandColor: '#0B6E4F', radiusPx: 4 });
      const saved = { id: 1, name: 'Barbería Norte', slug: 'barberia-norte', timezone: 'America/Argentina/Buenos_Aires', brandColor: '#0B6E4F', radiusPx: 4 };
      put.flush(saved);
      await settle();
      expect(theme.set).toHaveBeenCalledWith(saved);
      expect(q('[data-testid=brand-saved]')).not.toBeNull();
    });

    it('shows what the server said when it still refuses the brand', async () => {
      await open('ROLE_OWNER');
      await type('input[name=color]', '#0b6e4f');

      await submit('form[data-testid=brand]');
      http.expectOne('/api/my-company/brand').flush({ title: 'Bad Request', detail: 'The brand colour is too light to read.' }, { status: 400, statusText: 'Bad Request' });
      await settle();

      expect(q('[data-testid=brand-problem]')!.textContent).toContain('no aceptó');
      expect(theme.set).not.toHaveBeenCalled();
    });
  });
});
