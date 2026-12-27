import { HttpClient, httpResource } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, computed, DestroyRef, inject, input, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { MatProgressBar } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { RouterLink } from '@angular/router';
import { Auth } from '../core/auth';
import { lastValue } from '../core/last-value';
import { Message, Order, OrderAction, Review } from '../core/models';
import { submitter } from '../core/submit';
import { money, nextStep, ORDER_STATUS } from '../core/words';
import { LoadError } from '../ui/load-error';
import { Pay } from '../ui/pay';
import { Rating } from '../ui/rating';

interface Move {
  label: string;
  /** Set when the other person needs to be told something. */
  note?: string;
  /** Set when the move cannot be undone and is asked for twice. */
  confirm?: string;
  quiet?: boolean;
}

const MOVES: Record<Exclude<OrderAction, 'PAY'>, Move> = {
  ACCEPT: { label: 'Accept order' },
  DECLINE: { label: 'Decline order', confirm: 'Decline and refund', quiet: true },
  CANCEL: { label: 'Cancel order', confirm: 'Yes, cancel it', quiet: true },
  DELIVER: { label: 'Deliver work', note: 'What you are delivering, with any links' },
  REVISE: { label: 'Ask for changes', note: 'What should change', quiet: true },
  COMPLETE: { label: 'Accept delivery', confirm: 'Yes, it is done' },
};

@Component({
  selector: 'app-order',
  imports: [
    DatePipe,
    ReactiveFormsModule,
    RouterLink,
    MatButton,
    MatFormFieldModule,
    MatInput,
    MatProgressBar,
    MatSelectModule,
    LoadError,
    Pay,
    Rating,
  ],
  templateUrl: './order.html',
  styleUrl: './order.scss',
})
export class OrderPage {
  private readonly http = inject(HttpClient);
  protected readonly auth = inject(Auth);
  protected readonly money = money;
  protected readonly status = ORDER_STATUS;
  protected readonly moves = MOVES;

  readonly id = input.required<string>();

  protected readonly resource = httpResource<Order>(() => `/api/orders/${this.id()}`);
  protected readonly order = lastValue<Order>(this.resource, () => this.id());
  protected readonly next = computed(() => {
    const order = this.order();
    return order ? nextStep(order, this.auth.id) : '';
  });
  private readonly reviews = httpResource<Review[]>(() => {
    const order = this.order();
    return order?.status === 'COMPLETED' ? `/api/reviews?listingId=${order.listingId}` : undefined;
  });
  protected readonly review = computed(() =>
    this.reviews.hasValue()
      ? (this.reviews.value().find((review) => review.orderId === this.order()?.id) ?? null)
      : undefined,
  );

  protected readonly thread = httpResource<Message[]>(() => `/api/orders/${this.id()}/messages`);
  protected readonly draft = new FormControl('', { nonNullable: true });
  protected readonly say = submitter();

  protected readonly act = submitter();
  protected readonly pay = submitter();
  protected readonly rate = submitter();
  protected readonly complain = submitter();

  /** The move waiting for a note or a second click. */
  protected readonly asking = signal<Exclude<OrderAction, 'PAY'> | null>(null);
  protected readonly note = new FormControl('', { nonNullable: true });
  protected readonly reviewForm = new FormGroup({
    rating: new FormControl(5, { nonNullable: true }),
    comment: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(/\S/)],
    }),
  });
  protected readonly complaintOpen = signal(false);
  protected readonly complaintSent = signal(false);
  protected readonly complaintForm = new FormGroup({
    subject: new FormControl('', { nonNullable: true, validators: Validators.required }),
    description: new FormControl('', { nonNullable: true, validators: Validators.required }),
  });

  constructor() {
    // The other side may be writing, so look again while the tab is on screen.
    const timer = setInterval(() => {
      if (!document.hidden) {
        this.thread.reload();
      }
    }, 10_000);
    inject(DestroyRef).onDestroy(() => clearInterval(timer));
  }

  protected async sendMessage(): Promise<void> {
    if (!this.draft.value.trim()) {
      this.draft.setErrors({ required: true });
      this.draft.markAsTouched();
      return;
    }
    const url = `/api/orders/${this.id()}/messages`;
    if (await this.say.run(this.http.post(url, { body: this.draft.value }))) {
      this.draft.reset();
      this.thread.reload();
    }
  }

  protected choose(action: Exclude<OrderAction, 'PAY'>): void {
    const move = MOVES[action];
    this.note.reset();
    if (move.note || move.confirm) {
      this.asking.set(action);
    } else {
      void this.perform(action);
    }
  }

  protected async perform(action: Exclude<OrderAction, 'PAY'>): Promise<void> {
    if (MOVES[action].note && !this.note.value.trim()) {
      this.note.setErrors({ required: true });
      this.note.markAsTouched();
      return;
    }
    const url = `/api/orders/${this.id()}/${action.toLowerCase()}`;
    const done = await this.act.run(this.http.post(url, { note: this.note.value }));
    if (done !== undefined) {
      this.asking.set(null);
    }
    this.resource.reload();
  }

  protected async payNow(paymentMethod: string): Promise<void> {
    await this.pay.run(
      this.http.post('/api/payments/checkout', { orderId: Number(this.id()), paymentMethod }),
    );
    this.resource.reload();
  }

  protected async sendReview(event: Event): Promise<void> {
    event.preventDefault();
    if (this.reviewForm.invalid) {
      this.reviewForm.markAllAsTouched();
      return;
    }
    const body = { orderId: Number(this.id()), ...this.reviewForm.getRawValue() };
    if (await this.rate.run(this.http.post('/api/reviews', body))) {
      this.reviews.reload();
    }
  }

  protected async sendComplaint(event: Event): Promise<void> {
    event.preventDefault();
    if (this.complaintForm.invalid) {
      this.complaintForm.markAllAsTouched();
      return;
    }
    const body = { orderId: Number(this.id()), ...this.complaintForm.getRawValue() };
    if (await this.complain.run(this.http.post('/api/complaints', body))) {
      this.complaintOpen.set(false);
      this.complaintSent.set(true);
    }
  }
}
