export interface Category {
  id: number;
  name: string;
  description: string;
}

export interface Listing {
  id: number;
  sellerId: string;
  sellerName: string;
  sellerPro: boolean;
  categoryId: number;
  title: string;
  description: string;
  priceCents: number;
  deliveryDays: number;
  active: boolean;
  createdAt: string;
}

export interface Results {
  items: Listing[];
  total: number;
  page: number;
  size: number;
}

export type OrderStatus =
  'AWAITING_PAYMENT' | 'PAID' | 'IN_PROGRESS' | 'DELIVERED' | 'COMPLETED' | 'CANCELLED';

export type OrderAction =
  'PAY' | 'ACCEPT' | 'DECLINE' | 'CANCEL' | 'DELIVER' | 'REVISE' | 'COMPLETE';

export interface Message {
  id: number;
  senderName: string;
  mine: boolean;
  body: string;
  sentAt: string;
}

export interface Order {
  id: number;
  listingId: number;
  listingTitle: string;
  sellerId: string;
  sellerName: string;
  buyerId: string;
  buyerName: string;
  priceCents: number;
  deliveryDays: number;
  brief: string;
  status: OrderStatus;
  refundPending: boolean;
  createdAt: string;
  dueAt: string | null;
  events: { status: OrderStatus; actor: string; note: string | null; at: string }[];
  actions: OrderAction[];
}

export interface Review {
  id: number;
  orderId: number;
  authorId: string;
  authorName: string;
  rating: number;
  comment: string;
  createdAt: string;
}

export interface Rating {
  listingId: number;
  average: number;
  count: number;
}

export interface Plan {
  plan: string;
  months: number;
  priceCents: number;
}

export interface MyPlan {
  active: boolean;
  plan: string | null;
  expiresAt: string | null;
}

export type ComplaintStatus = 'OPEN' | 'IN_REVIEW' | 'RESOLVED' | 'REJECTED';

export interface Complaint {
  id: number;
  orderId: number;
  authorName: string;
  subject: string;
  description: string;
  status: ComplaintStatus;
  response: string | null;
  createdAt: string;
}
