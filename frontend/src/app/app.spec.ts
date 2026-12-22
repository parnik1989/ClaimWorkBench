import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { App } from './app';

it('shows health, including DOWN on 503 and an unavailable proxy on retry', () => {
  TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
  const fixture = TestBed.createComponent(App);
  const http = TestBed.inject(HttpTestingController);
  const status = () => {
    fixture.detectChanges();
    return fixture.nativeElement.querySelector('[role=status]').textContent;
  };
  expect(status()).toBe('Checking…');
  http.expectOne('/actuator/health').flush({ status: 'UP' });
  expect(status()).toBe('UP');
  fixture.nativeElement.querySelector('button').click();
  http.expectOne('/actuator/health').flush({ status: 'DOWN' }, { status: 503, statusText: 'Down' });
  expect(status()).toBe('DOWN');
  fixture.nativeElement.querySelector('button').click();
  http.expectOne('/actuator/health').error(new ProgressEvent('error'));
  expect(status()).toBe('Unavailable');
  http.verify();
});
