import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { beforeEach, describe, expect, it } from 'vitest';
import { provideApiConfiguration } from './api/api-configuration';
import { routes } from './app.routes';

describe('routes', () => {
  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideApiConfiguration(''), provideRouter(routes), provideHttpClient(), provideHttpClientTesting()],
    });
  });

  it('sends a signed-out visitor to the login page', async () => {
    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl('/agenda');

    expect(TestBed.inject(Router).url).toBe('/login');
  });

  it('lets a signed-in user reach the agenda, which is also the home page', async () => {
    sessionStorage.setItem('dt.token', 't');
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      providers: [provideApiConfiguration(''), provideRouter(routes), provideHttpClient(), provideHttpClientTesting()],
    });
    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl('/');

    expect(TestBed.inject(Router).url).toBe('/agenda');
    TestBed.inject(HttpTestingController).match(() => true);
  });
});
