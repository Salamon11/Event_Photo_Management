export interface Event {
  eventId: string;
  eventName: string;
  description?: string;
  eventDate: string; // ISO date (yyyy-MM-dd)
  venue: string;
  organizerName: string;
  createdBy?: string;
  createdAt?: string;
  updatedAt?: string;
  qrCodeUrl?: string;
  checkInUrl?: string;
}

export interface EventRequest {
  eventName: string;
  description?: string;
  eventDate: string;
  venue: string;
  organizerName: string;
}
