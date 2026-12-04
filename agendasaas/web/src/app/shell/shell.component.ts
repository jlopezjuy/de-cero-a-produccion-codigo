import { ChangeDetectionStrategy, Component, OnInit, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { ThemeService } from '../core/theme.service';

/** The frame of the panel: company, sections, sign out. It loads the company so every page is painted with its brand. */
@Component({
  selector: 'as-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <a href="#contenido" class="sr-only focus:not-sr-only focus:absolute focus:left-2 focus:top-2 focus:rounded-brand focus:bg-card focus:px-3 focus:py-2">Saltar al contenido</a>
    <header class="border-b border-line bg-card">
      <div class="mx-auto flex max-w-6xl flex-wrap items-center gap-x-6 gap-y-2 px-6 py-3">
        <p class="text-lg font-bold text-brand">{{ theme.company()?.name ?? 'AgendaSaaS' }}</p>
        <nav aria-label="Secciones" class="flex gap-1">
          <a routerLink="/agenda" routerLinkActive="bg-brand-soft" class="rounded-brand px-3 py-1.5 font-semibold hover:bg-brand-soft focus-visible:outline-2 focus-visible:outline-brand">Agenda</a>
          <a routerLink="/configuracion" routerLinkActive="bg-brand-soft" class="rounded-brand px-3 py-1.5 font-semibold hover:bg-brand-soft focus-visible:outline-2 focus-visible:outline-brand">Configuración</a>
        </nav>
        <p class="ml-auto text-sm text-ink-soft">{{ auth.session()?.login }}</p>
        <button type="button" data-testid="logout" class="rounded-brand border border-line px-3 py-1.5 text-sm font-semibold hover:bg-brand-soft focus-visible:outline-2 focus-visible:outline-brand" (click)="logout()">Salir</button>
      </div>
    </header>
    <main id="contenido" class="mx-auto max-w-6xl px-6 py-8"><router-outlet /></main>
  `,
})
export class Shell implements OnInit {
  protected readonly auth = inject(AuthService);
  protected readonly theme = inject(ThemeService);
  private readonly router = inject(Router);

  ngOnInit() {
    void this.theme.load();
  }

  protected async logout() {
    this.auth.logout();
    this.theme.reset();
    await this.router.navigateByUrl('/login');
  }
}
