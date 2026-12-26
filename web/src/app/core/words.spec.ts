import { Order } from './models';
import { money, nextStep } from './words';

const order = (status: Order['status'], extra: Partial<Order> = {}) =>
  ({ status, buyerId: 'b', buyerName: 'Sami', sellerName: 'Nadia', ...extra }) as Order;

describe('money', () => {
  it('drops the cents only when there are none', () => {
    expect(money(4500)).toBe('$45');
    expect(money(4550)).toBe('$45.50');
    expect(money(1_000_000)).toBe('$10,000');
  });
});

describe('nextStep', () => {
  it('speaks to the side that is looking', () => {
    expect(nextStep(order('PAID'), 'b')).toBe('Waiting for Nadia to accept.');
    expect(nextStep(order('PAID'), 's')).toBe('Accept to start the delivery clock.');
  });

  it('says when a refund is still on its way', () => {
    expect(nextStep(order('CANCELLED', { refundPending: true }), 'b')).toContain('refund');
  });
});
