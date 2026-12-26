import { Component, input, output, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatRadioModule } from '@angular/material/radio';
import { money } from '../core/words';

/** Chooses a test card. No card number is ever typed or stored. */
@Component({
  selector: 'app-pay',
  imports: [MatButton, MatRadioModule],
  template: `
    <fieldset>
      <legend>Test card</legend>
      <mat-radio-group [value]="card()" (change)="card.set($event.value)">
        <mat-radio-button value="pm_card_visa">Visa that works</mat-radio-button>
        <mat-radio-button value="pm_card_chargeDeclined">Card that is declined</mat-radio-button>
      </mat-radio-group>
    </fieldset>
    <button matButton="filled" type="button" [disabled]="busy()" (click)="pay.emit(card())">
      {{ busy() ? 'Paying…' : 'Pay ' + money(amount()) }}
    </button>
    <p class="muted">Demo payments only. No money moves.</p>
  `,
  styles: `
    fieldset {
      border: 0;
      padding: 0;
      margin: 0 0 8px;
    }
    legend {
      font: var(--mat-sys-title-small);
    }
    mat-radio-group {
      display: grid;
    }
  `,
})
export class Pay {
  readonly amount = input.required<number>();
  readonly busy = input(false);
  readonly pay = output<string>();
  protected readonly card = signal('pm_card_visa');
  protected readonly money = money;
}
