import { HttpErrorResponse } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Api } from '../api/api';
import { parseToken } from './token';
import { authorize } from '../api/fn/authenticate-controller/authorize';

const TOKEN_KEY = 'as.token';

/** Thrown for a rejected login. It never says whether the user exists. */
export class InvalidCredentialsError extends Error {
  constructor() {
    super('Invalid username or password.');
  }
}

/**
 * Holds the JWT. It lives in sessionStorage: it survives a reload but not closing the tab.
 * The token is not readable by other sites; an XSS flaw could still read it, so the app never renders untrusted HTML.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly api = inject(Api);
  private readonly stored = signal<string | null>(sessionStorage.getItem(TOKEN_KEY));

  readonly token = this.stored.asReadonly();
  readonly isAuthenticated = computed(() => this.stored() !== null);
  /** What the token says about the user: roles and company. Used to show or hide controls; the server decides what is allowed. */
  readonly session = computed(() => parseToken(this.stored()));

  async login(username: string, password: string): Promise<void> {
    try {
      const response = await this.api.invoke(authorize, { body: { username, password } });
      if (!response.id_token) throw new Error('The server did not return a token.');
      sessionStorage.setItem(TOKEN_KEY, response.id_token);
      this.stored.set(response.id_token);
    } catch (error) {
      if (error instanceof HttpErrorResponse && error.status === 401) throw new InvalidCredentialsError();
      throw error;
    }
  }

  logout(): void {
    sessionStorage.removeItem(TOKEN_KEY);
    this.stored.set(null);
  }
}
