import { HttpClient, httpResource } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { MatProgressBar } from '@angular/material/progress-bar';
import { Router, RouterLink } from '@angular/router';
import { Auth } from '../core/auth';
import { Listing, Order, Review } from '../core/models';
import { submitter } from '../core/submit';
import { money } from '../core/words';
import { LoadError } from '../ui/load-error';
import { Rating } from '../ui/rating';

@Component({
  selector: 'app-listing',
  imports: [
    DatePipe,
    ReactiveFormsModule,
    RouterLink,
    MatButton,
    MatFormFieldModule,
    MatInput,
    MatProgressBar,
    LoadError,
    Rating,
  ],
  template: `
    <p><a routerLink="/">← All services</a></p>
    @if (listing.isLoading()) {
      <mat-progress-bar mode="indeterminate" aria-label="Loading the service" />
    }
    @if (listing.error(); as error) {
      <app-load-error title="Could not load this service" [error]="error" (retry)="listing.reload()" />
    }
    @if (listing.hasValue()) {
      @let item = listing.value();
      <div class="split">
        <div class="stack">
          <div>
            <h1 tabindex="-1">{{ item.title }}</h1>
            <p>
              {{ item.sellerName }}
              @if (item.sellerPro) {
                <span class="tag pro">Pro</span>
              }
              @if (average(); as score) {
                <app-rating [value]="score" [count]="reviews.value()?.length" />
              }
            </p>
          </div>
          <p class="prose">{{ item.description }}</p>
          <section class="stack" aria-labelledby="reviews">
            <h2 id="reviews">Reviews</h2>
            @for (review of reviews.hasValue() ? reviews.value() : []; track review.id) {
              <article class="card">
                <app-rating [value]="review.rating" />
                <p class="prose">{{ review.comment }}</p>
                <p class="muted">{{ review.authorName }}, {{ review.createdAt | date: 'mediumDate' }}</p>
              </article>
            } @empty {
              <p class="muted">No reviews yet. Buyers can review once an order is completed.</p>
            }
          </section>
        </div>
        <aside class="card stack" aria-label="Order this service">
          <p>
            <span class="price">{{ money(item.priceCents) }}</span>
            <span class="muted">
              · delivered in {{ item.deliveryDays }}
              {{ item.deliveryDays === 1 ? 'day' : 'days' }}</span
            >
          </p>
          @if (!item.active) {
            <p>This service is hidden and cannot be ordered.</p>
          }
          @if (item.sellerId === auth.id) {
            <p>This is your listing.</p>
            <a matButton="outlined" [routerLink]="['/sell', item.id]">Edit listing</a>
          } @else if (!auth.signedIn) {
            <button matButton="filled" type="button" (click)="auth.signIn()">Sign in to order</button>
          } @else if (item.active) {
            <form (submit)="order($event, item.id)">
              <mat-form-field class="field-full">
                <mat-label>What do you need?</mat-label>
                <textarea matInput rows="5" maxlength="2000" [formControl]="brief" required></textarea>
                <mat-hint>The seller reads this first.</mat-hint>
                <mat-error>Describe what you need.</mat-error>
              </mat-form-field>
              @if (send.problem()) {
                <p class="problem-text" role="alert">{{ send.problem() }}</p>
              }
              <button matButton="filled" type="submit" [disabled]="send.busy()">
                Continue to payment
              </button>
            </form>
          }
        </aside>
      </div>
    }
  `,
})
export class ListingPage {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  protected readonly auth = inject(Auth);
  protected readonly money = money;

  readonly id = input.required<string>();

  protected readonly listing = httpResource<Listing>(() => `/api/listings/${this.id()}`);
  protected readonly reviews = httpResource<Review[]>(() => `/api/reviews?listingId=${this.id()}`);
  protected readonly average = computed(() => {
    const list = this.reviews.hasValue() ? this.reviews.value() : [];
    return list.length ? list.reduce((sum, review) => sum + review.rating, 0) / list.length : 0;
  });
  protected readonly brief = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.pattern(/\S/)],
  });
  protected readonly send = submitter();

  protected async order(event: Event, listingId: number): Promise<void> {
    event.preventDefault();
    if (this.brief.invalid) {
      this.brief.markAsTouched();
      return;
    }
    const order = await this.send.run(
      this.http.post<Order>('/api/orders', { listingId, brief: this.brief.value }),
    );
    if (order) {
      await this.router.navigate(['/orders', order.id]);
    }
  }
}
