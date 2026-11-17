import { provideRouter, Router } from '@angular/router';
import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { AppComponent } from './app.component';
import { SlotmindApiService } from './core/api/slotmind-api.service';
import { appRoutes } from './app.routes';

describe('AppComponent', () => {
  beforeEach(async () => {
    const api = jasmine.createSpyObj<SlotmindApiService>(
      'SlotmindApiService',
      ['getAppointments', 'getProviders', 'getSlots']
    );
    api.getAppointments.and.returnValue(of([]));
    api.getProviders.and.returnValue(of([]));
    api.getSlots.and.returnValue(of([]));

    await TestBed.configureTestingModule({
      imports: [AppComponent],
      providers: [
        provideRouter(appRoutes),
        { provide: SlotmindApiService, useValue: api }
      ]
    }).compileComponents();
  });

  it('renders the default dashboard route from the root component', async () => {
    const fixture = TestBed.createComponent(AppComponent);
    const router = TestBed.inject(Router);
    await router.navigateByUrl('/');
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(router.url).toBe('/dashboard');
    expect(compiled.querySelector('app-front-desk-dashboard')).not.toBeNull();
    expect(compiled.textContent).toContain('SlotMind');
    expect(compiled.textContent).toContain('Front Desk');
  });
});
