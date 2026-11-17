import { CommonModule } from '@angular/common';
import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { getApiErrorMessage } from '../../core/api/api-error-message';
import { SlotmindApiService } from '../../core/api/slotmind-api.service';
import { Slot } from '../../models/slot.model';
import { DashboardHeaderComponent } from '../dashboard/components/dashboard-header.component';
import { DashboardSidebarComponent } from '../dashboard/components/dashboard-sidebar.component';

@Component({
  selector: 'app-slots-page',
  standalone: true,
  imports: [CommonModule, DashboardHeaderComponent, DashboardSidebarComponent],
  templateUrl: './slots-page.component.html',
  styleUrl: './slots-page.component.css'
})
export class SlotsPageComponent implements OnInit {
  private readonly api = inject(SlotmindApiService);
  private readonly destroyRef = inject(DestroyRef);

  slots: Slot[] = [];
  loading = true;
  cancellingSlotId: string | null = null;
  loadError: string | null = null;
  actionError: string | null = null;
  successMessage: string | null = null;

  ngOnInit(): void {
    this.loadSlots();
  }

  loadSlots(preserveSuccess = false): void {
    this.loading = true;
    this.loadError = null;
    this.slots = [];
    if (!preserveSuccess) {
      this.successMessage = null;
    }

    this.api.getSlots().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (slots) => {
        this.slots = slots;
        this.loading = false;
      },
      error: (error: unknown) => {
        this.loadError = getApiErrorMessage(error);
        this.loading = false;
      }
    });
  }

  cancelSlot(slot: Slot): void {
    if (slot.status === 'CANCELLED' || this.cancellingSlotId !== null) {
      return;
    }

    this.cancellingSlotId = slot.id;
    this.actionError = null;
    this.successMessage = null;

    this.api.updateSlotStatus(slot.id, 'CANCELLED')
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.cancellingSlotId = null;
          this.successMessage = `Slot ${slot.id} cancelled successfully.`;
          this.loadSlots(true);
        },
        error: (error: unknown) => {
          this.actionError = getApiErrorMessage(error);
          this.cancellingSlotId = null;
        }
      });
  }

  formatEnum(value: string): string {
    return value.toLowerCase().replace(/_/g, ' ');
  }

  statusClass(status: Slot['status']): string {
    return `status-${status.toLowerCase()}`;
  }
}
