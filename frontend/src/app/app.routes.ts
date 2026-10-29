import { Routes } from '@angular/router';
import { authGuard } from '@core/auth/auth.guard';
import { MainLayoutComponent } from '@shared/layout/main-layout/main-layout.component';

export const routes: Routes = [
  // Public pages (no auth)
  { path: 'login', loadComponent: () => import('@features/auth/login/login.component').then(m => m.LoginComponent) },
  { path: 'register', loadComponent: () => import('@features/auth/register/register.component').then(m => m.RegisterComponent) },
  { path: 'jobs', loadComponent: () => import('@features/public/job-list/job-list.component').then(m => m.JobListComponent) },
  { path: 'jobs/:id', loadComponent: () => import('@features/public/job-apply/job-apply.component').then(m => m.JobApplyComponent) },

  // Authenticated pages
  { path: '', component: MainLayoutComponent, canActivate: [authGuard], children: [
    { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
    { path: 'dashboard', loadComponent: () => import('@features/dashboard/dashboard.component').then(m => m.DashboardComponent) },
    { path: 'cvs', loadComponent: () => import('@features/cv/cv-list/cv-list.component').then(m => m.CvListComponent) },
    { path: 'cvs/:id', loadComponent: () => import('@features/cv/cv-detail/cv-detail.component').then(m => m.CvDetailComponent) },
    { path: 'requests', loadComponent: () => import('@features/recruitment/request-list/request-list.component').then(m => m.RequestListComponent) },
    { path: 'requests/:id/edit', loadComponent: () => import('@features/recruitment/request-edit/request-edit.component').then(m => m.RequestEditComponent) },
    { path: 'requests/new', loadComponent: () => import('@features/recruitment/request-create/request-create.component').then(m => m.RequestCreateComponent) },
    { path: 'requests/:id', loadComponent: () => import('@features/recruitment/request-detail/request-detail.component').then(m => m.RequestDetailComponent) },
  ]},
  { path: '**', redirectTo: 'dashboard' }
];
