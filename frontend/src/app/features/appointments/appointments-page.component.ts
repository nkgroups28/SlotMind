import { CommonModule } from '@angular/common';
import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { SlotmindApiService } from '../../core/api/slotmind-api.service';
import { getApiErrorMessage } from '../../core/api/api-error-message';
import { Appointment, AppointmentStatus } from '../../models/appointment.model';
import { SuggestionStatus } from '../../models/suggestion.model';
import { AppointmentSuggestionPanelComponent } from './appointment-suggestion-panel.component';
import { DashboardHeaderComponent } from '../dashboard/components/dashboard-header.component';
import { DashboardSidebarComponent } from '../dashboard/components/dashboard-sidebar.component';

type StatusFilter = AppointmentStatus | 'ALL';

@Component({
  selector: 'app-appointments-page',
  standalone: true,
  imports: [
    CommonModule,
    AppointmentSuggestionPanelComponent,
    DashboardHeaderComponent,
    DashboardSidebarComponent
  ],
  templateUrl: './appointments-page.component.html',
  styleUrl: './appointments-page.component.css'
})
export class AppointmentsPageComponent implements OnInit {
  private readonly api = inject(SlotmindApiService);
  private readonly destroyRef = inject(DestroyRef);

  appointments: Appointment[] = [];
  selectedStatus: StatusFilter = 'ALL';
  loading = true;
  error: string | null = null;
  successMessage: string | null = null;
  slotsRefreshError: string | null = null;
  slotsRefreshMessage: string | null = null;

  ngOnInit(): void {
    this.loadAppointments();
  }

  loadAppointments(): void {
    this.loading = true;
    this.error = null;
    this.successMessage = null;
    this.slotsRefreshError = null;
    this.slotsRefreshMessage = null;
    this.appointments = [];

    const request = this.selectedStatus === 'ALL'
      ? this.api.getAppointments()
      : this.api.getAppointments(this.selectedStatus);

    request.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (appointments) => {
        this.appointments = appointments;
        this.loading = false;
        this.successMessage = `Appointments loaded: ${appointments.length}.`;
      },
      error: (error: unknown) => {
        this.error = getApiErrorMessage(error);
        this.loading = false;
      }
    });
  }

  onStatusChange(event: Event): void {
    const status = (event.target as HTMLSelectElement).value;
    if (this.isStatusFilter(status)) {
      this.selectedStatus = status;
      this.loadAppointments();
    }
  }

  formatEnum(value: string): string {
    return value.toLowerCase().replace(/_/g, ' ');
  }

  onSuggestionDecision(status: SuggestionStatus): void {
    this.loadAppointments();
    if (status === 'ACCEPTED') {
      this.refreshSlots();
    }
  }

  statusClass(status: AppointmentStatus): string {
    return `status-${status.toLowerCase().replace(/_/g, '-')}`;
  }

  private refreshSlots(): void {
    this.api.getSlots()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (slots) => {
          this.slotsRefreshMessage = `Slot availability refreshed (${slots.length} slots).`;
        },
        error: (error: unknown) => {
          this.slotsRefreshError = `Suggestion was accepted, but slots could not be refreshed: ${getApiErrorMessage(error)}`;
        }
      });
  }

  private isStatusFilter(value: string): value is StatusFilter {
    return value === 'ALL'
      || value === 'CONFIRMED'
      || value === 'RESCHEDULE_PENDING'
      || value === 'RESCHEDULED'
      || value === 'COMPLETED';
  }
}
