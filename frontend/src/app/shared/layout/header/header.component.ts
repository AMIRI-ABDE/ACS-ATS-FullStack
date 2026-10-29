import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { AuthService } from '@core/auth/auth.service';
import { NotificationService } from '@core/services/notification.service';
import { NotificationResponse } from '@core/models/api.models';

@Component({
  selector: 'app-header', standalone: true, imports: [CommonModule, RouterLink],
  template: `
    <header class="app-header d-flex align-items-center px-3 position-sticky top-0" style="z-index:1030">
      <a routerLink="/dashboard" class="d-flex align-items-center text-decoration-none me-4">
        <img src="assets/logo.png" alt="ACS" height="36" class="me-2">
        <span class="fw-bold text-dark d-none d-md-inline">Atlas Cloud Services</span>
      </a>
      <div class="flex-grow-1"></div>

      <!-- Notification dropdown -->
      <div class="dropdown me-2 position-relative">
        <button class="btn btn-link text-body position-relative p-2" (click)="toggleNotifs()">
          <i class="bi bi-bell fs-5"></i>
          @if (unread > 0) { <span class="position-absolute top-0 start-100 translate-middle badge rounded-pill bg-warning text-dark" style="font-size:.6rem">{{unread>99?'99+':unread}}</span> }
        </button>
        @if (showNotifs) {
          <div class="dropdown-menu dropdown-menu-end show shadow notif-dropdown p-0 position-absolute end-0" style="right:0;left:auto;max-width:calc(100vw - 20px)">
            <div class="p-3 border-bottom d-flex justify-content-between align-items-center">
              <span class="fw-semibold small">Notifications</span>
              <span class="badge bg-primary rounded-pill">{{unread}}</span>
            </div>
            @for (n of notifs; track n.id) {
              <div class="px-3 py-2 border-bottom d-flex gap-2 align-items-start" [class.bg-light]="!n.read" style="cursor:pointer" (click)="readNotif(n)">
                <i class="bi bi-circle-fill mt-1" [class.text-primary]="!n.read" [class.text-muted]="n.read" style="font-size:.5rem"></i>
                <div><div class="small" [class.fw-medium]="!n.read">{{n.message}}</div><div class="text-muted" style="font-size:.7rem">{{n.createdAt | date:'dd/MM HH:mm'}}</div></div>
              </div>
            } @empty { <div class="text-center text-muted small py-3">Aucune notification</div> }
          </div>
        }
      </div>

      <!-- User menu -->
      @if (auth.currentUser(); as u) {
        <div class="dropdown">
          <button class="btn btn-link text-body text-decoration-none d-flex align-items-center gap-2 p-2" (click)="showUser=!showUser">
            <div class="rounded-circle bg-primary text-white d-flex align-items-center justify-content-center" style="width:32px;height:32px;font-size:.75rem">{{u.firstName[0]}}{{u.lastName[0]}}</div>
            <span class="d-none d-md-inline small">{{u.firstName}} {{u.lastName}}</span>
            <i class="bi bi-chevron-down" style="font-size:.6rem"></i>
          </button>
          @if (showUser) {
            <ul class="dropdown-menu dropdown-menu-end show shadow-sm border-0">
              <li><span class="dropdown-item-text small text-muted">{{u.role}} — {{u.department}}</span></li>
              <li><hr class="dropdown-divider"></li>
              <li><button class="dropdown-item small" (click)="auth.logout()"><i class="bi bi-box-arrow-right me-2"></i>Déconnexion</button></li>
            </ul>
          }
        </div>
      }
    </header>`
})
export class HeaderComponent implements OnInit {
  unread = 0; notifs: NotificationResponse[] = []; showNotifs = false; showUser = false;
  constructor(public auth: AuthService, private ns: NotificationService) {}
  ngOnInit() {
    this.ns.getUnreadCount().subscribe(n => this.unread = n);
    this.ns.findAll().subscribe(p => this.notifs = p.content);
  }
  toggleNotifs() { this.showNotifs = !this.showNotifs; this.showUser = false; }
  readNotif(n: NotificationResponse) { if (!n.read) { this.ns.markAsRead(n.id).subscribe(() => { n.read = true; this.unread = Math.max(0, this.unread - 1); }); } }
}
