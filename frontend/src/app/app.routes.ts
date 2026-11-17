import { Routes } from '@angular/router';
import { AppointmentsPageComponent } from './features/appointments/appointments-page.component';
import { FrontDeskDashboardComponent } from './features/dashboard/front-desk-dashboard.component';
import { ProvidersPageComponent } from './features/providers/providers-page.component';
import { SlotsPageComponent } from './features/slots/slots-page.component';

export const appRoutes: Routes = [
  { path: 'dashboard', component: FrontDeskDashboardComponent },
  { path: 'appointments', component: AppointmentsPageComponent },
  { path: 'providers', component: ProvidersPageComponent },
  { path: 'slots', component: SlotsPageComponent },
  { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
  { path: '**', redirectTo: 'dashboard' }
];
