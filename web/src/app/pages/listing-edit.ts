import { HttpClient, httpResource } from '@angular/common/http';
import { Component, effect, inject, input } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Router, RouterLink } from '@angular/router';
import { Category, Listing } from '../core/models';
import { submitter } from '../core/submit';
import { LoadError } from '../ui/load-error';

const text = (max: number) =>
  new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.pattern(/[\s\S]*\S[\s\S]*/), Validators.maxLength(max)],
  });

@Component({
  selector: 'app-listing-edit',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatButton,
    MatFormFieldModule,
    MatInput,
    MatSelectModule,
    LoadError,
  ],
  template: `
    <p><a routerLink="/sell">← Selling</a></p>
    <h1 tabindex="-1">{{ id() ? 'Edit listing' : 'New listing' }}</h1>
    @if (existing.error(); as error) {
      <app-load-error title="Could not load this listing" [error]="error" (retry)="existing.reload()" />
    }
    <form class="card" [formGroup]="form" (submit)="save($event)">
      <mat-form-field class="field-full">
        <mat-label>Title</mat-label>
        <input matInput maxlength="100" formControlName="title" />
        <mat-hint>Say what the buyer gets, for example “A landing page in two days”.</mat-hint>
        <mat-error>Add a title.</mat-error>
      </mat-form-field>
      <mat-form-field class="field-full">
        <mat-label>Category</mat-label>
        <mat-select formControlName="categoryId">
          @for (category of categories.hasValue() ? categories.value() : []; track category.id) {
            <mat-option [value]="category.id">{{ category.name }}</mat-option>
          }
        </mat-select>
        <mat-error>Choose a category.</mat-error>
      </mat-form-field>
      <mat-form-field class="field-full">
        <mat-label>Description</mat-label>
        <textarea matInput rows="6" maxlength="2000" formControlName="description"></textarea>
        <mat-error>Describe the service.</mat-error>
      </mat-form-field>
      <div class="bar">
        <mat-form-field>
          <mat-label>Price in US dollars</mat-label>
          <input matInput type="number" min="5" max="10000" step="0.01" formControlName="price" />
          <mat-error>From 5 to 10,000.</mat-error>
        </mat-form-field>
        <mat-form-field>
          <mat-label>Delivery in days</mat-label>
          <input matInput type="number" min="1" max="90" formControlName="deliveryDays" />
          <mat-error>From 1 to 90.</mat-error>
        </mat-form-field>
      </div>
      @if (send.problem()) {
        <p class="problem-text" role="alert">{{ send.problem() }}</p>
      }
      <button matButton="filled" type="submit" [disabled]="send.busy()">
        {{ id() ? 'Save changes' : 'Publish listing' }}
      </button>
    </form>
  `,
  styles: `
    form {
      max-width: 640px;
    }
    mat-form-field {
      margin-bottom: 8px;
    }
  `,
})
export class ListingEdit {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  /** Missing when a new listing is being written. */
  readonly id = input<string>();

  protected readonly categories = httpResource<Category[]>(() => '/api/categories');
  protected readonly existing = httpResource<Listing>(() =>
    this.id() ? `/api/listings/${this.id()}` : undefined,
  );
  protected readonly form = new FormGroup({
    title: text(100),
    categoryId: new FormControl<number | null>(null, Validators.required),
    description: text(2000),
    price: new FormControl<number | null>(null, [
      Validators.required,
      Validators.min(5),
      Validators.max(10_000),
    ]),
    deliveryDays: new FormControl<number | null>(3, [
      Validators.required,
      Validators.min(1),
      Validators.max(90),
    ]),
  });
  protected readonly send = submitter();

  constructor() {
    effect(() => {
      if (this.existing.hasValue()) {
        const listing = this.existing.value();
        this.form.patchValue({ ...listing, price: listing.priceCents / 100 });
      }
    });
  }

  protected async save(event: Event): Promise<void> {
    event.preventDefault();
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { price, ...rest } = this.form.getRawValue();
    const body = { ...rest, priceCents: Math.round(price! * 100) };
    const saved = await this.send.run(
      this.id()
        ? this.http.put<Listing>(`/api/listings/${this.id()}`, body)
        : this.http.post<Listing>('/api/listings', body),
    );
    if (saved) {
      await this.router.navigate(['/listings', saved.id]);
    }
  }
}
