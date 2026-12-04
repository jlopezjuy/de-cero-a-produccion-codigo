import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import { AuthService } from './auth.service';

const LOGIN_PATH = '/api/authenticate';

/** Adds the token to API calls and signs out when the server says it is no longer valid. */
export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const isLogin = request.url.endsWith(LOGIN_PATH);
  const token = auth.token();

  const outgoing = token && !isLogin ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : request;
  return next(outgoing).pipe(
    tap({
      error: error => {
        if (error instanceof HttpErrorResponse && error.status === 401 && !isLogin) {
          auth.logout();
          void router.navigateByUrl('/login');
        }
      },
    }),
  );
};
