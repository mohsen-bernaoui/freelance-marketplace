import { ComplaintStatus, Order, OrderStatus } from './models';

const MONEY = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' });

export function money(cents: number): string {
  return MONEY.format(cents / 100).replace(/\.00$/, '');
}

export const ORDER_STATUS: Record<OrderStatus, string> = {
  AWAITING_PAYMENT: 'Awaiting payment',
  PAID: 'Paid',
  IN_PROGRESS: 'In progress',
  DELIVERED: 'Delivered',
  COMPLETED: 'Completed',
  CANCELLED: 'Cancelled',
};

export const COMPLAINT_STATUS: Record<ComplaintStatus, string> = {
  OPEN: 'Open',
  IN_REVIEW: 'In review',
  RESOLVED: 'Resolved',
  REJECTED: 'Rejected',
};

/** One sentence that tells this person whose turn it is. */
export function nextStep(order: Order, userId: string): string {
  const buying = order.buyerId === userId;
  const other = buying ? order.sellerName : order.buyerName;
  switch (order.status) {
    case 'AWAITING_PAYMENT':
      return buying ? 'Pay to send the order to the seller.' : `Waiting for ${other} to pay.`;
    case 'PAID':
      return buying ? `Waiting for ${other} to accept.` : 'Accept to start the delivery clock.';
    case 'IN_PROGRESS':
      return buying ? `${other} is working on it.` : 'Deliver with a note when the work is ready.';
    case 'DELIVERED':
      return buying ? 'Check the work, then accept it or ask for changes.' : `Waiting for ${other}.`;
    case 'COMPLETED':
      return 'This order is finished.';
    case 'CANCELLED':
      return order.refundPending
        ? 'Cancelled. The refund is on its way.'
        : 'This order was cancelled.';
  }
}
