import { Injectable, signal, computed } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import { AuthRequest, AuthResponse, RegisterRequest } from '../models/api.models';
import { Role } from '../models/enums';

@Injectable({ providedIn: 'root' })
export class AuthService {
  currentUser = signal<AuthResponse | null>(this.load());
  isLoggedIn = computed(() => !!this.currentUser());
  userRole = computed(() => this.currentUser()?.role ?? null);

  constructor(private http: HttpClient, private router: Router) {}

  login(req: AuthRequest) {
    return this.http.post<AuthResponse>('/api/auth/login', req).pipe(
      tap(r => { localStorage.setItem('ats_token', r.token); localStorage.setItem('ats_user', JSON.stringify(r)); this.currentUser.set(r); }));
  }

  register(req: RegisterRequest) { return this.http.post<AuthResponse>('/api/auth/register', req); }

  logout() { localStorage.removeItem('ats_token'); localStorage.removeItem('ats_user'); this.currentUser.set(null); this.router.navigate(['/login']); }
  getToken(): string | null { return localStorage.getItem('ats_token'); }
  hasRole(...roles: Role[]): boolean { const r = this.userRole(); return r !== null && roles.includes(r); }
  private load(): AuthResponse | null { const j = localStorage.getItem('ats_user'); return j ? JSON.parse(j) : null; }
}
