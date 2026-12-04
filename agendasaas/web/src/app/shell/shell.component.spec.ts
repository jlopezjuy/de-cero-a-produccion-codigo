import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthService } from '../core/auth.service';
import { ThemeService } from '../core/theme.service';
import { Shell } from './shell.component';

describe('Shell', () => {
  let fixture: ComponentFixture<Shell>;
  const theme = { load: vi.fn().mockResolvedValue(undefined), reset: vi.fn(), company: signal<{ name: string } | null>({ name: 'Barbería Norte' }) };
  const auth = { logout: vi.fn(), session: signal({ login: 'dueno-norte', companyId: 1, roles: ['ROLE_OWNER'] }) };
  const el = () => fixture.nativeElement as HTMLElement;

  beforeEach(async () => {
    vi.clearAllMocks();
    TestBed.configureTestingModule({
      providers: [provideRouter([{ path: 'login', component: Shell }]), { provide: ThemeService, useValue: theme }, { provide: AuthService, useValue: auth }],
    });
    fixture = TestBed.createComponent(Shell);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  });

  it('loads the company of the user to paint the page with its brand', () => {
    expect(theme.load).toHaveBeenCalledOnce();
  });

  it('shows the company and the user, and the two sections', () => {
    expect(el().querySelector('header')!.textContent).toContain('Barbería Norte');
    expect(el().querySelector('header')!.textContent).toContain('dueno-norte');
    const links = Array.from(el().querySelectorAll('nav a')).map(a => a.textContent!.trim());
    expect(links).toEqual(['Agenda', 'Configuración']);
  });

  it('has a link to skip the navigation', () => {
    expect(el().querySelector('a[href="#contenido"]')).not.toBeNull();
    expect(el().querySelector('main#contenido')).not.toBeNull();
  });

  it('signing out forgets the token and the brand of the company and goes to the login', async () => {
    const router = TestBed.inject(Router);
    const navigate = vi.spyOn(router, 'navigateByUrl');

    el().querySelector<HTMLButtonElement>('button[data-testid=logout]')!.click();
    await fixture.whenStable();

    expect(auth.logout).toHaveBeenCalledOnce();
    expect(theme.reset).toHaveBeenCalledOnce();
    expect(navigate).toHaveBeenCalledWith('/login');
  });
});
