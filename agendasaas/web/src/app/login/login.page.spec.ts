import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthService, InvalidCredentialsError } from '../core/auth.service';
import { LoginPage } from './login.page';

describe('LoginPage', () => {
  let fixture: ComponentFixture<LoginPage>;
  const auth = { login: vi.fn() };
  const el = () => fixture.nativeElement as HTMLElement;
  const settle = async () => {
    await new Promise(resolve => setTimeout(resolve, 0));
    fixture.detectChanges();
  };
  async function fillAndSubmit(user: string, password: string) {
    for (const [name, value] of [['username', user], ['password', password]]) {
      const input = el().querySelector<HTMLInputElement>(`input[name=${name}]`)!;
      input.value = value;
      input.dispatchEvent(new Event('input'));
    }
    el().querySelector('form')!.dispatchEvent(new Event('submit'));
    await settle();
  }

  beforeEach(async () => {
    vi.clearAllMocks();
    TestBed.configureTestingModule({ providers: [provideRouter([]), { provide: AuthService, useValue: auth }] });
    fixture = TestBed.createComponent(LoginPage);
    fixture.detectChanges();
    await settle();
  });

  it('signs in and opens the agenda', async () => {
    auth.login.mockResolvedValue(undefined);
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);

    await fillAndSubmit('dueno-norte', 'secret');

    expect(auth.login).toHaveBeenCalledWith('dueno-norte', 'secret');
    expect(navigate).toHaveBeenCalledWith('/agenda');
  });

  it('asks for both fields before calling the server', async () => {
    await fillAndSubmit('dueno-norte', '');

    expect(auth.login).not.toHaveBeenCalled();
    expect(el().querySelector('[role=alert]')!.textContent).toContain('Completá');
  });

  it('gives one generic message for a wrong user or password', async () => {
    auth.login.mockRejectedValue(new InvalidCredentialsError());

    await fillAndSubmit('dueno-norte', 'wrong');

    expect(el().querySelector('[role=alert]')!.textContent).toContain('Usuario o contraseña incorrectos');
  });

  it('does not blame the credentials when the server fails', async () => {
    auth.login.mockRejectedValue(new Error('boom'));

    await fillAndSubmit('dueno-norte', 'secret');

    expect(el().querySelector('[role=alert]')!.textContent).toContain('No pudimos iniciar sesión');
  });
});
