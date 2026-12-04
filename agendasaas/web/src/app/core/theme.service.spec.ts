import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { provideApiConfiguration } from '../api/api-configuration';
import { ThemeService } from './theme.service';

describe('ThemeService', () => {
  let theme: ThemeService;
  let http: HttpTestingController;
  const root = document.documentElement.style;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideApiConfiguration(''), provideHttpClient(), provideHttpClientTesting()] });
    theme = TestBed.inject(ThemeService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => theme.reset());

  it('starts with the default brand and the default zone', () => {
    expect(theme.timeZone()).toBe('America/Argentina/Buenos_Aires');
    expect(root.getPropertyValue('--brand')).toBe('');
  });

  it('loads the company of the user and paints the page with its brand', async () => {
    const loading = theme.load();
    http.expectOne('/api/my-company').flush({ id: 7, name: 'Estética Sur', slug: 'estetica-sur', timezone: 'Europe/Madrid', brandColor: '#0B6E4F', radiusPx: 4 });
    await loading;

    expect(theme.company()?.name).toBe('Estética Sur');
    expect(theme.timeZone()).toBe('Europe/Madrid');
    expect(root.getPropertyValue('--brand')).toBe('#0B6E4F');
    expect(root.getPropertyValue('--radius')).toBe('4px');
  });

  it('keeps the default look when the company cannot be loaded (a user without a company, a failure)', async () => {
    const loading = theme.load();
    http.expectOne('/api/my-company').flush({ title: 'Forbidden' }, { status: 403, statusText: 'Forbidden' });
    await loading;

    expect(theme.company()).toBeNull();
    expect(root.getPropertyValue('--brand')).toBe('');
  });

  it('forgets the brand of the previous company on sign out', async () => {
    const loading = theme.load();
    http.expectOne('/api/my-company').flush({ id: 7, name: 'A', slug: 'a', timezone: 'Europe/Madrid', brandColor: '#0B6E4F', radiusPx: 4 });
    await loading;

    theme.reset();

    expect(root.getPropertyValue('--brand')).toBe('');
    expect(theme.company()).toBeNull();
    expect(theme.timeZone()).toBe('America/Argentina/Buenos_Aires');
  });
});
