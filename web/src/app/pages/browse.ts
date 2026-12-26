import { httpResource } from '@angular/common/http';
import { Component, computed, inject, input, numberAttribute } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { MatPaginator, PageEvent } from '@angular/material/paginator';
import { MatProgressBar } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { Router, RouterLink } from '@angular/router';
import { debounceTime, distinctUntilChanged, map } from 'rxjs';
import { Auth } from '../core/auth';
import { lastValue } from '../core/last-value';
import { Category, Rating as Score, Results } from '../core/models';
import { money } from '../core/words';
import { LoadError } from '../ui/load-error';
import { Rating } from '../ui/rating';

const SIZE = 12;

/** The shop window. The search lives in the address, so a result can be shared or gone back to. */
@Component({
  selector: 'app-browse',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatButton,
    MatFormFieldModule,
    MatInput,
    MatPaginator,
    MatProgressBar,
    MatSelectModule,
    LoadError,
    Rating,
  ],
  templateUrl: './browse.html',
  styleUrl: './browse.scss',
})
export class Browse {
  protected readonly auth = inject(Auth);
  private readonly router = inject(Router);
  protected readonly money = money;

  readonly q = input('');
  readonly category = input<number, unknown>(0, { transform: (value) => Number(value ?? 0) });
  readonly sort = input('newest');
  readonly page = input(0, { transform: (value: unknown) => numberAttribute(value, 0) });

  protected readonly text = new FormControl('', { nonNullable: true });
  protected readonly categories = httpResource<Category[]>(() => '/api/categories');
  private readonly results = httpResource<Results>(() => ({
    url: '/api/listings',
    params: {
      ...(this.q() ? { q: this.q() } : {}),
      ...(this.category() ? { categoryId: this.category() } : {}),
      sort: this.sort() || 'newest',
      page: this.page(),
      size: SIZE,
    },
  }));
  protected readonly shown = lastValue<Results>(this.results, () => 'listings');
  protected readonly loading = this.results.isLoading;
  protected readonly error = this.results.error;

  private readonly ratings = httpResource<Score[]>(() => {
    const ids = this.shown()?.items.map((item) => item.id) ?? [];
    return ids.length
      ? { url: '/api/reviews/summary', params: { listingIds: ids.join(',') } }
      : undefined;
  });
  protected readonly ratingOf = computed(() => {
    const list = this.ratings.hasValue() ? this.ratings.value() : [];
    return new Map(list.map((rating) => [rating.listingId, rating]));
  });
  protected readonly categoryName = computed(() => {
    const list = this.categories.hasValue() ? this.categories.value() : [];
    return new Map(list.map((category) => [category.id, category.name]));
  });

  protected readonly demo = [
    { user: 'sami', role: 'Buyer', does: 'Order a service, pay, review the work.' },
    { user: 'nadia', role: 'Seller', does: 'Accept orders, deliver, manage listings.' },
    { user: 'admin', role: 'Admin', does: 'Handle complaints and categories.' },
  ];

  constructor() {
    this.text.valueChanges
      .pipe(
        debounceTime(300),
        map((value) => value.trim()),
        distinctUntilChanged(),
        takeUntilDestroyed(),
      )
      .subscribe((q) => this.go({ q: q || null }));
  }

  ngOnInit(): void {
    this.text.setValue(this.q() ?? '', { emitEvent: false });
  }

  protected go(change: Record<string, string | number | null>): void {
    void this.router.navigate([], {
      queryParams: { page: null, ...change },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }

  protected turn(event: PageEvent): void {
    this.go({ page: event.pageIndex || null });
  }

  protected reload(): void {
    this.results.reload();
  }

  protected retrySearch(): void {
    this.results.reload();
    this.categories.reload();
  }
}
