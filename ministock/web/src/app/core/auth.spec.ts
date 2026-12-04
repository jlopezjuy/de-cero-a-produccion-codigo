import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { beforeEach, describe, expect, it } from 'vitest';
import { provideApiConfiguration } from '../api/api-configuration';
import { AuthService, InvalidCredentialsError } from './auth.service';
import { authInterceptor } from './auth.interceptor';

describe('authentication', () => {
  let auth: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideApiConfiguration(''),
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  it('starts signed out', () => {
    expect(auth.isAuthenticated()).toBe(false);
  });

  it('signs in with the token the server returns', async () => {
    const login = auth.login('admin', 'secret');
    const request = http.expectOne('/api/authenticate');
    expect(request.request.body).toEqual({ username: 'admin', password: 'secret' });
    request.flush({ id_token: 'abc.def.ghi' });
    await login;

    expect(auth.isAuthenticated()).toBe(true);
    expect(auth.token()).toBe('abc.def.ghi');
  });

  it('a wrong password gives one generic error and keeps the user signed out', async () => {
    const login = auth.login('admin', 'wrong');
    http.expectOne('/api/authenticate').flush({}, { status: 401, statusText: 'Unauthorized' });

    await expect(login).rejects.toBeInstanceOf(InvalidCredentialsError);
    expect(auth.isAuthenticated()).toBe(false);
  });

  it('a server failure is not reported as bad credentials', async () => {
    const login = auth.login('admin', 'secret');
    http.expectOne('/api/authenticate').flush({}, { status: 500, statusText: 'Server Error' });

    await expect(login).rejects.not.toBeInstanceOf(InvalidCredentialsError);
  });

  it('signing out forgets the token, also after a reload', async () => {
    const login = auth.login('admin', 'secret');
    http.expectOne('/api/authenticate').flush({ id_token: 't' });
    await login;
    expect(sessionStorage.getItem('ms.token')).toBe('t');

    auth.logout();

    expect(auth.isAuthenticated()).toBe(false);
    expect(sessionStorage.getItem('ms.token')).toBeNull();
  });

  it('sends the token on API calls', async () => {
    const login = auth.login('admin', 'secret');
    http.expectOne('/api/authenticate').flush({ id_token: 't' });
    await login;

    TestBed.inject(HttpClient).get('/api/patients').subscribe();

    expect(http.expectOne('/api/patients').request.headers.get('Authorization')).toBe('Bearer t');
  });

  it('does not send a token to the login call', () => {
    sessionStorage.setItem('ms.token', 'old');
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      providers: [provideApiConfiguration(''), provideRouter([]), provideHttpClient(withInterceptors([authInterceptor])), provideHttpClientTesting()],
    });
    TestBed.inject(HttpClient).post('/api/authenticate', {}).subscribe();

    expect(TestBed.inject(HttpTestingController).expectOne('/api/authenticate').request.headers.has('Authorization')).toBe(false);
  });

  it('an expired token (401) signs out and sends the user to the login page', async () => {
    const login = auth.login('admin', 'secret');
    http.expectOne('/api/authenticate').flush({ id_token: 't' });
    await login;
    const router = TestBed.inject(Router);
    let target = '';
    router.navigateByUrl = (async (url: string) => ((target = url), true)) as never;

    TestBed.inject(HttpClient).get('/api/patients').subscribe({ error: () => undefined });
    http.expectOne('/api/patients').flush({}, { status: 401, statusText: 'Unauthorized' });

    expect(auth.isAuthenticated()).toBe(false);
    expect(target).toBe('/login');
  });
});
