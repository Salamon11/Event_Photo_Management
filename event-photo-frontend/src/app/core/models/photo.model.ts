import { TaggedGuest } from './guest.model';

export interface Photo {
  photoId: string;
  eventId: string;
  eventName: string;
  fileName: string;
  originalFileName: string;
  mimeType: string;
  fileSize: number;
  caption?: string;
  uploadedBy?: string;
  thumbnailUrl: string;
  downloadUrl: string;
  createdAt: string;
  updatedAt: string;
  taggedGuests: TaggedGuest[];
  tagged: boolean;
}

export interface PhotoUpdateRequest {
  caption?: string;
}

export interface PhotoGuestTagRequest {
  userIds: string[];
}
