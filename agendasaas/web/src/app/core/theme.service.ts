import { Injectable, computed, inject, signal } from '@angular/core';
import { Api } from '../api/api';
import { get } from '../api/fn/my-company-resource/get';
import { MyCompanyDto } from '../api/models';

const DEFAULT_ZONE = 'America/Argentina/Buenos_Aires';

/**
 * The company of the signed-in user: its name, its zone and its brand. The brand is two CSS variables on the
 * page (`--brand`, `--radius`); everything coloured in the app reads them, so one company's colour never needs a rebuild.
 */
@Injectable({ providedIn: 'root' })
export class ThemeService {
  private readonly api = inject(Api);
  private readonly current = signal<MyCompanyDto | null>(null);

  readonly company = this.current.asReadonly();
  readonly timeZone = computed(() => this.current()?.timezone ?? DEFAULT_ZONE);

  /** Loads the company of the token. Without one (no membership) the default look stays. */
  async load(): Promise<void> {
    try {
      this.set(await this.api.invoke(get));
    } catch {
      this.reset();
    }
  }

  /** Used after the owner saves a new brand. */
  set(company: MyCompanyDto): void {
    this.current.set(company);
    const style = document.documentElement.style;
    if (company.brandColor) style.setProperty('--brand', company.brandColor);
    if (company.radiusPx) style.setProperty('--radius', `${company.radiusPx}px`);
  }

  reset(): void {
    this.current.set(null);
    document.documentElement.style.removeProperty('--brand');
    document.documentElement.style.removeProperty('--radius');
  }
}
