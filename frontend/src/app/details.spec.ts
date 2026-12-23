import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute } from '@angular/router';
import { BASE_PATH } from './generated';
import { Details } from './details';

it('keeps the payment key on retry and preserves input after a conflict', () => {
  TestBed.configureTestingModule({providers: [
    provideHttpClient(), provideHttpClientTesting(),
    {provide: BASE_PATH, useValue: ''},
    {provide: ActivatedRoute, useValue: {snapshot:{paramMap:{get: () => '3'}}}}
  ]});
  const http = TestBed.inject(HttpTestingController);
  const details = TestBed.createComponent(Details).componentInstance;
  const path = '/api/v1/claims/3';
  http.expectOne(path).flush({id:3, version:4, allowedActions:['RECORD_PAYMENT']});
  for (const tab of ['payments','notes','activities']) http.expectOne(path+'/'+tab).flush([]);
  details.select('RECORD_PAYMENT');
  details.text.setValue('Test payment');
  details.date.setValue('2026-12-22');
  details.amount.setValue('123.4');
  details.submit(details.claim()!);
  details.submit(details.claim()!);
  const first = http.expectOne(path+'/payments');
  expect(first.request.body).toEqual({
    version:4, amount:'123.40', paymentDate:'2026-12-22', reference:'Test payment'
  });
  const key = first.request.headers.get('Idempotency-Key');
  expect(key).toBeTruthy();
  first.error(new ProgressEvent('error'));
  details.submit(details.claim()!);
  const retry = http.expectOne(path+'/payments');
  expect(retry.request.headers.get('Idempotency-Key')).toBe(key);
  retry.flush({detail:'Refresh claim'}, {status:409, statusText:'Conflict'});
  expect(details.error()).toBe('Refresh claim');
  expect(details.amount.value).toBe('123.4');
  http.verify();
});
