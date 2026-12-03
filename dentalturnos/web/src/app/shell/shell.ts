import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';

@Component({
  selector: 'dt-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="min-h-dvh bg-paper font-sans text-ink">
      <nav class="flex items-center gap-6 border-b border-line px-8 py-3" aria-label="Principal">
        <span class="font-display text-lg font-semibold">DentalTurnos</span>
        <a routerLink="/agenda" routerLinkActive="border-b-2 border-sage font-bold" class="py-1">Agenda</a>
        <a routerLink="/patients" routerLinkActive="border-b-2 border-sage font-bold" class="py-1">Pacientes</a>
        <a routerLink="/availability" routerLinkActive="border-b-2 border-sage font-bold" class="py-1">Disponibilidad</a>
        <button type="button" (click)="logout()" class="ml-auto rounded-card border border-line px-3 py-1.5 hover:bg-paper-deep focus-visible:outline-2 focus-visible:outline-sage">Salir</button>
      </nav>
      <router-outlet />
    </div>
  `,
})
export class Shell {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected logout() {
    this.auth.logout();
    void this.router.navigateByUrl('/login');
  }
}
