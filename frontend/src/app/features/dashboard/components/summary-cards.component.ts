import { Component, Input } from '@angular/core';

@Component({
  selector: 'app-summary-cards',
  standalone: true,
  templateUrl: './summary-cards.component.html',
  styleUrl: './summary-cards.component.css'
})
export class SummaryCardsComponent {
  @Input() totalAppointments: number | null = null;
  @Input() pendingAppointments: number | null = null;
  @Input() availableProviders: number | null = null;
  @Input() openSlots: number | null = null;

  @Input() appointmentsLoading = true;
  @Input() providersLoading = true;
  @Input() slotsLoading = true;
}
