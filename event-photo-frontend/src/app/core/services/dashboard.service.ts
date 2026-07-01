import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { DashboardStats, GuestDashboard } from '../models/dashboard.model';
import { PageResponse } from '../models/page.model';
import { Photo } from '../models/photo.model';

@Injectable({ providedIn: 'root' })
export class DashboardService {
  private readonly baseUrl = `${environment.apiBaseUrl}/dashboard`;

  constructor(private http: HttpClient) {}

  getAdminStats(): Observable<DashboardStats> {
    return this.http.get<DashboardStats>(`${this.baseUrl}/admin/stats`);
  }

  getGuestDashboard(search = '', page = 0, size = 12): Observable<GuestDashboard> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (search) {
      params = params.set('search', search);
    }
    return this.http.get<GuestDashboard>(`${this.baseUrl}/guest`, { params });
  }

  getGuestTaggedPhotos(search = '', page = 0, size = 12): Observable<PageResponse<Photo>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (search) {
      params = params.set('search', search);
    }
    return this.http.get<PageResponse<Photo>>(`${this.baseUrl}/guest/photos`, { params });
  }
}
