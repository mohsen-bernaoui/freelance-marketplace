import { HttpClient, httpResource } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { Category } from '../core/models';
import { submitter } from '../core/submit';
import { LoadError } from '../ui/load-error';

@Component({
  selector: 'app-categories',
  imports: [ReactiveFormsModule, MatButton, MatFormFieldModule, MatInput, LoadError],
  template: `
    <h1 tabindex="-1">Categories</h1>
    @if (categories.error(); as error) {
      <app-load-error title="Could not load categories" [error]="error" (retry)="categories.reload()" />
    }
    <div class="split">
      <ul class="stack rows">
        @for (item of categories.hasValue() ? categories.value() : []; track item.id) {
          <li class="card">
            <h2>{{ item.name }}</h2>
            <p>{{ item.description }}</p>
            <div class="bar">
              <button matButton="outlined" type="button" (click)="edit(item)">
                Edit <span class="visually-hidden">{{ item.name }}</span>
              </button>
              <button matButton type="button" [disabled]="send.busy()" (click)="remove(item)">
                Delete <span class="visually-hidden">{{ item.name }}</span>
              </button>
            </div>
          </li>
        }
      </ul>
      <form class="card" [formGroup]="form" (submit)="save($event)">
        <h2>{{ editing() ? 'Edit category' : 'Add a category' }}</h2>
        <mat-form-field class="field-full">
          <mat-label>Name</mat-label>
          <input matInput maxlength="60" formControlName="name" />
          <mat-error>Add a name.</mat-error>
        </mat-form-field>
        <mat-form-field class="field-full">
          <mat-label>Description</mat-label>
          <input matInput maxlength="200" formControlName="description" />
          <mat-error>Add a description.</mat-error>
        </mat-form-field>
        @if (send.problem()) {
          <p class="problem-text" role="alert">{{ send.problem() }}</p>
        }
        <button matButton="filled" type="submit" [disabled]="send.busy()">
          {{ editing() ? 'Save' : 'Add' }}
        </button>
        @if (editing()) {
          <button matButton type="button" (click)="clear()">Go back</button>
        }
      </form>
    </div>
  `,
  styles: `
    .rows {
      list-style: none;
      padding: 0;
      margin: 0;
    }
    .bar {
      margin: 0;
    }
  `,
})
export class Categories {
  private readonly http = inject(HttpClient);

  protected readonly categories = httpResource<Category[]>(() => '/api/categories');
  protected readonly editing = signal(0);
  protected readonly form = new FormGroup({
    name: new FormControl('', { nonNullable: true, validators: Validators.required }),
    description: new FormControl('', { nonNullable: true, validators: Validators.required }),
  });
  protected readonly send = submitter();

  protected edit(item: Category): void {
    this.editing.set(item.id);
    this.form.patchValue(item);
  }

  protected clear(): void {
    this.editing.set(0);
    this.form.reset();
    this.send.problem.set('');
  }

  protected async save(event: Event): Promise<void> {
    event.preventDefault();
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const body = this.form.getRawValue();
    const request = this.editing()
      ? this.http.put(`/api/categories/${this.editing()}`, body)
      : this.http.post('/api/categories', body);
    if (await this.send.run(request)) {
      this.clear();
      this.categories.reload();
    }
  }

  protected async remove(item: Category): Promise<void> {
    await this.send.run(this.http.delete(`/api/categories/${item.id}`));
    this.categories.reload();
  }
}
