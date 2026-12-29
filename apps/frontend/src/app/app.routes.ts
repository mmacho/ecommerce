import type { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'catalog' },
  {
    path: 'catalog',
    title: 'Catálogo · ShopStack',
    loadComponent: () => import('./features/catalog/catalog-page').then((m) => m.CatalogPage),
  },
  {
    path: 'cart',
    title: 'Carrito · ShopStack',
    canActivate: [authGuard],
    loadComponent: () => import('./features/cart/cart-page').then((m) => m.CartPage),
  },
  {
    path: 'checkout',
    title: 'Checkout · ShopStack',
    canActivate: [authGuard],
    loadComponent: () => import('./features/checkout/checkout-page').then((m) => m.CheckoutPage),
  },
  {
    path: 'notifications',
    title: 'Avisos · ShopStack',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/notifications/notifications-page').then((m) => m.NotificationsPage),
  },
  {
    path: 'login',
    title: 'Entrar · ShopStack',
    loadComponent: () => import('./features/auth/auth-page').then((m) => m.AuthPage),
  },
  {
    path: 'callback',
    title: 'Entrando · ShopStack',
    loadComponent: () =>
      import('./features/auth/auth-callback-page').then((m) => m.AuthCallbackPage),
  },
  { path: '**', redirectTo: 'catalog' },
];
