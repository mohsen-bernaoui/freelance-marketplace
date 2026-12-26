import { HttpClient, httpResource } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatProgressBar } from '@angular/material/progress-bar';
import { MatRadioModule } from '@angular/material/radio';
import { RouterLink } from '@angular/router';
import { Listing, MyPlan, Order, Plan } from '../core/models';
import { submitter } from '../core/submit';
import { money } from '../core/words';
import { LoadError } from '../ui/load-error';
import { Pay } from '../ui/pay';

const FREE_LIMIT = 3;

/** The seller's desk: what has been earned, what is waiting, what is on sale. */
@Component({
  selector: 'app-sell',
  imports: [
    DatePipe,
    RouterLink,
    MatButton,
    MatProgressBar,
    MatRadioModule,
    LoadError,
    Pay,
  ],
  templateUrl: './sell.html',
  styleUrl: './sell.scss',
})
export class Sell {
  private readonly http = inject(HttpClient);
  protected readonly money = money;
  protected readonly limit = FREE_LIMIT;

  protected readonly listings = httpResource<Listing[]>(() => '/api/listings/mine');
  private readonly sales = httpResource<Order[]>(() => '/api/orders?role=selling');
  protected readonly plan = httpResource<MyPlan>(() => '/api/subscriptions/me');
  protected readonly plans = httpResource<Plan[]>(() => '/api/subscriptions/plans');

  protected readonly totals = computed(() => {
    const orders = this.sales.hasValue() ? this.sales.value() : [];
    const sum = (list: Order[]) => list.reduce((total, order) => total + order.priceCents, 0);
    return {
      earned: sum(orders.filter((order) => order.status === 'COMPLETED')),
      coming: sum(orders.filter((order) => ['PAID', 'IN_PROGRESS', 'DELIVERED'].includes(order.status))),
      toDo: orders.filter((order) => order.status === 'PAID' || order.status === 'IN_PROGRESS').length,
    };
  });
  protected readonly live = computed(() =>
    this.listings.hasValue() ? this.listings.value().filter((listing) => listing.active).length : 0,
  );
  protected readonly pro = computed(() => this.plan.hasValue() && this.plan.value().active);

  protected readonly change = submitter();
  protected readonly buy = submitter();
  protected readonly chosen = signal('MONTHLY');
  protected readonly upgrading = signal(false);
  /** The same id until the purchase goes through, so a repeated click cannot buy twice. */
  private requestId = crypto.randomUUID();

  protected readonly price = computed(
    () =>
      (this.plans.hasValue() ? this.plans.value() : []).find((plan) => plan.plan === this.chosen())
        ?.priceCents ?? 0,
  );

  protected async setActive(listing: Listing, active: boolean): Promise<void> {
    const request = active
      ? this.http.post(`/api/listings/${listing.id}/restore`, null)
      : this.http.delete(`/api/listings/${listing.id}`);
    await this.change.run(request);
    this.listings.reload();
  }

  protected async upgrade(paymentMethod: string): Promise<void> {
    const body = { plan: this.chosen(), requestId: this.requestId, paymentMethod };
    if (await this.buy.run(this.http.post('/api/payments/checkout', body))) {
      this.requestId = crypto.randomUUID();
      this.upgrading.set(false);
    }
    this.plan.reload();
  }
}
