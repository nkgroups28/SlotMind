import { CommonModule } from '@angular/common';
import { Component, DestroyRef, EventEmitter, Input, OnInit, Output, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { exhaustMap, Subscription, takeUntil, tap, timer } from 'rxjs';
import { getApiErrorMessage } from '../../core/api/api-error-message';
import { SlotmindApiService } from '../../core/api/slotmind-api.service';
import { Appointment } from '../../models/appointment.model';
import { Suggestion, SuggestionStatus } from '../../models/suggestion.model';

@Component({
  selector: 'app-appointment-suggestion-panel',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './appointment-suggestion-panel.component.html'
})
export class AppointmentSuggestionPanelComponent implements OnInit {
  private readonly api = inject(SlotmindApiService);
  private readonly destroyRef = inject(DestroyRef);

  @Input({ required: true }) appointment!: Appointment;
  @Output() decisionCompleted = new EventEmitter<SuggestionStatus>();

  readonly pollIntervalMs = 2_000;
  readonly pollTimeoutMs = 60_000;

  expanded = false;
  suggestions: Suggestion[] = [];
  suggestionsLoaded = false;
  suggestionsLoading = false;
  suggestionsError: string | null = null;
  generationError: string | null = null;
  generationMessage: string | null = null;
  pollingError: string | null = null;
  polling = false;
  pollTimedOut = false;
  generating = false;
  processingSuggestionId: string | null = null;
  actionError: string | null = null;
  actionSuccess: string | null = null;
  private pollingSubscription: Subscription | null = null;

  ngOnInit(): void {
    if (this.appointment.status === 'RESCHEDULE_PENDING') {
      this.expanded = true;
      this.loadSuggestions();
    }
  }

  get hasPendingSuggestion(): boolean {
    return this.suggestions.some((suggestion) => suggestion.status === 'PENDING');
  }

  get canGenerateSuggestion(): boolean {
    return this.appointment.status === 'CONFIRMED'
      && this.suggestionsLoaded
      && !this.suggestionsLoading
      && !this.hasPendingSuggestion
      && !this.generating
      && !this.polling
      && this.processingSuggestionId === null;
  }

  toggleExpanded(): void {
    this.expanded = !this.expanded;
    if (this.expanded && !this.suggestionsLoaded && !this.suggestionsLoading) {
      this.loadSuggestions();
    }
  }

  refreshSuggestions(): void {
    if (this.suggestionsLoading || this.polling || this.generating) {
      return;
    }

    this.pollTimedOut = false;
    this.pollingError = null;
    this.loadSuggestions();
  }

  generateSuggestion(): void {
    if (!this.canGenerateSuggestion) {
      return;
    }

    const previousSuggestionIds = new Set(this.suggestions.map((suggestion) => suggestion.id));
    this.generationError = null;
    this.pollingError = null;
    this.pollTimedOut = false;
    this.generationMessage = null;
    this.generating = true;

    this.api.generateSuggestion(this.appointment.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.generating = false;
          this.generationMessage = 'Generation request accepted. Waiting for a suggestion…';
          this.startPolling(previousSuggestionIds);
        },
        error: (error: unknown) => {
          this.generating = false;
          this.generationError = getApiErrorMessage(error);
        }
      });
  }

  decide(suggestion: Suggestion, status: Extract<SuggestionStatus, 'ACCEPTED' | 'REJECTED'>): void {
    if (suggestion.status !== 'PENDING' || this.processingSuggestionId !== null || this.polling) {
      return;
    }

    this.processingSuggestionId = suggestion.id;
    this.actionError = null;
    this.actionSuccess = null;

    this.api.updateSuggestionStatus(suggestion.id, status)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.actionSuccess = status === 'ACCEPTED'
            ? 'Suggestion accepted. Appointment and slot data are refreshing.'
            : 'Suggestion rejected. Appointment data is refreshing.';
          this.refreshAfterDecision(status);
        },
        error: (error: unknown) => {
          this.processingSuggestionId = null;
          this.actionError = getApiErrorMessage(error);
        }
      });
  }

  confidencePercentage(confidence: number): number {
    return Math.round(confidence >= 0 && confidence <= 1 ? confidence * 100 : confidence);
  }

  confidenceBarWidth(confidence: number): number {
    return Math.max(0, Math.min(100, this.confidencePercentage(confidence)));
  }

  formatEnum(value: string): string {
    return value.toLowerCase().replace(/_/g, ' ');
  }

  statusClass(status: SuggestionStatus): string {
    return `suggestion-status-${status.toLowerCase()}`;
  }

  private loadSuggestions(): void {
    this.suggestionsLoading = true;
    this.suggestionsError = null;

    this.api.getSuggestions(this.appointment.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (suggestions) => {
          this.suggestions = suggestions;
          this.suggestionsLoaded = true;
          this.suggestionsLoading = false;
        },
        error: (error: unknown) => {
          this.suggestionsLoading = false;
          this.suggestionsError = getApiErrorMessage(error);
        }
      });
  }

  private startPolling(previousSuggestionIds: Set<string>): void {
    this.polling = true;
    this.pollTimedOut = false;

    this.pollingSubscription = timer(0, this.pollIntervalMs)
      .pipe(
        exhaustMap(() => this.api.getSuggestions(this.appointment.id)),
        takeUntil(timer(this.pollTimeoutMs).pipe(
          tap(() => {
            if (this.polling) {
              this.pollTimedOut = true;
              this.generationMessage = null;
            }
          })
        )),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe({
        next: (suggestions) => {
          this.suggestions = suggestions;
          this.suggestionsLoaded = true;
          const newSuggestionAvailable = suggestions.some(
            (suggestion) => !previousSuggestionIds.has(suggestion.id)
          );
          if (newSuggestionAvailable) {
            this.polling = false;
            this.generationMessage = 'A new suggestion is ready for human review.';
            this.stopPolling();
          }
        },
        error: (error: unknown) => {
          this.polling = false;
          this.pollingSubscription = null;
          this.generationMessage = null;
          this.pollingError = getApiErrorMessage(error);
        },
        complete: () => {
          this.polling = false;
          this.pollingSubscription = null;
        }
      });
  }

  private stopPolling(): void {
    this.polling = false;
    this.pollingSubscription?.unsubscribe();
    this.pollingSubscription = null;
  }

  private refreshAfterDecision(status: SuggestionStatus): void {
    this.suggestionsLoading = true;
    this.suggestionsError = null;

    this.api.getSuggestions(this.appointment.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (suggestions) => {
          this.suggestions = suggestions;
          this.suggestionsLoaded = true;
          this.suggestionsLoading = false;
          this.processingSuggestionId = null;
          this.decisionCompleted.emit(status);
        },
        error: (error: unknown) => {
          this.suggestionsLoading = false;
          this.processingSuggestionId = null;
          this.suggestionsError = `The decision was saved, but suggestions could not be refreshed: ${getApiErrorMessage(error)}`;
          this.decisionCompleted.emit(status);
        }
      });
  }
}
