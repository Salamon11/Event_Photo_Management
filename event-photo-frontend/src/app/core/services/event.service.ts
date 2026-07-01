import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Event, EventRequest } from '../models/event.model';

@Injectable({ providedIn: 'root' })
export class EventService {
  private readonly baseUrl = `${environment.apiBaseUrl}/events`;

  constructor(private http: HttpClient) {}

  getAllEvents(): Observable<Event[]> {
    return this.http.get<Event[]>(this.baseUrl);
  }

  getEventById(eventId: string): Observable<Event> {
    return this.http.get<Event>(`${this.baseUrl}/${eventId}`);
  }

  createEvent(request: EventRequest): Observable<Event> {
    return this.http.post<Event>(this.baseUrl, request);
  }

  updateEvent(eventId: string, request: EventRequest): Observable<Event> {
    return this.http.put<Event>(`${this.baseUrl}/${eventId}`, request);
  }

  deleteEvent(eventId: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${eventId}`);
  }

  regenerateQr(eventId: string): Observable<any> {
    return this.http.post(`${environment.apiBaseUrl}/qr/event/${eventId}/regenerate`, {});
  }
}
