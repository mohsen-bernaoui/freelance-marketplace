import mongoose from 'mongoose';

const paymentSchema = new mongoose.Schema({
  // One key per thing being bought: the unique index is what stops a double charge.
  key: { type: String, required: true, unique: true },
  userId: { type: String, required: true, index: true },
  orderId: Number,
  plan: String,
  description: { type: String, required: true },
  amountCents: { type: Number, required: true },
  status: { type: String, enum: ['pending', 'succeeded', 'failed', 'refunded'], required: true },
  // False while money has been taken but the order or plan has not been told yet.
  applied: { type: Boolean, default: false },
  attempt: { type: Number, default: 1 },
  provider: String,
  providerId: String,
}, { timestamps: true });

export const Payment = mongoose.model('Payment', paymentSchema);
