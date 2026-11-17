import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Appointment, AppointmentStatus } from '../../models/appointment.model';
import { Provider } from '../../models/provider.model';
import { Slot } from '../../models/slot.model';
import { SlotmindApiService } from '../../core/api/slotmind-api.service';
import { getApiErrorMessage } from '../../core/api/api-error-message';
import { AppointmentsTableComponent, AppointmentStatusFilter } from './components/appointments-table.component';
import { DashboardHeaderComponent } from './components/dashboard-header.component';
import { DashboardSidebarComponent } from './components/dashboard-sidebar.component';
import { SummaryCardsComponent } from './components/summary-cards.component';

@Component({
  selector: 'app-front-desk-dashboard',
  standalone: true,
  imports: [
    AppointmentsTableComponent,
    DashboardHeaderComponent,
    DashboardSidebarComponent,
    SummaryCardsComponent
  ],
  templateUrl: './front-desk-dashboard.component.html',
  styleUrl: './front-desk-dashboard.component.css'
})
export class FrontDeskDashboardComponent implements OnInit {
  private readonly api = inject(SlotmindApiService);
  private readonly destroyRef = inject(DestroyRef);

  appointments: Appointment[] = [];
  providers: Provider[] = [];
  slots: Slot[] = [];

  selectedStatus: AppointmentStatusFilter = 'ALL';

  appointmentsLoading = true;
  providersLoading = true;
  slotsLoading = true;

  appointmentsError: string | null = null;
  providersError: string | null = null;
  slotsError: string | null = null;

  get totalAppointments(): number | null {
    return this.appointmentsError ? null : this.appointments.length;
  }

  get pendingAppointments(): number | null {
    return this.appointmentsError
      ? null
      : this.appointments.filter((appointment) => appointment.status === 'RESCHEDULE_PENDING').length;
  }

  get availableProviders(): number | null {
    return this.providersError
      ? null
      : this.providers.filter((provider) => provider.status === 'AVAILABLE').length;
  }

  get openSlots(): number | null {
    return this.slotsError
      ? null
      : this.slots.filter((slot) => slot.status === 'OPEN').length;
  }

  ngOnInit(): void {
    this.loadAppointments();
    this.loadProviders();
    this.loadSlots();
  }

  loadAppointments(): void {
    this.appointmentsLoading = true;
    this.appointmentsError = null;
    this.appointments = [];

    this.api.getAppointments()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (appointments) => {
          this.appointments = appointments;
          this.appointmentsLoading = false;
        },
        error: (error: unknown) => {
          this.appointmentsError = getApiErrorMessage(error);
          this.appointmentsLoading = false;
        }
      });
  }

  loadProviders(): void {
    this.providersLoading = true;
    this.providersError = null;
    this.providers = [];

    this.api.getProviders()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (providers) => {
          this.providers = providers;
          this.providersLoading = false;
        },
        error: (error: unknown) => {
          this.providersError = getApiErrorMessage(error);
          this.providersLoading = false;
        }
      });
  }

  loadSlots(): void {
    this.slotsLoading = true;
    this.slotsError = null;
    this.slots = [];

    this.api.getSlots()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (slots) => {
          this.slots = slots;
          this.slotsLoading = false;
        },
        error: (error: unknown) => {
          this.slotsError = getApiErrorMessage(error);
          this.slotsLoading = false;
        }
      });
  }
}
