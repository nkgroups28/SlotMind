import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting
} from '@angular/common/http/testing';
import { ComponentFixture, fakeAsync, TestBed, tick } from '@angular/core/testing';
import { Appointment } from '../../models/appointment.model';
import { Suggestion } from '../../models/suggestion.model';
import { AppointmentSuggestionPanelComponent } from './appointment-suggestion-panel.component';

describe('AppointmentSuggestionPanelComponent', () => {
  let fixture: ComponentFixture<AppointmentSuggestionPanelComponent>;
  let httpTestingController: HttpTestingController;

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
    alternateProviderId: 'provider-2',
    confidence: 0.87,
    reasoning: 'An earlier slot matches the patient preference.',
    status: 'PENDING',
    triggerReason: 'PROVIDER_OFFLINE'
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AppointmentSuggestionPanelComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()]
    }).compileComponents();

    fixture = TestBed.createComponent(AppointmentSuggestionPanelComponent);
    fixture.componentRef.setInput('appointment', appointment);
    httpTestingController = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => {
    httpTestingController.verify({ ignoreCancelled: true });
  });

  it('renders suggestion details and normalizes fractional and percentage confidence values', () => {
    const acceptedSuggestion: Suggestion = {
      ...pendingSuggestion,
      id: 'suggestion-2',
      confidence: 82,
      alternateProviderId: null,
      status: 'ACCEPTED',
      triggerReason: 'INITIAL'
    };
    const rejectedSuggestion: Suggestion = {
      ...acceptedSuggestion,
      id: 'suggestion-3',
      status: 'REJECTED',
      triggerReason: 'SLOT_CANCELLED'
    };
    expandAndLoad([pendingSuggestion, acceptedSuggestion, rejectedSuggestion]);

    const content = fixture.nativeElement.textContent as string;
    expect(content).toContain('87%');
    expect(content).toContain('82%');
    expect(content).toContain('slot-2');
    expect(content).toContain('provider-2');
    expect(content).toContain('An earlier slot matches the patient preference.');
    expect(content).toContain('provider offline');
    expect(content).toContain('accepted');
    expect(content).toContain('rejected');
    expect(fixture.nativeElement.querySelectorAll('.accept-button').length).toBe(1);
    expect(fixture.nativeElement.querySelectorAll('.reject-button').length).toBe(1);
  });

  it('loads suggestions automatically for appointments awaiting rescheduling', () => {
    fixture.destroy();
    fixture = TestBed.createComponent(AppointmentSuggestionPanelComponent);
    fixture.componentRef.setInput('appointment', {
      ...appointment,
      status: 'RESCHEDULE_PENDING'
    });
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement)
      .querySelector('.suggestion-toggle')?.getAttribute('aria-expanded')).toBe('true');
    httpTestingController.expectOne(
      'http://localhost:8081/api/appointments/appointment-1/suggestions'
    ).flush([pendingSuggestion]);
    fixture.detectChanges();

    expect((fixture.nativeElement.textContent as string)).toContain('An earlier slot matches the patient preference.');
  });

  it('shows an empty state when an appointment has no suggestions', () => {
    expandAndLoad([]);

    expect((fixture.nativeElement.textContent as string)).toContain('No suggestions yet');
  });

  it('submits generation without expecting a body and polls until a suggestion arrives', fakeAsync(() => {
    expandAndLoad([]);
    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.generate-button')?.click();
    fixture.detectChanges();

    const generateRequest = httpTestingController.expectOne(
      'http://localhost:8081/api/appointments/appointment-1/suggest'
    );
    expect(generateRequest.request.method).toBe('POST');
    expect(generateRequest.request.body).toEqual({});
    generateRequest.flush(null, { status: 202, statusText: 'Accepted' });
    tick(0);
    fixture.detectChanges();

    httpTestingController.expectOne(
      'http://localhost:8081/api/appointments/appointment-1/suggestions'
    ).flush([]);
    tick(2_000);
    httpTestingController.expectOne(
      'http://localhost:8081/api/appointments/appointment-1/suggestions'
    ).flush([pendingSuggestion]);
    fixture.detectChanges();

    expect(fixture.componentInstance.polling).toBe(false);
    expect((fixture.nativeElement.textContent as string))
      .toContain('A new suggestion is ready for human review.');
    expect(fixture.nativeElement.textContent).toContain('An earlier slot matches the patient preference.');
  }));

  it('accepts a pending suggestion, refreshes it, and emits the decision', () => {
    expandAndLoad([pendingSuggestion]);
    spyOn(fixture.componentInstance.decisionCompleted, 'emit');

    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.accept-button')?.click();
    fixture.detectChanges();
    const patchRequest = httpTestingController.expectOne(
      'http://localhost:8081/api/suggestions/suggestion-1'
    );
    expect(patchRequest.request.method).toBe('PATCH');
    expect(patchRequest.request.body).toEqual({ status: 'ACCEPTED' });
    expect((fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.reject-button')?.disabled)
      .toBe(true);

    const acceptedSuggestion = { ...pendingSuggestion, status: 'ACCEPTED' as const };
    patchRequest.flush(acceptedSuggestion);
    httpTestingController.expectOne(
      'http://localhost:8081/api/appointments/appointment-1/suggestions'
    ).flush([acceptedSuggestion]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Suggestion accepted.');
    expect(fixture.componentInstance.decisionCompleted.emit).toHaveBeenCalledWith('ACCEPTED');
  });

  it('rejects a pending suggestion and refreshes the suggestion list', () => {
    expandAndLoad([pendingSuggestion]);
    spyOn(fixture.componentInstance.decisionCompleted, 'emit');

    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.reject-button')?.click();
    const patchRequest = httpTestingController.expectOne(
      'http://localhost:8081/api/suggestions/suggestion-1'
    );
    expect(patchRequest.request.body).toEqual({ status: 'REJECTED' });

    const rejectedSuggestion = { ...pendingSuggestion, status: 'REJECTED' as const };
    patchRequest.flush(rejectedSuggestion);
    httpTestingController.expectOne(
      'http://localhost:8081/api/appointments/appointment-1/suggestions'
    ).flush([rejectedSuggestion]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Suggestion rejected.');
    expect(fixture.componentInstance.decisionCompleted.emit).toHaveBeenCalledWith('REJECTED');
  });

  it('shows generation and polling errors without continuing to poll', fakeAsync(() => {
    expandAndLoad([]);
    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.generate-button')?.click();
    httpTestingController.expectOne(
      'http://localhost:8081/api/appointments/appointment-1/suggest'
    ).flush({ message: 'Generation failed' }, {
      status: 503,
      statusText: 'Service Unavailable'
    });
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Generation failed');

    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.generate-button')?.click();
    httpTestingController.expectOne(
      'http://localhost:8081/api/appointments/appointment-1/suggest'
    ).flush(null, { status: 202, statusText: 'Accepted' });
    tick(0);
    httpTestingController.expectOne(
      'http://localhost:8081/api/appointments/appointment-1/suggestions'
    ).flush({ message: 'Suggestion service unavailable' }, {
      status: 503,
      statusText: 'Service Unavailable'
    });
    fixture.detectChanges();

    expect(fixture.componentInstance.polling).toBe(false);
    expect(fixture.nativeElement.textContent).toContain('Suggestion service unavailable');
    tick(4_000);
    httpTestingController.expectNone(
      'http://localhost:8081/api/appointments/appointment-1/suggestions'
    );
  }));

  it('does not overlap polling requests and reports a bounded timeout', fakeAsync(() => {
    expandAndLoad([]);
    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.generate-button')?.click();
    httpTestingController.expectOne(
      'http://localhost:8081/api/appointments/appointment-1/suggest'
    ).flush(null, { status: 202, statusText: 'Accepted' });
    tick(0);
    const firstPoll = httpTestingController.expectOne(
      'http://localhost:8081/api/appointments/appointment-1/suggestions'
    );

    tick(10_000);
    httpTestingController.expectNone(
      'http://localhost:8081/api/appointments/appointment-1/suggestions'
    );
    tick(50_000);
    fixture.detectChanges();

    expect(firstPoll.cancelled).toBe(true);
    expect(fixture.componentInstance.polling).toBe(false);
    expect(fixture.nativeElement.textContent)
      .toContain('No new suggestion appeared within one minute');
  }));

  it('cleans up an active polling request when destroyed', fakeAsync(() => {
    expandAndLoad([]);
    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.generate-button')?.click();
    httpTestingController.expectOne(
      'http://localhost:8081/api/appointments/appointment-1/suggest'
    ).flush(null, { status: 202, statusText: 'Accepted' });
    tick(0);
    const pollRequest = httpTestingController.expectOne(
      'http://localhost:8081/api/appointments/appointment-1/suggestions'
    );

    fixture.destroy();
    tick(4_000);
    expect(pollRequest.cancelled).toBe(true);
    httpTestingController.expectNone(
      'http://localhost:8081/api/appointments/appointment-1/suggestions'
    );
  }));

  function expandAndLoad(suggestions: Suggestion[]): void {
    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.suggestion-toggle')?.click();
    fixture.detectChanges();
    httpTestingController.expectOne(
      'http://localhost:8081/api/appointments/appointment-1/suggestions'
    ).flush(suggestions);
    fixture.detectChanges();
  }
});
