import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { catchError, forkJoin, Observable, of } from 'rxjs';
import { AttachmentMetadata, Claim, ClaimActivity, ClaimNote, ClaimsService, ClaimStatus, Payment } from './generated';

@Component({
  selector: 'app-details',
  imports: [RouterLink, CurrencyPipe, DatePipe, ReactiveFormsModule, MatButtonModule],
  templateUrl: './details.html'
})
export class Details {
  private api = inject(ClaimsService);
  private id = Number(inject(ActivatedRoute).snapshot.paramMap.get('id'));
  private paymentKey = crypto.randomUUID();
  readonly claim = signal<Claim | null>(null);
  readonly history = signal<{payments: Payment[] | null; notes: ClaimNote[] | null; activities: ClaimActivity[] | null} | null>(null);
  readonly error = signal('');
  readonly busy = signal(false);
  readonly amount = new FormControl('', {nonNullable:true});
  readonly text = new FormControl('', {nonNullable:true});
  readonly repairer = new FormControl('', {nonNullable:true});
  attachment?: AttachmentMetadata;
  readonly date = new FormControl('', {nonNullable:true});
  readonly labels: Record<string,string> = {
    UNDER_REVIEW:'Start review', APPROVED:'Approve', REJECTED:'Reject', CLOSED:'Close claim',
    SETTLED:'Settle', ADD_NOTE:'Add note', REVISE_ESTIMATE:'Revise estimate', RECORD_PAYMENT:'Record payment'
  };
  action = '';

  constructor() { this.refresh(); }

  refresh() {
    this.busy.set(true);
    this.error.set('');
    this.api.getClaim(this.id).subscribe({
      next: c => this.show(c),
      error: () => { this.error.set('Cannot load this claim. Refresh to retry.'); this.busy.set(false); }
    });
  }

  private show(c: Claim) {
    this.claim.set(c);
    if (!c.allowedActions.includes(this.action)) this.action = '';
    this.history.set(null);
    forkJoin({
      payments: this.api.listPayments(c.id).pipe(catchError(() => of(null))),
      notes: this.api.listNotes(c.id).pipe(catchError(() => of(null))),
      activities: this.api.listActivities(c.id).pipe(catchError(() => of(null)))
    }).subscribe(h => { this.history.set(h); this.busy.set(false); });
  }

  select(action: string) {
    this.action = action;
    this.error.set('');
    this.amount.reset();
    this.text.reset();
    this.date.reset();
    this.repairer.reset();
    this.attachment = undefined;
    this.paymentKey = crypto.randomUUID();
  }

  recordMetadata(file?: File) {
    this.attachment = file ? {
      fileName: file.name, sizeBytes: file.size, mediaType: file.type || undefined
    } : undefined;
  }

  submit(c: Claim) {
    if (this.busy() || !this.action) return;
    const version = c.version;
    const reason = this.text.value.trim();
    const [whole, fraction = ''] = this.amount.value.split('.');
    const amount = whole + '.' + fraction.padEnd(2,'0');
    let request: Observable<Claim>;
    switch (this.action) {
      case 'REVISE_ESTIMATE':
        request = this.api.reviseEstimate(c.id, {version, estimatedTotalCost:amount, reason});
        break;
      case 'RECORD_PAYMENT':
        request = this.api.recordPayment(c.id, this.paymentKey, {
          version, amount, paymentDate:this.date.value, reference:reason
        });
        break;
      case 'ADD_NOTE':
        request = this.api.addNote(c.id, {
          version, content:reason, repairerName:this.repairer.value.trim() || undefined,
          attachment:this.attachment
        });
        break;
      default:
        request = this.api.transition(c.id, {version, targetStatus:this.action as ClaimStatus, reason});
    }
    this.busy.set(true);
    this.error.set('');
    request.subscribe({
      next: updated => { this.select(''); this.show(updated); },
      error: err => {
        this.busy.set(false);
        this.error.set(err.error?.detail || 'Update not confirmed. Refresh and check history before retrying.');
      }
    });
  }
}
