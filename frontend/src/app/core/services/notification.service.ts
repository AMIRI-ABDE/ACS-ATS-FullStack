import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { NotificationResponse, Page } from '../models/api.models';
import { map } from 'rxjs';
@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly API = '/api/notifications';
  constructor(private http: HttpClient) {}
  findAll(page = 0) { return this.http.get<Page<NotificationResponse>>(this.API, { params: { page: String(page), size: '10' } }); }
  getUnreadCount() { return this.http.get<Record<string, number>>(this.API + '/unread-count').pipe(map(r => r['count'] ?? 0)); }
  markAsRead(id: number) { return this.http.patch<void>(this.API + '/' + id + '/read', null); }
}
