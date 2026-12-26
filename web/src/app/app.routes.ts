import { Routes } from '@angular/router';
import { adminOnly, signedInOnly } from './core/auth';

export const routes: Routes = [
  {
    path: '',
    title: 'Worklane: hire freelancers at a fixed price',
    loadComponent: () => import('./pages/browse').then((m) => m.Browse),
  },
  {
    path: 'listings/:id',
    title: 'Listing · Worklane',
    loadComponent: () => import('./pages/listing').then((m) => m.ListingPage),
  },
  {
    path: 'orders',
    title: 'Orders · Worklane',
    canActivate: [signedInOnly],
    loadComponent: () => import('./pages/orders').then((m) => m.Orders),
  },
  {
    path: 'orders/:id',
    title: 'Order · Worklane',
    canActivate: [signedInOnly],
    loadComponent: () => import('./pages/order').then((m) => m.OrderPage),
  },
  {
    path: 'sell',
    title: 'Selling · Worklane',
    canActivate: [signedInOnly],
    loadComponent: () => import('./pages/sell').then((m) => m.Sell),
  },
  {
    path: 'sell/new',
    title: 'New listing · Worklane',
    canActivate: [signedInOnly],
    loadComponent: () => import('./pages/listing-edit').then((m) => m.ListingEdit),
  },
  {
    path: 'sell/:id',
    title: 'Edit listing · Worklane',
    canActivate: [signedInOnly],
    loadComponent: () => import('./pages/listing-edit').then((m) => m.ListingEdit),
  },
  {
    path: 'complaints',
    title: 'Complaints · Worklane',
    canActivate: [signedInOnly],
    loadComponent: () => import('./pages/complaints').then((m) => m.Complaints),
  },
  {
    path: 'categories',
    title: 'Categories · Worklane',
    canActivate: [adminOnly],
    loadComponent: () => import('./pages/categories').then((m) => m.Categories),
  },
  {
    path: '**',
    title: 'Not found · Worklane',
    loadComponent: () => import('./pages/not-found').then((m) => m.NotFound),
  },
];
