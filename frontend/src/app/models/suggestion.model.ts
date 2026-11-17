export type SuggestionStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED';

export type SuggestionTriggerReason =
  | 'INITIAL'
  | 'PROVIDER_OFFLINE'
  | 'SLOT_CANCELLED';

export interface Suggestion {
  id: string;
  appointmentId: string;
  recommendedSlotId: string;
  alternateProviderId: string | null;
  confidence: number;
  reasoning: string;
  status: SuggestionStatus;
  triggerReason: SuggestionTriggerReason;
}
