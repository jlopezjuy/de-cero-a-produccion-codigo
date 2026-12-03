import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService, InvalidCredentialsError } from '../core/auth.service';

@Component({
  selector: 'dt-login-page',
  imports: [FormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="grid min-h-dvh place-items-center bg-paper px-6">
      <form class="w-full max-w-sm" (submit)="submit($event)" novalidate>
        <p class="text-sm tracking-wide text-ink-soft">DentalTurnos · Recepción</p>
        <h1 class="mt-1 font-display text-4xl font-semibold tracking-tight">Ingresar</h1>

        <label for="username" class="mt-8 block font-bold">Usuario</label>
        <input id="username" name="username" autocomplete="username" [ngModel]="username()" (ngModelChange)="username.set($event)" class="mt-1 w-full rounded-card border border-line bg-white px-3 py-2 focus-visible:outline-2 focus-visible:outline-sage" />

        <label for="password" class="mt-5 block font-bold">Contraseña</label>
        <input id="password" name="password" type="password" autocomplete="current-password" [ngModel]="password()" (ngModelChange)="password.set($event)" class="mt-1 w-full rounded-card border border-line bg-white px-3 py-2 focus-visible:outline-2 focus-visible:outline-sage" />

        @if (error()) {
          <p role="alert" class="mt-5 rounded-card border border-terracotta bg-terracotta-soft px-3 py-2 text-terracotta-ink">{{ error() }}</p>
        }

        <button type="submit" [disabled]="busy()" class="mt-6 w-full rounded-card bg-sage px-4 py-2.5 font-bold text-white hover:bg-sage/90 disabled:opacity-60 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-sage">
          {{ busy() ? 'Ingresando…' : 'Ingresar' }}
        </button>
      </form>
    </main>
  `,
})
export class LoginPage {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly username = signal('');
  protected readonly password = signal('');
  protected readonly error = signal<string | null>(null);
  protected readonly busy = signal(false);

  protected async submit(event: Event) {
    event.preventDefault();
    if (!this.username().trim() || !this.password()) {
      this.error.set('Completá usuario y contraseña.');
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    try {
      await this.auth.login(this.username().trim(), this.password());
      await this.router.navigateByUrl('/agenda');
    } catch (e) {
      this.error.set(e instanceof InvalidCredentialsError ? 'Usuario o contraseña incorrectos.' : 'No pudimos iniciar sesión. Probá de nuevo en unos minutos.');
    } finally {
      this.busy.set(false);
    }
  }
}
