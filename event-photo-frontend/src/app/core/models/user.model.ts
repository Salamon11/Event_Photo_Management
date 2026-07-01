export interface User {
  userId: string;
  name: string;
  email: string;
  profilePicture?: string;
  role: 'ADMIN' | 'GUEST';
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  user: User;
  eventId?: string;
}
