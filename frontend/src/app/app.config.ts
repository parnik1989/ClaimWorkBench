import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';
import { timeout } from 'rxjs';
import { BASE_PATH } from './generated';
import { routes } from './app.routes';

export const appConfig: ApplicationConfig = {
  providers: [
    provideHttpClient(withInterceptors([(req, next) => next(req).pipe(timeout(10000))])),
    { provide: BASE_PATH, useValue: '' },
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes)
  ]
};
