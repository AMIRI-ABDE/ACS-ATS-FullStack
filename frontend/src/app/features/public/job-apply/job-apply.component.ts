import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { PublicJobService } from '@core/services/public-job.service';
import { RecruitmentRequestResponse } from '@core/models/api.models';
import { StatusBadgeComponent } from '@shared/components/status-badge/status-badge.component';
import { FileUploadComponent } from '@shared/components/file-upload/file-upload.component';

@Component({
  selector: 'app-job-apply', standalone: true, imports: [CommonModule, FormsModule, RouterLink, StatusBadgeComponent, FileUploadComponent],
  template: `
    <div class="login-wrapper">
      <div class="container py-5" style="max-width:800px">
        <a routerLink="/jobs" class="btn btn-link text-muted p-0 mb-4 d-inline-block"><i class="bi bi-arrow-left me-1"></i>Retour aux offres</a>

        @if (job) {
          <div class="card border-0 shadow-sm rounded-3 mb-4"><div class="card-body p-4">
            <div class="d-flex align-items-center gap-2 mb-2">
              <img src="assets/logo.png" alt="ACS" height="28">
              <span class="text-muted small">Atlas Cloud Services</span>
            </div>
            <h4 class="fw-bold mb-2">{{ job.jobDescription.title }}</h4>
            <div class="d-flex gap-2 mb-3"><app-status-badge [status]="job.jobDescription.contractType"/><app-status-badge [status]="job.jobDescription.specialty"/></div>
            <div class="small text-muted"><i class="bi bi-building me-1"></i>{{ job.department }} · {{ job.jobDescription.seniorityLevel }} · {{ job.jobDescription.minYearsExperience }} ans min</div>
            @if (job.jobDescription.description) { <p class="mt-3 small">{{ job.jobDescription.description }}</p> }
          </div></div>

          @if (success) {
            <div class="card border-0 shadow-sm rounded-3"><div class="card-body p-5 text-center">
              <i class="bi bi-check-circle fs-1 text-success d-block mb-3"></i>
              <h5 class="fw-bold">Candidature envoyée !</h5>
              <p class="text-muted">Votre CV a été reçu et sera traité dans les plus brefs délais.</p>
              <a routerLink="/jobs" class="btn btn-outline-primary btn-sm">Voir d'autres offres</a>
            </div></div>
          } @else {
            <div class="card border-0 shadow-sm rounded-3"><div class="card-body p-4">
              <h6 class="fw-semibold mb-3">Déposer votre candidature</h6>
              <app-file-upload (fileSelected)="file=$event"/>
              <hr class="my-3">
              <div class="row g-3">
                <div class="col-sm-6"><label class="form-label small fw-medium">Prénom *</label><input class="form-control" [(ngModel)]="firstName"></div>
                <div class="col-sm-6"><label class="form-label small fw-medium">Nom *</label><input class="form-control" [(ngModel)]="lastName"></div>
                <div class="col-sm-6"><label class="form-label small fw-medium">Email *</label><input type="email" class="form-control" [(ngModel)]="email"></div>
                <div class="col-sm-6"><label class="form-label small fw-medium">Téléphone</label><input class="form-control" [(ngModel)]="phone"></div>
              </div>
              @if (error) { <div class="alert alert-danger py-2 small mt-3">{{ error }}</div> }
              <button class="btn btn-primary mt-4 w-100" (click)="apply()" [disabled]="loading || !file || !firstName || !lastName || !email">
                @if (loading) { <span class="spinner-border spinner-border-sm me-2"></span> }
                <i class="bi bi-send me-1"></i>Envoyer ma candidature
              </button>
            </div></div>
          }
        } @else { <div class="text-center py-5"><span class="spinner-border text-primary"></span></div> }
      </div>
    </div>`
})
export class JobApplyComponent implements OnInit {
  job: RecruitmentRequestResponse | null = null;
  file: File | null = null;
  firstName = ''; lastName = ''; email = ''; phone = '';
  loading = false; error = ''; success = false;

  constructor(private route: ActivatedRoute, private ps: PublicJobService) {}
  ngOnInit() { this.ps.getJob(+this.route.snapshot.paramMap.get('id')!).subscribe(j => this.job = j); }

  apply() {
    if (!this.file || !this.job) return;
    this.loading = true; this.error = '';
    this.ps.apply(this.job.id, this.file, {
      candidateFirstName: this.firstName, candidateLastName: this.lastName,
      candidateEmail: this.email, candidatePhone: this.phone
    }).subscribe({
      next: () => { this.success = true; this.loading = false; },
      error: e => { this.error = e.error?.message ?? 'Erreur lors de l\'envoi.'; this.loading = false; }
    });
  }
}
