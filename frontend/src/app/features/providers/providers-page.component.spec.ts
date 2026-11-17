import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting
} from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Provider } from '../../models/provider.model';
import { ProvidersPageComponent } from './providers-page.component';

describe('ProvidersPageComponent', () => {
  let fixture: ComponentFixture<ProvidersPageComponent>;
  let httpTestingController: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ProvidersPageComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    }).compileComponents();

    fixture = TestBed.createComponent(ProvidersPageComponent);
    httpTestingController = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => {
    httpTestingController.verify();
  });

  it('updates provider status and refreshes the provider list', () => {
    const provider: Provider = {
      id: 'provider-1',
      name: 'Dr. Morgan',
      specialty: 'GENERAL',
      status: 'AVAILABLE'
    };

    httpTestingController.expectOne('http://localhost:8081/api/providers').flush([provider]);
    fixture.detectChanges();

    const select = (fixture.nativeElement as HTMLElement).querySelector<HTMLSelectElement>(
      '.status-select'
    );
    expect(select).not.toBeNull();
    if (!select) {
      return;
    }

    select.value = 'BUSY';
    select.dispatchEvent(new Event('change'));
    fixture.detectChanges();

    const updateRequest = httpTestingController.expectOne(
      'http://localhost:8081/api/providers/provider-1/status'
    );
    expect(updateRequest.request.method).toBe('PATCH');
    expect(updateRequest.request.body).toEqual({ status: 'BUSY' });
    updateRequest.flush({ ...provider, status: 'BUSY' });

    httpTestingController.expectOne('http://localhost:8081/api/providers')
      .flush([{ ...provider, status: 'BUSY' }]);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Dr. Morgan status updated successfully.');
    expect(compiled.querySelector<HTMLSelectElement>('.status-select')?.value).toBe('BUSY');
  });

  it('shows loading and empty states after a successful empty response', () => {
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Loading providers');

    httpTestingController.expectOne('http://localhost:8081/api/providers').flush([]);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('No providers found');
  });

  it('shows an API error and offers a retry', () => {
    httpTestingController.expectOne('http://localhost:8081/api/providers')
      .flush({ message: 'Provider service unavailable' }, {
        status: 503,
        statusText: 'Service Unavailable'
      });
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent)
      .toContain('Provider service unavailable');
    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.retry-button')?.click();
    fixture.detectChanges();

    httpTestingController.expectOne('http://localhost:8081/api/providers').flush([]);
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('No providers found');
  });
});
