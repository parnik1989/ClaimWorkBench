import { RouterOutlet } from '@angular/router';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, MatButtonModule],
  templateUrl: './app.html',
})
export class App {
  private readonly http = inject(HttpClient);
  readonly status = signal('Checking…');

  constructor() {
    this.refresh();
  }

  refresh() {
    this.status.set('Checking…');
    this.http.get<{ status: string }>('/actuator/health').subscribe({
      next: (health) => this.status.set(health?.status || 'Unknown'),
      error: (response: HttpErrorResponse) =>
        this.status.set(response.error?.status || 'Unavailable'),
    });
  }
}
