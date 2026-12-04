import { Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';

export const routes: Routes = [
  { path: 'login', loadComponent: () => import('./login/login.page').then(m => m.LoginPage) },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () => import('./shell/shell.component').then(m => m.Shell),
    children: [
      { path: 'agenda', loadComponent: () => import('./agenda/agenda.page').then(m => m.AgendaPage) },
      { path: 'configuracion', loadComponent: () => import('./setup/setup.page').then(m => m.SetupPage) },
      { path: '', pathMatch: 'full', redirectTo: 'agenda' },
    ],
  },
  { path: '**', redirectTo: '' },
];
