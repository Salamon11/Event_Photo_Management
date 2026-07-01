import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { GuestRegistration } from '../models/guest.model';
import { PageResponse } from '../models/page.model';

@Injectable({ providedIn: 'root' })
export class GuestService {
  private readonly baseUrl = `${environment.apiBaseUrl}/guests`;

  constructor(private http: HttpClient) {}

  getMyRegistrations(): Observable<GuestRegistration[]> {
    return this.http.get<GuestRegistration[]>(`${this.baseUrl}/me/registrations`);
  }

  getEventGuests(eventId: string, search = '', page = 0, size = 20): Observable<PageResponse<GuestRegistration>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (search) {
      params = params.set('search', search);
    }
    return this.http.get<PageResponse<GuestRegistration>>(`${this.baseUrl}/events/${eventId}`, { params });
  }

  getAllGuests(search = '', page = 0, size = 20): Observable<PageResponse<GuestRegistration>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (search) {
      params = params.set('search', search);
    }
    return this.http.get<PageResponse<GuestRegistration>>(this.baseUrl, { params });
  }
}
