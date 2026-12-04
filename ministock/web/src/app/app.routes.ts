import { Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';

export const routes: Routes = [
  { path: 'login', loadComponent: () => import('./login/login.page').then(m => m.LoginPage) },
  { path: 'mostrador', canActivate: [authGuard], loadComponent: () => import('./counter/counter.page').then(m => m.CounterPage) },
  { path: '', pathMatch: 'full', redirectTo: 'mostrador' },
  { path: '**', redirectTo: 'mostrador' },
];
