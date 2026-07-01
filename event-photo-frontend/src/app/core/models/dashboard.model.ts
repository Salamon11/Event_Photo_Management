import { User } from './user.model';
import { GuestRegistration } from './guest.model';
import { Photo } from './photo.model';

export interface DashboardStats {
  totalEvents: number;
  totalGuests: number;
  totalPhotos: number;
  taggedPhotos: number;
}

export interface GuestDashboard {
  profile: User;
  registeredEvents: GuestRegistration[];
  taggedPhotos: Photo[];
  totalTaggedPhotos: number;
}
