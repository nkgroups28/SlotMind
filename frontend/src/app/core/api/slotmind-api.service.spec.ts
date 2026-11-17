import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting
} from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Appointment } from '../../models/appointment.model';
import { Provider } from '../../models/provider.model';
import { Slot } from '../../models/slot.model';
import { Suggestion } from '../../models/suggestion.model';
import { SlotmindApiService } from './slotmind-api.service';

describe('SlotmindApiService', () => {
  let service: SlotmindApiService;
  let httpTestingController: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });

    service = TestBed.inject(SlotmindApiService);
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTestingController.verify();
  });

  it('gets appointments without a status filter', () => {
    const appointments: Appointment[] = [];

    service.getAppointments().subscribe((result) => {
      expect(result).toEqual(appointments);
    });

    const request = httpTestingController.expectOne('http://localhost:8081/api/appointments');
    expect(request.request.method).toBe('GET');
    expect(request.request.params.keys()).toEqual([]);
    request.flush(appointments);
  });

  it('gets appointments with an optional status filter', () => {
    const appointments: Appointment[] = [];

    service.getAppointments('CONFIRMED').subscribe((result) => {
      expect(result).toEqual(appointments);
    });

    const request = httpTestingController.expectOne(
      (req) => req.url === 'http://localhost:8081/api/appointments'
        && req.params.get('status') === 'CONFIRMED'
    );
    expect(request.request.method).toBe('GET');
    request.flush(appointments);
  });

  it('creates an appointment', () => {
    const appointment = {
      patientName: 'Alex Morgan',
      appointmentType: 'ROUTINE' as const,
      providerId: 'provider-1',
      slotId: 'slot-1',
      startTime: '2026-11-18T09:00:00'
    };
    const response: Appointment = {
      id: 'appointment-1',
      ...appointment,
      providerName: 'Dr. Rivera',
      status: 'CONFIRMED'
    };

    service.createAppointment(appointment).subscribe((result) => {
      expect(result).toEqual(response);
    });

    const request = httpTestingController.expectOne('http://localhost:8081/api/appointments');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(appointment);
    request.flush(response);
  });

  it('gets providers and updates provider status', () => {
    const providers: Provider[] = [];
    service.getProviders().subscribe((result) => expect(result).toEqual(providers));

    const getRequest = httpTestingController.expectOne('http://localhost:8081/api/providers');
    expect(getRequest.request.method).toBe('GET');
    getRequest.flush(providers);

    const provider: Provider = {
      id: 'provider-1',
      name: 'Dr. Rivera',
      specialty: 'GENERAL',
      status: 'AVAILABLE'
    };
    service.updateProviderStatus(provider.id, provider.status)
      .subscribe((result) => expect(result).toEqual(provider));

    const patchRequest = httpTestingController.expectOne(
      'http://localhost:8081/api/providers/provider-1/status'
    );
    expect(patchRequest.request.method).toBe('PATCH');
    expect(patchRequest.request.body).toEqual({ status: 'AVAILABLE' });
    patchRequest.flush(provider);
  });

  it('gets slots and updates slot status', () => {
    const slots: Slot[] = [];
    service.getSlots().subscribe((result) => expect(result).toEqual(slots));

    const getRequest = httpTestingController.expectOne('http://localhost:8081/api/slots');
    expect(getRequest.request.method).toBe('GET');
    getRequest.flush(slots);

    const slot: Slot = {
      id: 'slot-1',
      providerId: 'provider-1',
      startTime: '2026-11-18T09:00:00',
      durationMinutes: 30,
      status: 'OPEN'
    };
    service.updateSlotStatus(slot.id, slot.status)
      .subscribe((result) => expect(result).toEqual(slot));

    const patchRequest = httpTestingController.expectOne(
      'http://localhost:8081/api/slots/slot-1/status'
    );
    expect(patchRequest.request.method).toBe('PATCH');
    expect(patchRequest.request.body).toEqual({ status: 'OPEN' });
    patchRequest.flush(slot);
  });

  it('gets suggestions and generates a suggestion for an appointment', () => {
    const suggestions: Suggestion[] = [];
    service.getSuggestions('appointment-1').subscribe((result) => {
      expect(result).toEqual(suggestions);
    });

    const getRequest = httpTestingController.expectOne(
      'http://localhost:8081/api/appointments/appointment-1/suggestions'
    );
    expect(getRequest.request.method).toBe('GET');
    getRequest.flush(suggestions);

    let responseReceived = false;
    service.generateSuggestion('appointment-1').subscribe(() => {
      responseReceived = true;
    });

    const postRequest = httpTestingController.expectOne(
      'http://localhost:8081/api/appointments/appointment-1/suggest'
    );
    expect(postRequest.request.method).toBe('POST');
    expect(postRequest.request.body).toEqual({});
    postRequest.flush(null, { status: 202, statusText: 'Accepted' });
    expect(responseReceived).toBe(true);
  });

  it('updates a suggestion status', () => {
    const suggestion: Suggestion = {
      id: 'suggestion-1',
      appointmentId: 'appointment-1',
      recommendedSlotId: 'slot-2',
      alternateProviderId: null,
      confidence: 0.92,
      reasoning: 'An earlier slot is available.',
      status: 'ACCEPTED',
      triggerReason: 'INITIAL'
    };
    service.updateSuggestionStatus(suggestion.id, suggestion.status)
      .subscribe((result) => expect(result).toEqual(suggestion));

    const request = httpTestingController.expectOne(
      'http://localhost:8081/api/suggestions/suggestion-1'
    );
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body).toEqual({ status: 'ACCEPTED' });
    request.flush(suggestion);
  });
});
