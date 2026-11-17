export type SlotStatus = 'OPEN' | 'BOOKED' | 'CANCELLED';

export interface Slot {
  id: string;
  providerId: string;
  startTime: string;
  durationMinutes: number;
  status: SlotStatus;
}
