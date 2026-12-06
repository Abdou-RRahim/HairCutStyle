
export interface ServiceOffering {
  id: number;
  name: string;
  description: string;
  category: string;
  price: number;
  currency: string;
  durationMinutes: number;
  active: boolean;
  imageUrl?: string | null;
}

export interface AvailableSlot {
  stylistId: string;
  startTime: string;
  endTime: string;
}

export type ReservationStatus =
  | "PENDING_PAYMENT"
  | "CONFIRMED"
  | "PAYMENT_FAILED"
  | "PAYMENT_UNKNOWN"
  | "CANCELLED";

export interface ReservationResponse {
  id: string;
  customerId: string;
  serviceId: number;
  stylistId: string;
  startTime: string;
  endTime: string;
  amount: number;
  currency: string;
  status: ReservationStatus;
  holdId: string | null;
  paymentId: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface ApiError {
  message: string;
}
