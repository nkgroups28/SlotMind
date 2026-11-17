export type ProviderSpecialty = 'GENERAL' | 'SPECIALIST' | 'PEDIATRIC';

export type ProviderStatus = 'AVAILABLE' | 'BUSY' | 'OFFLINE';

export interface Provider {
  id: string;
  name: string;
  specialty: ProviderSpecialty;
  status: ProviderStatus;
}
