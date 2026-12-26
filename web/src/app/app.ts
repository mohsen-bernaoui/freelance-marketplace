import { afterNextRender, Component, inject, Injector } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButton } from '@angular/material/button';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter, skip } from 'rxjs';
import { Auth } from './core/auth';
import { Theme } from './core/theme';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, MatButton],
  template: `
    <a class="skip-link" href="#main" (click)="skipToContent($event)">Skip to content</a>
    <header class="top">
      <a class="brand" routerLink="/">
        <img src="favicon.svg" alt="" width="28" height="28" />
        Worklane
      </a>
      <nav aria-label="Main">
        <a
          matButton
          routerLink="/"
          routerLinkActive="current"
          ariaCurrentWhenActive="page"
          [routerLinkActiveOptions]="{ exact: true }"
          >Browse</a
        >
        @if (auth.signedIn) {
          <a matButton routerLink="/orders" routerLinkActive="current" ariaCurrentWhenActive="page"
            >Orders</a
          >
          <a matButton routerLink="/sell" routerLinkActive="current" ariaCurrentWhenActive="page"
            >Selling</a
          >
          <a
            matButton
            routerLink="/complaints"
            routerLinkActive="current"
            ariaCurrentWhenActive="page"
            >Complaints</a
          >
        }
        @if (auth.isAdmin) {
          <a
            matButton
            routerLink="/categories"
            routerLinkActive="current"
            ariaCurrentWhenActive="page"
            >Categories</a
          >
        }
      </nav>
      <div class="who">
        <button matButton type="button" (click)="theme.toggle()">
          {{ theme.dark() ? 'Light theme' : 'Dark theme' }}
        </button>
        @if (auth.signedIn) {
          <span>{{ auth.name }}</span>
          <button matButton="outlined" type="button" (click)="auth.signOut()">Sign out</button>
        } @else if (auth.available()) {
          <button matButton type="button" (click)="auth.register()">Join</button>
          <button matButton="filled" type="button" (click)="auth.signIn()">Sign in</button>
        }
      </div>
    </header>
    <main id="main" class="page" tabindex="-1">
      @if (!auth.available()) {
        <p class="card problem" role="alert">
          Sign-in is not available right now. You can still browse.
        </p>
      }
      <router-outlet />
    </main>
  `,
})
export class App {
  protected readonly auth = inject(Auth);
  protected readonly theme = inject(Theme);

  constructor() {
    const injector = inject(Injector);
    // After moving to another page, put keyboard and screen-reader users at its heading.
    let path = '';
    inject(Router)
      .events.pipe(
        filter((e) => e instanceof NavigationEnd),
        // Typing a search changes only the query, and must not steal focus.
        filter((e) => {
          const next = e.urlAfterRedirects.split('?')[0];
          const moved = next !== path;
          path = next;
          return moved;
        }),
        skip(1),
        takeUntilDestroyed(),
      )
      .subscribe(() =>
        afterNextRender(() => document.querySelector<HTMLElement>('main h1')?.focus(), {
          injector,
        }),
      );
  }

  protected skipToContent(event: Event): void {
    event.preventDefault();
    document.getElementById('main')?.focus();
  }
}
