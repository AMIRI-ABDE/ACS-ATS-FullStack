import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { PublicJobService } from '@core/services/public-job.service';
import { RecruitmentRequestResponse, Page } from '@core/models/api.models';
import { StatusBadgeComponent } from '@shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-job-list', standalone: true, imports: [CommonModule, RouterLink, StatusBadgeComponent],
  template: `
    <div class="login-wrapper">
      <div class="container py-5">
        <div class="text-center mb-5">
          <img src="assets/logo.png" alt="ACS" height="56" class="mb-3">
          <h3 class="fw-bold">Atlas Cloud Services — Offres d'emploi</h3>
          <p class="text-muted">Découvrez nos postes ouverts et postulez directement</p>
          <a routerLink="/login" class="btn btn-link small text-muted">Espace collaborateur →</a>
        </div>

        <div class="row g-4 justify-content-center">
          @for (j of page?.content; track j.id) {
            <div class="col-md-6 col-lg-4">
              <div class="card border-0 shadow-sm rounded-3 h-100">
                <div class="card-body p-4">
                  <h5 class="fw-semibold mb-2">{{ j.jobDescription.title }}</h5>
                  <div class="d-flex gap-2 mb-3">
                    <app-status-badge [status]="j.jobDescription.contractType"/>
                    <app-status-badge [status]="j.jobDescription.specialty"/>
                  </div>
                  <div class="small text-muted mb-1"><i class="bi bi-building me-1"></i>{{ j.department }}</div>
                  <div class="small text-muted mb-1"><i class="bi bi-bar-chart me-1"></i>{{ j.jobDescription.seniorityLevel }} · {{ j.jobDescription.minYearsExperience }} ans min</div>
                  <div class="small text-muted mb-3"><i class="bi bi-calendar me-1"></i>Échéance : {{ j.deadline | date:'dd/MM/yyyy' }}</div>
                  @if (j.jobDescription.technicalSkills) {
                    <div class="d-flex flex-wrap gap-1 mb-3">
                      @for (s of j.jobDescription.technicalSkills.split(','); track s) {
                        <span class="badge rounded-pill" style="background:#EEEDF7;color:#4B3F9E;font-size:.7rem">{{ s.trim() }}</span>
                      }
                    </div>
                  }
                  <a [routerLink]="['/jobs', j.id]" class="btn btn-primary btn-sm w-100"><i class="bi bi-send me-1"></i>Postuler</a>
                </div>
              </div>
            </div>
          } @empty {
            <div class="col-12 text-center text-muted py-5">
              <i class="bi bi-briefcase fs-1 d-block mb-2"></i>
              Aucune offre publiée pour le moment.
            </div>
          }
        </div>
      </div>
    </div>`
})
export class JobListComponent implements OnInit {
  page: Page<RecruitmentRequestResponse> | null = null;
  constructor(private ps: PublicJobService) {}
  ngOnInit() { this.ps.listJobs().subscribe(p => this.page = p); }
}
