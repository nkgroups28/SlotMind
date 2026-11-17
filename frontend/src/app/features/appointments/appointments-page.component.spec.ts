import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting
} from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Appointment } from '../../models/appointment.model';
import { Suggestion } from '../../models/suggestion.model';
import { AppointmentsPageComponent } from './appointments-page.component';

describe('AppointmentsPageComponent', () => {
  let fixture: ComponentFixture<AppointmentsPageComponent>;
  let httpTestingController: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AppointmentsPageComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    }).compileComponents();

    fixture = TestBed.createComponent(AppointmentsPageComponent);
    httpTestingController = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => {
    httpTestingController.verify();
  });

  it('loads appointment fields and filters through the existing status endpoint', () => {
    const appointment: Appointment = {
      id: 'appointment-1',
      patientName: 'Jordan Lee',
      appointmentType: 'FOLLOW_UP',
      providerId: 'provider-1',
      providerName: 'Dr. Morgan',
      slotId: 'slot-1',
      startTime: '2026-11-18T09:00:00',
      status: 'CONFIRMED'
    };

    const initialRequest = httpTestingController.expectOne(
      (request) => request.url === 'http://localhost:8081/api/appointments'
        && request.params.keys().length === 0
    );
    initialRequest.flush([appointment]);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Appointments loaded: 1.');
    expect(compiled.textContent).toContain('Jordan Lee');
    expect(compiled.textContent).toContain('slot-1');

    const filter = compiled.querySelector('select');
    expect(filter).not.toBeNull();
    if (!filter) {
      return;
    }

    filter.value = 'RESCHEDULE_PENDING';
    filter.dispatchEvent(new Event('change'));
    fixture.detectChanges();

    const filteredRequest = httpTestingController.expectOne(
      (request) => request.url === 'http://localhost:8081/api/appointments'
        && request.params.get('status') === 'RESCHEDULE_PENDING'
    );
    expect(filteredRequest.request.method).toBe('GET');
    filteredRequest.flush([]);
    fixture.detectChanges();

    expect(compiled.textContent).toContain('No appointments found');
  });

  it('shows an API error and can retry the request', () => {
    httpTestingController.expectOne('http://localhost:8081/api/appointments')
      .flush({ message: 'Appointment service unavailable' }, {
        status: 503,
        statusText: 'Service Unavailable'
      });
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent)
      .toContain('Appointment service unavailable');

    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.retry-button')?.click();
    fixture.detectChanges();

    httpTestingController.expectOne('http://localhost:8081/api/appointments').flush([]);
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('No appointments found');
  });

  it('refreshes the appointment list and slots after accepting a suggestion', () => {
    const appointment: Appointment = {
      id: 'appointment-1',
      patientName: 'Jordan Lee',
      appointmentType: 'FOLLOW_UP',
      providerId: 'provider-1',
      providerName: 'Dr. Morgan',
      slotId: 'slot-1',
      startTime: '2026-11-18T09:00:00',
      status: 'CONFIRMED'
    };
    const pendingSuggestion: Suggestion = {
      id: 'suggestion-1',
      appointmentId: appointment.id,
      recommendedSlotId: 'slot-2',
      alternateProviderId: null,
      confidence: 0.87,
      reasoning: 'An earlier slot is available.',
      status: 'PENDING',
      triggerReason: 'INITIAL'
    };

    httpTestingController.expectOne('http://localhost:8081/api/appointments')
      .flush([appointment]);
    fixture.detectChanges();

    (fixture.nativeElement as HTMLElement)
      .querySelector<HTMLButtonElement>('.suggestion-toggle')?.click();
    fixture.detectChanges();
    httpTestingController.expectOne(
      'http://localhost:8081/api/appointments/appointment-1/suggestions'
    ).flush([pendingSuggestion]);
    fixture.detectChanges();

    (fixture.nativeElement as HTMLElement)
      .querySelector<HTMLButtonElement>('.accept-button')?.click();
    const patchRequest = httpTestingController.expectOne(
      'http://localhost:8081/api/suggestions/suggestion-1'
    );
    patchRequest.flush({ ...pendingSuggestion, status: 'ACCEPTED' });
    httpTestingController.expectOne(
      'http://localhost:8081/api/appointments/appointment-1/suggestions'
    ).flush([{ ...pendingSuggestion, status: 'ACCEPTED' }]);

    httpTestingController.expectOne('http://localhost:8081/api/appointments')
      .flush([{ ...appointment, status: 'RESCHEDULED' }]);
    httpTestingController.expectOne('http://localhost:8081/api/slots').flush([]);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent)
      .toContain('Slot availability refreshed (0 slots).');
  });
});
