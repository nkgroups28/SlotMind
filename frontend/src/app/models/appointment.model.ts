export type AppointmentType = 'ROUTINE' | 'URGENT' | 'FOLLOW_UP';

export type AppointmentStatus =
  | 'CONFIRMED'
  | 'RESCHEDULE_PENDING'
  | 'RESCHEDULED'
  | 'COMPLETED';

export interface Appointment {
  id: string;
  patientName: string;
  appointmentType: AppointmentType;
  providerId: string;
  providerName: string;
  slotId: string;
  startTime: string;
  status: AppointmentStatus;
}

export type CreateAppointmentRequest = Pick<
  Appointment,
  'patientName' | 'appointmentType' | 'providerId' | 'slotId' | 'startTime'
>;
