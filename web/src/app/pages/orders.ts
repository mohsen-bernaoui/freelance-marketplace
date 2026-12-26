import { httpResource } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatProgressBar } from '@angular/material/progress-bar';
import { Router, RouterLink } from '@angular/router';
import { Auth } from '../core/auth';
import { Order } from '../core/models';
import { money, nextStep, ORDER_STATUS } from '../core/words';
import { LoadError } from '../ui/load-error';

@Component({
  selector: 'app-orders',
  imports: [DatePipe, RouterLink, MatButtonToggleModule, MatProgressBar, LoadError],
  template: `
    <h1 tabindex="-1">Orders</h1>
    <div class="bar">
      <mat-button-toggle-group
        aria-label="Which orders"
        [value]="side()"
        (change)="show($event.value)"
      >
        <mat-button-toggle value="buying">I bought</mat-button-toggle>
        <mat-button-toggle value="selling">I sold</mat-button-toggle>
      </mat-button-toggle-group>
    </div>
    @if (orders.isLoading()) {
      <mat-progress-bar mode="indeterminate" aria-label="Loading orders" />
    }
    @if (orders.error(); as error) {
      <app-load-error title="Could not load orders" [error]="error" (retry)="orders.reload()" />
    }
    @if (orders.hasValue()) {
      <ul class="stack rows">
        @for (order of orders.value(); track order.id) {
          <li class="card row">
            <div>
              <h2>
                <a [routerLink]="['/orders', order.id]">{{ order.listingTitle }}</a>
              </h2>
              <p class="muted">
                {{ side() === 'selling' ? order.buyerName : order.sellerName }} ·
                {{ order.createdAt | date: 'mediumDate' }}
              </p>
              <p>{{ nextStep(order, auth.id) }}</p>
            </div>
            <div class="facts">
              <span class="tag">{{ status[order.status] }}</span>
              <span class="price">{{ money(order.priceCents) }}</span>
              @if (order.dueAt && order.status === 'IN_PROGRESS') {
                <span class="muted">Due {{ order.dueAt | date: 'MMM d' }}</span>
              }
            </div>
          </li>
        } @empty {
          <li class="card">
            @if (side() === 'selling') {
              <h2>No sales yet</h2>
              <p><a routerLink="/sell/new">Publish a listing</a> so buyers can find you.</p>
            } @else {
              <h2>No orders yet</h2>
              <p><a routerLink="/">Browse services</a> to place your first one.</p>
            }
          </li>
        }
      </ul>
    }
  `,
  styles: `
    .rows {
      list-style: none;
      padding: 0;
    }
    .row {
      display: flex;
      flex-wrap: wrap;
      justify-content: space-between;
      gap: 12px;
    }
    .facts {
      display: grid;
      justify-items: end;
      align-content: start;
      gap: 4px;
      margin-left: auto;
    }
  `,
})
export class Orders {
  private readonly router = inject(Router);
  protected readonly auth = inject(Auth);
  protected readonly money = money;
  protected readonly nextStep = nextStep;
  protected readonly status = ORDER_STATUS;

  readonly role = input<string>();
  protected readonly side = computed(() => (this.role() === 'selling' ? 'selling' : 'buying'));
  protected readonly orders = httpResource<Order[]>(() => `/api/orders?role=${this.side()}`);

  protected show(role: string): void {
    void this.router.navigate([], { queryParams: { role } });
  }
}
