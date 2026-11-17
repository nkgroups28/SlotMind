import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting
} from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Appointment } from '../../models/appointment.model';
import { FrontDeskDashboardComponent } from './front-desk-dashboard.component';

describe('FrontDeskDashboardComponent', () => {
  let fixture: ComponentFixture<FrontDeskDashboardComponent>;
  let httpTestingController: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FrontDeskDashboardComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    }).compileComponents();

    fixture = TestBed.createComponent(FrontDeskDashboardComponent);
    httpTestingController = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => {
    httpTestingController.verify();
  });

  it('shows loading state before rendering an empty state for an empty response', () => {
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Loading appointments');

    httpTestingController.expectOne('http://localhost:8081/api/appointments').flush([]);
    httpTestingController.expectOne('http://localhost:8081/api/providers').flush([]);
    httpTestingController.expectOne('http://localhost:8081/api/slots').flush([]);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('No appointments yet');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Total appointments');
  });

  it('keeps appointments and slots available when the providers request fails', () => {
    const appointments: Appointment[] = [{
      id: 'appointment-1',
      patientName: 'Jordan Lee',
      appointmentType: 'ROUTINE',
      providerId: 'provider-1',
      providerName: 'Dr. Morgan',
      slotId: 'slot-1',
      startTime: '2026-11-18T09:00:00',
      status: 'CONFIRMED'
    }];

    httpTestingController.expectOne('http://localhost:8081/api/appointments').flush(appointments);
    httpTestingController.expectOne('http://localhost:8081/api/providers')
      .flush({ message: 'Provider service unavailable' }, {
        status: 503,
        statusText: 'Service Unavailable'
      });
    httpTestingController.expectOne('http://localhost:8081/api/slots').flush([]);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Jordan Lee');
    expect(compiled.textContent).toContain('Provider service unavailable');
    expect(compiled.querySelector('#providers .metric-value')?.textContent?.trim()).toBe('—');
    expect(compiled.querySelector('#slots .metric-value')?.textContent?.trim()).toBe('0');
  });

  it('filters appointments by the selected backend status value', () => {
    const appointments: Appointment[] = [
      {
        id: 'appointment-1',
        patientName: 'Jordan Lee',
        appointmentType: 'ROUTINE',
        providerId: 'provider-1',
        providerName: 'Dr. Morgan',
        slotId: 'slot-1',
        startTime: '2026-11-18T09:00:00',
        status: 'CONFIRMED'
      },
      {
        id: 'appointment-2',
        patientName: 'Taylor Kim',
        appointmentType: 'FOLLOW_UP',
        providerId: 'provider-2',
        providerName: 'Dr. Patel',
        slotId: 'slot-2',
        startTime: '2026-11-18T10:00:00',
        status: 'RESCHEDULE_PENDING'
      }
    ];

    httpTestingController.expectOne('http://localhost:8081/api/appointments').flush(appointments);
    httpTestingController.expectOne('http://localhost:8081/api/providers').flush([]);
    httpTestingController.expectOne('http://localhost:8081/api/slots').flush([]);
    fixture.detectChanges();

    const filter = (fixture.nativeElement as HTMLElement).querySelector('select');
    expect(filter).not.toBeNull();
    if (!filter) {
      return;
    }

    filter.value = 'RESCHEDULE_PENDING';
    filter.dispatchEvent(new Event('change'));
    fixture.detectChanges();

    const tableText = (fixture.nativeElement as HTMLElement)
      .querySelector('tbody')?.textContent;
    expect(tableText).toContain('Taylor Kim');
    expect(tableText).not.toContain('Jordan Lee');
  });
});
