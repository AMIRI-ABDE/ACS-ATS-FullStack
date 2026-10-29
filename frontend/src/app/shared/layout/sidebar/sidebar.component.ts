import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink, RouterLinkActive } from '@angular/router';

@Component({
  selector: 'app-sidebar', standalone: true, imports: [CommonModule, RouterLink, RouterLinkActive],
  template: `
    <nav class="sidebar bg-white border-end d-flex flex-column py-2" (mouseenter)="ex=true" (mouseleave)="ex=false" [class.expanded]="ex">
      <ul class="nav flex-column flex-grow-1">
        @for (i of items; track i.route) {
          <li class="nav-item">
            <a [routerLink]="i.route" routerLinkActive="active" [routerLinkActiveOptions]="{exact:i.exact}" class="nav-link d-flex align-items-center gap-2">
              <i class="bi" [ngClass]="i.icon" style="font-size:1.25rem;width:24px;text-align:center"></i>
              @if (ex) { <span class="small">{{i.label}}</span> }
            </a>
          </li>
        }
      </ul>
    </nav>`
})
export class SidebarComponent {
  ex = false;
  items = [
    { route: '/dashboard', icon: 'bi-grid-1x2', label: 'Tableau de bord', exact: true },
    { route: '/cvs', icon: 'bi-file-earmark-person', label: 'Curriculum vitae', exact: true },
    { route: '/requests', icon: 'bi-briefcase', label: 'Postes', exact: false },
  ];
}
