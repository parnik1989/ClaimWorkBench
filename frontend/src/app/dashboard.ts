import { Component, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe, registerLocaleData } from '@angular/common';
import enIN from '@angular/common/locales/en-IN';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { catchError, debounceTime, EMPTY, startWith, Subject, switchMap, tap } from 'rxjs';
import { ClaimPage, ClaimsService, ClaimStatus, ClaimType, Priority } from './generated';

registerLocaleData(enIN);

@Component({
  selector: 'app-dashboard',
  imports: [CurrencyPipe, DatePipe, RouterLink, MatButtonModule],
  templateUrl: './dashboard.html'
})
export class Dashboard {
  private api = inject(ClaimsService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);
  readonly reload = new Subject<void>();
  readonly searches = new Subject<string>();
  readonly data = signal<ClaimPage | null>(null);
  readonly loading = signal(false);
  readonly failed = signal(false);
  readonly types = Object.values(ClaimType);
  readonly statuses = Object.values(ClaimStatus);
  readonly priorities = Object.values(Priority);
  readonly columns = [
    ['claimNumber','Claim'], ['claimantName','Claimant'], ['claimType','Type'],
    ['status','Status'], ['priority','Priority'], ['outstandingLiability','Outstanding'],
    ['updatedAt','Updated']
  ];
  get filters() { return this.route.snapshot.queryParams; }

  constructor() {
    this.searches.pipe(debounceTime(300), takeUntilDestroyed()).subscribe(search => this.change({search}));
    this.route.queryParams.pipe(
      switchMap(q => this.reload.pipe(startWith(undefined), switchMap(() => {
        this.loading.set(true);
        this.failed.set(false);
        return this.api.listClaims(q['search'], q['status'], q['priority'], q['claimType'],
          q['sort'] || 'updatedAt,desc', Number(q['page'] || 0), 10).pipe(
            tap(page => { this.data.set(page); this.loading.set(false); }),
            catchError(() => { this.failed.set(true); this.loading.set(false); return EMPTY; })
          );
      }))),
      takeUntilDestroyed()
    ).subscribe();
  }

  change(values: Record<string,string | number>) {
    const queryParams: Record<string,string | number> = { ...this.filters, page: 0, ...values };
    this.router.navigate([], {queryParams: Object.fromEntries(
      Object.entries(queryParams).filter(([,v]) => v !== '' && v !== 0)), replaceUrl: true});
  }

  filterBy(key: string, value: string) { this.change({[key]:value}); }
  sort(column: string) {
    this.change({sort: column + (this.direction(column) === '↑' ? ',desc' : ',asc')});
  }

  direction(column: string) {
    const [field, dir] = (this.filters['sort'] || 'updatedAt,desc').split(',');
    return field === column ? (dir === 'asc' ? '↑' : '↓') : '';
  }
}
