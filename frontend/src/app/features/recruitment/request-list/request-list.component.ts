import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { RecruitmentRequestService } from '@core/services/recruitment-request.service';
import { RecruitmentRequestResponse, Page } from '@core/models/api.models';
import { StatusBadgeComponent } from '@shared/components/status-badge/status-badge.component';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/models/enums';

@Component({
  selector: 'app-request-list', standalone: true, imports: [CommonModule, RouterLink, StatusBadgeComponent],
  template: `
    <div class="d-flex align-items-center justify-content-between mb-4">
      <div><h4 class="fw-bold mb-1">Postes et demandes</h4><p class="text-muted small mb-0">{{page?.totalElements??0}} demande(s)</p></div>
      @if(canCreate){<a routerLink="/requests/new" class="btn btn-primary btn-sm"><i class="bi bi-plus-lg me-1"></i>Nouveau poste</a>}
    </div>
    <div class="card border-0 shadow-sm rounded-3"><div class="table-responsive">
      <table class="table table-hover align-middle mb-0">
        <thead class="bg-light"><tr>
          <th class="small fw-semibold text-muted ps-3">Poste</th>
          <th class="small fw-semibold text-muted">Département</th>
          <th class="small fw-semibold text-muted">Priorité</th>
          <th class="small fw-semibold text-muted">Statut</th>
          <th class="small fw-semibold text-muted text-center">CV</th>
          <th class="small fw-semibold text-muted">Publié</th>
          <th class="small fw-semibold text-muted">Échéance</th>
          <th class="small fw-semibold text-muted"></th>
        </tr></thead>
        <tbody>
          @for(r of page?.content;track r.id){
            <tr>
              <td class="ps-3" style="cursor:pointer" [routerLink]="['/requests',r.id]"><div class="fw-medium">{{r.jobDescription.title}}</div><div class="text-muted small">{{r.jobDescription.specialty}} · {{r.jobDescription.contractType}} · {{r.jobDescription.numberOfPositions}} poste(s)</div></td>
              <td class="small">{{r.department}}</td>
              <td><app-status-badge [status]="r.priority"/></td>
              <td><app-status-badge [status]="r.status"/></td>
              <td class="small text-center fw-medium">{{r.cvCount}}</td>
              <td>@if(r.published){<span class="badge bg-success rounded-pill">En ligne</span>}@else{<span class="badge bg-secondary rounded-pill">Non</span>}</td>
              <td class="small text-muted">{{r.deadline|date:'dd/MM/yyyy'}}</td>
              <td>@if(!r.published && canPublish){<button class="btn btn-outline-primary btn-sm" (click)="publish(r);$event.stopPropagation()"><i class="bi bi-globe me-1"></i>Publier</button>}</td>
            </tr>
          }@empty{<tr><td colspan="8" class="text-center text-muted py-5">Aucune demande</td></tr>}
        </tbody>
      </table>
    </div></div>`
})
export class RequestListComponent implements OnInit {
  page: Page<RecruitmentRequestResponse> | null = null;
  constructor(private rs: RecruitmentRequestService, private auth: AuthService) {}
  get canCreate() { return this.auth.hasRole(Role.MANAGER, Role.RH, Role.ADMIN); }
  get canPublish() { return this.auth.hasRole(Role.RH, Role.ADMIN); }
  ngOnInit() { this.load(); }
  load() { this.rs.findAll().subscribe(p => this.page = p); }
  publish(r: RecruitmentRequestResponse) { this.rs.publish(r.id).subscribe(updated => { r.published = updated.published; r.status = updated.status; }); }
}
