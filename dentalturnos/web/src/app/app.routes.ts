import { Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';

export const routes: Routes = [
  { path: 'login', loadComponent: () => import('./login/login.page').then(m => m.LoginPage) },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () => import('./shell/shell').then(m => m.Shell),
    children: [
      { path: 'agenda', loadComponent: () => import('./agenda/agenda.page').then(m => m.AgendaPage) },
      { path: 'patients', loadComponent: () => import('./patients/patients.page').then(m => m.PatientsPage) },
      { path: 'availability', loadComponent: () => import('./availability/availability.page').then(m => m.AvailabilityPage) },
      { path: '', pathMatch: 'full', redirectTo: 'agenda' },
    ],
  },
  { path: '**', redirectTo: '' },
];
