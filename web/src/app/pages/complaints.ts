import { HttpClient, httpResource } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { MatProgressBar } from '@angular/material/progress-bar';
import { RouterLink } from '@angular/router';
import { Auth } from '../core/auth';
import { Complaint, ComplaintStatus } from '../core/models';
import { submitter } from '../core/submit';
import { COMPLAINT_STATUS } from '../core/words';
import { LoadError } from '../ui/load-error';

/** Members see their own complaints. Admins see the queue and answer it. */
@Component({
  selector: 'app-complaints',
  imports: [
    DatePipe,
    ReactiveFormsModule,
    RouterLink,
    MatButton,
    MatFormFieldModule,
    MatInput,
    MatProgressBar,
    LoadError,
  ],
  template: `
    <h1 tabindex="-1">{{ auth.isAdmin ? 'Complaint queue' : 'Your complaints' }}</h1>
    @if (complaints.isLoading()) {
      <mat-progress-bar mode="indeterminate" aria-label="Loading complaints" />
    }
    @if (complaints.error(); as error) {
      <app-load-error title="Could not load complaints" [error]="error" (retry)="complaints.reload()" />
    }
    <ul class="stack rows">
      @for (item of complaints.hasValue() ? complaints.value() : []; track item.id) {
        <li class="card">
          <h2>{{ item.subject }}</h2>
          <p class="muted">
            <span class="tag">{{ status[item.status] }}</span>
            {{ item.authorName }} · {{ item.createdAt | date: 'mediumDate' }} ·
            <a [routerLink]="['/orders', item.orderId]">Order {{ item.orderId }}</a>
          </p>
          <p class="prose">{{ item.description }}</p>
          @if (item.response) {
            <p class="prose answer"><strong>Answer:</strong> {{ item.response }}</p>
          }
          @if (auth.isAdmin && (item.status === 'OPEN' || item.status === 'IN_REVIEW')) {
            @if (answering() === item.id) {
              <mat-form-field class="field-full">
                <mat-label>Answer</mat-label>
                <textarea matInput rows="3" maxlength="2000" [formControl]="answer"></textarea>
              </mat-form-field>
              <div class="bar">
                <button matButton="filled" type="button" (click)="handle(item, 'RESOLVED')">
                  Resolve
                </button>
                <button matButton="outlined" type="button" (click)="handle(item, 'REJECTED')">
                  Reject
                </button>
                <button matButton type="button" (click)="answering.set(0)">Go back</button>
              </div>
              @if (send.problem()) {
                <p class="problem-text" role="alert">{{ send.problem() }}</p>
              }
            } @else {
              <div class="bar">
                <button matButton="filled" type="button" (click)="open(item)">Answer</button>
                @if (item.status === 'OPEN') {
                  <button matButton="outlined" type="button" (click)="handle(item, 'IN_REVIEW')">
                    Mark as in review
                  </button>
                }
              </div>
            }
          }
        </li>
      } @empty {
        @if (complaints.hasValue()) {
          <li class="card">
            <p>
              {{
                auth.isAdmin
                  ? 'Nothing waiting.'
                  : 'No complaints. You can file one from an order if something goes wrong.'
              }}
            </p>
          </li>
        }
      }
    </ul>
  `,
  styles: `
    .rows {
      list-style: none;
      padding: 0;
    }
    .bar {
      margin: 0;
    }
    .answer {
      border-left: 3px solid var(--mat-sys-primary);
      padding-left: 12px;
    }
  `,
})
export class Complaints {
  private readonly http = inject(HttpClient);
  protected readonly auth = inject(Auth);
  protected readonly status = COMPLAINT_STATUS;

  protected readonly complaints = httpResource<Complaint[]>(() =>
    this.auth.isAdmin ? '/api/complaints' : '/api/complaints/mine',
  );
  protected readonly answering = signal(0);
  protected readonly answer = new FormControl('', { nonNullable: true });
  protected readonly send = submitter();

  protected open(item: Complaint): void {
    this.answer.reset();
    this.send.problem.set('');
    this.answering.set(item.id);
  }

  protected async handle(item: Complaint, status: ComplaintStatus): Promise<void> {
    const response = this.answering() === item.id ? this.answer.value : null;
    const done = await this.send.run(
      this.http.put(`/api/complaints/${item.id}`, { status, response }),
    );
    if (done !== undefined) {
      this.answering.set(0);
      this.complaints.reload();
    }
  }
}
