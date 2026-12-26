import { Component, computed, input } from '@angular/core';

/** Five stars with the number beside them, so the score never depends on the shapes alone. */
@Component({
  selector: 'app-rating',
  template: `
    <span class="stars" aria-hidden="true">{{ stars() }}</span>
    <span>{{ score() }}</span>
    <span class="visually-hidden">out of 5</span>
    @if (count() !== undefined) {
      <span class="muted">({{ count() }})</span>
    }
  `,
  styles: `
    .stars {
      color: light-dark(#a14a12, #ffb68c);
      letter-spacing: 1px;
      margin-right: 6px;
    }
    .muted {
      margin-left: 4px;
    }
  `,
})
export class Rating {
  readonly value = input.required<number>();
  readonly count = input<number>();
  protected readonly stars = computed(() => {
    const full = Math.round(this.value());
    return '★'.repeat(full) + '☆'.repeat(5 - full);
  });
  protected readonly score = computed(() => Math.round(this.value() * 10) / 10);
}
