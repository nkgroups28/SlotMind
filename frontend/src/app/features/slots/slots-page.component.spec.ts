import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting
} from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Slot } from '../../models/slot.model';
import { SlotsPageComponent } from './slots-page.component';

describe('SlotsPageComponent', () => {
  let fixture: ComponentFixture<SlotsPageComponent>;
  let httpTestingController: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SlotsPageComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    }).compileComponents();

    fixture = TestBed.createComponent(SlotsPageComponent);
    httpTestingController = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => {
    httpTestingController.verify();
  });

  it('disables cancellation for cancelled slots and refreshes after cancellation', () => {
    const slots: Slot[] = [
      {
        id: 'slot-open',
        providerId: 'provider-1',
        startTime: '2026-11-18T09:00:00',
        durationMinutes: 30,
        status: 'OPEN'
      },
      {
        id: 'slot-cancelled',
        providerId: 'provider-2',
        startTime: '2026-11-18T10:00:00',
        durationMinutes: 45,
        status: 'CANCELLED'
      }
    ];

    httpTestingController.expectOne('http://localhost:8081/api/slots').flush(slots);
    fixture.detectChanges();

    let rows = (fixture.nativeElement as HTMLElement).querySelectorAll('tbody tr');
    const openSlotButton = rows[0].querySelector<HTMLButtonElement>('.cancel-button');
    const cancelledSlotButton = rows[1].querySelector<HTMLButtonElement>('.cancel-button');
    expect(openSlotButton?.disabled).toBeFalse();
    expect(cancelledSlotButton?.disabled).toBeTrue();

    openSlotButton?.click();
    fixture.detectChanges();

    const updateRequest = httpTestingController.expectOne(
      'http://localhost:8081/api/slots/slot-open/status'
    );
    expect(updateRequest.request.method).toBe('PATCH');
    expect(updateRequest.request.body).toEqual({ status: 'CANCELLED' });
    updateRequest.flush({ ...slots[0], status: 'CANCELLED' });

    httpTestingController.expectOne('http://localhost:8081/api/slots')
      .flush([{ ...slots[0], status: 'CANCELLED' }, slots[1]]);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent)
      .toContain('Slot slot-open cancelled successfully.');
    rows = (fixture.nativeElement as HTMLElement).querySelectorAll('tbody tr');
    expect(rows[0].querySelector<HTMLButtonElement>('.cancel-button')?.disabled).toBeTrue();
  });

  it('shows loading and empty states after a successful empty response', () => {
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Loading slots');

    httpTestingController.expectOne('http://localhost:8081/api/slots').flush([]);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('No slots found');
  });

  it('shows an API error and offers a retry', () => {
    httpTestingController.expectOne('http://localhost:8081/api/slots')
      .flush({ message: 'Slot service unavailable' }, {
        status: 503,
        statusText: 'Service Unavailable'
      });
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Slot service unavailable');
    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.retry-button')?.click();
    fixture.detectChanges();

    httpTestingController.expectOne('http://localhost:8081/api/slots').flush([]);
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('No slots found');
  });
});
