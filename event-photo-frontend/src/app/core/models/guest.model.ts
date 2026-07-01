export interface TaggedGuest {
  userId: string;
  name: string;
  email: string;
  profilePicture?: string;
}

export interface GuestRegistration {
  registrationId: string;
  eventId: string;
  eventName: string;
  userId: string;
  guestName: string;
  email: string;
  profilePicture?: string;
  registeredAt: string;
}
