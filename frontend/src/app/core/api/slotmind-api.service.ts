import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import {
  Appointment,
  AppointmentStatus,
  CreateAppointmentRequest
} from '../../models/appointment.model';
import { Provider, ProviderStatus } from '../../models/provider.model';
import { Slot, SlotStatus } from '../../models/slot.model';
import { Suggestion, SuggestionStatus } from '../../models/suggestion.model';

const API_BASE_URL = 'http://localhost:8081/api';

@Injectable({
  providedIn: 'root'
})
export class SlotmindApiService {
  constructor(private readonly http: HttpClient) {}

  getAppointments(status?: AppointmentStatus): Observable<Appointment[]> {
    let params = new HttpParams();
    if (status) {
      params = params.set('status', status);
    }

    return this.http.get<Appointment[]>(`${API_BASE_URL}/appointments`, { params });
  }

  createAppointment(appointment: CreateAppointmentRequest): Observable<Appointment> {
    return this.http.post<Appointment>(`${API_BASE_URL}/appointments`, appointment);
  }

  getProviders(): Observable<Provider[]> {
    return this.http.get<Provider[]>(`${API_BASE_URL}/providers`);
  }

  updateProviderStatus(id: string, status: ProviderStatus): Observable<Provider> {
    return this.http.patch<Provider>(
      `${API_BASE_URL}/providers/${encodeURIComponent(id)}/status`,
      { status }
    );
  }

  getSlots(): Observable<Slot[]> {
    return this.http.get<Slot[]>(`${API_BASE_URL}/slots`);
  }

  updateSlotStatus(id: string, status: SlotStatus): Observable<Slot> {
    return this.http.patch<Slot>(
      `${API_BASE_URL}/slots/${encodeURIComponent(id)}/status`,
      { status }
    );
  }

  getSuggestions(appointmentId: string): Observable<Suggestion[]> {
    return this.http.get<Suggestion[]>(
      `${API_BASE_URL}/appointments/${encodeURIComponent(appointmentId)}/suggestions`
    );
  }

  generateSuggestion(appointmentId: string): Observable<void> {
    return this.http.post<void>(
      `${API_BASE_URL}/appointments/${encodeURIComponent(appointmentId)}/suggest`,
      {}
    );
  }

  updateSuggestionStatus(id: string, status: SuggestionStatus): Observable<Suggestion> {
    return this.http.patch<Suggestion>(
      `${API_BASE_URL}/suggestions/${encodeURIComponent(id)}`,
      { status }
    );
  }
}
