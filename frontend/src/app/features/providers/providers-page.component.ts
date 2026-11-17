import { CommonModule } from '@angular/common';
import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { getApiErrorMessage } from '../../core/api/api-error-message';
import { SlotmindApiService } from '../../core/api/slotmind-api.service';
import { Provider, ProviderStatus } from '../../models/provider.model';
import { DashboardHeaderComponent } from '../dashboard/components/dashboard-header.component';
import { DashboardSidebarComponent } from '../dashboard/components/dashboard-sidebar.component';

@Component({
  selector: 'app-providers-page',
  standalone: true,
  imports: [CommonModule, DashboardHeaderComponent, DashboardSidebarComponent],
  templateUrl: './providers-page.component.html',
  styleUrl: './providers-page.component.css'
})
export class ProvidersPageComponent implements OnInit {
  private readonly api = inject(SlotmindApiService);
  private readonly destroyRef = inject(DestroyRef);

  readonly statuses: ProviderStatus[] = ['AVAILABLE', 'BUSY', 'OFFLINE'];

  providers: Provider[] = [];
  loading = true;
  updatingProviderId: string | null = null;
  loadError: string | null = null;
  actionError: string | null = null;
  successMessage: string | null = null;

  ngOnInit(): void {
    this.loadProviders();
  }

  loadProviders(preserveSuccess = false): void {
    this.loading = true;
    this.loadError = null;
    this.providers = [];
    if (!preserveSuccess) {
      this.successMessage = null;
    }

    this.api.getProviders().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (providers) => {
        this.providers = providers;
        this.loading = false;
      },
      error: (error: unknown) => {
        this.loadError = getApiErrorMessage(error);
        this.loading = false;
      }
    });
  }

  changeProviderStatus(provider: Provider, event: Event): void {
    const status = (event.target as HTMLSelectElement).value;
    if (!this.isProviderStatus(status) || status === provider.status || this.updatingProviderId) {
      return;
    }

    this.updatingProviderId = provider.id;
    this.actionError = null;
    this.successMessage = null;

    this.api.updateProviderStatus(provider.id, status)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.updatingProviderId = null;
          this.successMessage = `${provider.name} status updated successfully.`;
          this.loadProviders(true);
        },
        error: (error: unknown) => {
          this.actionError = getApiErrorMessage(error);
          this.updatingProviderId = null;
        }
      });
  }

  formatEnum(value: string): string {
    return value.toLowerCase().replace(/_/g, ' ');
  }

  statusClass(status: ProviderStatus): string {
    return `status-${status.toLowerCase()}`;
  }

  private isProviderStatus(value: string): value is ProviderStatus {
    return value === 'AVAILABLE' || value === 'BUSY' || value === 'OFFLINE';
  }
}
