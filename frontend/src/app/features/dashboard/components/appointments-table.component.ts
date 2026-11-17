import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';
import { Appointment, AppointmentStatus } from '../../../models/appointment.model';

export type AppointmentStatusFilter = AppointmentStatus | 'ALL';

@Component({
  selector: 'app-appointments-table',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './appointments-table.component.html',
  styleUrl: './appointments-table.component.css'
})
export class AppointmentsTableComponent {
  @Input() appointments: Appointment[] = [];
  @Input() selectedStatus: AppointmentStatusFilter = 'ALL';
  @Input() loading = true;
  @Input() error: string | null = null;

  @Output() statusFilterChange = new EventEmitter<AppointmentStatusFilter>();
  @Output() retry = new EventEmitter<void>();

  get filteredAppointments(): Appointment[] {
    if (this.selectedStatus === 'ALL') {
      return this.appointments;
    }
    return this.appointments.filter((appointment) => appointment.status === this.selectedStatus);
  }

  onStatusChange(event: Event): void {
    const status = (event.target as HTMLSelectElement).value;
    if (this.isStatusFilter(status)) {
      this.statusFilterChange.emit(status);
    }
  }

  formatEnum(value: string): string {
    return value.toLowerCase().replace(/_/g, ' ');
  }

  statusClass(status: AppointmentStatus): string {
    return `status-${status.toLowerCase().replace(/_/g, '-')}`;
  }

  private isStatusFilter(value: string): value is AppointmentStatusFilter {
    return value === 'ALL'
      || value === 'CONFIRMED'
      || value === 'RESCHEDULE_PENDING'
      || value === 'RESCHEDULED'
      || value === 'COMPLETED';
  }
}
