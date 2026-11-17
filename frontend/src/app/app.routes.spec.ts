import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { SlotmindApiService } from './core/api/slotmind-api.service';
import { AppointmentsPageComponent } from './features/appointments/appointments-page.component';
import { FrontDeskDashboardComponent } from './features/dashboard/front-desk-dashboard.component';
import { ProvidersPageComponent } from './features/providers/providers-page.component';
import { SlotsPageComponent } from './features/slots/slots-page.component';
import { appRoutes } from './app.routes';

describe('appRoutes', () => {
  it('navigates to each page and highlights the active sidebar route', async () => {
    const api = jasmine.createSpyObj<SlotmindApiService>(
      'SlotmindApiService',
      ['getAppointments', 'getProviders', 'getSlots']
    );
    api.getAppointments.and.returnValue(of([]));
    api.getProviders.and.returnValue(of([]));
    api.getSlots.and.returnValue(of([]));

    await TestBed.configureTestingModule({
      providers: [
        provideRouter(appRoutes),
        { provide: SlotmindApiService, useValue: api }
      ]
    }).compileComponents();

    const harness = await RouterTestingHarness.create();

    expect(await harness.navigateByUrl('/dashboard', FrontDeskDashboardComponent))
      .toEqual(jasmine.any(FrontDeskDashboardComponent));
    expect(await harness.navigateByUrl('/appointments', AppointmentsPageComponent))
      .toEqual(jasmine.any(AppointmentsPageComponent));
    expect(await harness.navigateByUrl('/providers', ProvidersPageComponent))
      .toEqual(jasmine.any(ProvidersPageComponent));
    expect(await harness.navigateByUrl('/slots', SlotsPageComponent))
      .toEqual(jasmine.any(SlotsPageComponent));

    const activeLink = harness.routeNativeElement?.querySelector(
      'a[href="/slots"].navigation-link-active'
    );
    expect(activeLink).not.toBeNull();
  });
});
