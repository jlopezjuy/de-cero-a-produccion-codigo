import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { beforeEach, describe, expect, it } from 'vitest';
import { provideApiConfiguration } from '../api/api-configuration';
import { LoginPage } from './login.page';

describe('LoginPage', () => {
  let fixture: ComponentFixture<LoginPage>;
  let http: HttpTestingController;
  let navigated: string[];

  const el = () => fixture.nativeElement as HTMLElement;
  const settle = async () => {
    await new Promise(resolve => setTimeout(resolve, 0));
    fixture.detectChanges();
  };

  async function submit(username: string, password: string) {
    const user = el().querySelector<HTMLInputElement>('input[name=username]')!;
    const pass = el().querySelector<HTMLInputElement>('input[name=password]')!;
    user.value = username;
    user.dispatchEvent(new Event('input'));
    pass.value = password;
    pass.dispatchEvent(new Event('input'));
    el().querySelector<HTMLFormElement>('form')!.dispatchEvent(new Event('submit'));
    await settle();
  }

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({ providers: [provideApiConfiguration(''), provideHttpClient(), provideHttpClientTesting(), provideRouter([])] });
    http = TestBed.inject(HttpTestingController);
    navigated = [];
    TestBed.inject(Router).navigateByUrl = (async (url: string) => (navigated.push(url), true)) as never;
    fixture = TestBed.createComponent(LoginPage);
    fixture.detectChanges();
  });

  it('has labelled fields', () => {
    expect(el().querySelector('label[for=username]')).not.toBeNull();
    expect(el().querySelector('label[for=password]')).not.toBeNull();
    expect(el().querySelector<HTMLInputElement>('input[name=password]')!.type).toBe('password');
  });

  it('goes to the counter after a successful login', async () => {
    await submit('admin', 'secret');
    http.expectOne('/api/authenticate').flush({ id_token: 't' });
    await settle();

    expect(navigated).toEqual(['/mostrador']);
  });

  it('shows one generic message for a wrong password and stays on the page', async () => {
    await submit('admin', 'wrong');
    http.expectOne('/api/authenticate').flush({}, { status: 401, statusText: 'Unauthorized' });
    await settle();

    expect(el().querySelector('[role=alert]')?.textContent).toContain('Usuario o contraseña incorrectos');
    expect(navigated).toEqual([]);
  });

  it('shows a different message when the server fails', async () => {
    await submit('admin', 'secret');
    http.expectOne('/api/authenticate').flush({}, { status: 500, statusText: 'Server Error' });
    await settle();

    expect(el().querySelector('[role=alert]')?.textContent).toContain('No pudimos iniciar sesión');
    expect(el().querySelector('[role=alert]')?.textContent).not.toContain('incorrectos');
  });

  it('does not call the server with empty fields', async () => {
    await submit('', '');

    http.expectNone('/api/authenticate');
    expect(el().querySelector('[role=alert]')?.textContent).toContain('Completá usuario y contraseña');
  });
});
