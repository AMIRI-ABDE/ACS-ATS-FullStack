import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { RecruitmentRequestService } from '@core/services/recruitment-request.service';
import { CvService } from '@core/services/cv.service';
import { RecruitmentRequestResponse, CvSimilarityResult, CvResponse } from '@core/models/api.models';
import { RequestStatus, SelectionStatus, Role } from '@core/models/enums';
import { StatusBadgeComponent } from '@shared/components/status-badge/status-badge.component';
import { AuthService } from '@core/auth/auth.service';

@Component({
  selector: 'app-request-detail', standalone: true,
  imports: [CommonModule, RouterLink, StatusBadgeComponent],
  template: `
    @if (r) {
      <div class="d-flex align-items-center gap-2 mb-4">
        <a routerLink="/requests" class="btn btn-link text-muted p-0"><i class="bi bi-arrow-left"></i></a>
        <h4 class="fw-bold mb-0">{{ r.jobDescription.title }}</h4>
        <app-status-badge [status]="r.status"/>
        <app-status-badge [status]="r.priority"/>
        @if (r.published) { <span class="badge bg-success rounded-pill">En ligne</span> }
      </div>

      <div class="row g-4">
        <div class="col-lg-8">
          <!-- Fiche de poste -->
          <div class="card border-0 shadow-sm rounded-3 mb-3"><div class="card-body p-4">
            <h6 class="fw-semibold mb-3">Fiche de poste</h6>
            <div class="row g-3">
              <div class="col-sm-4"><div class="small text-muted">Contrat</div><app-status-badge [status]="r.jobDescription.contractType"/></div>
              <div class="col-sm-4"><div class="small text-muted">Specialite</div><div>{{ r.jobDescription.specialty }}</div></div>
              <div class="col-sm-4"><div class="small text-muted">Seniorite</div><div>{{ r.jobDescription.seniorityLevel }}</div></div>
              <div class="col-sm-4"><div class="small text-muted">Exp. min</div><div>{{ r.jobDescription.minYearsExperience }} ans</div></div>
              <div class="col-sm-4"><div class="small text-muted">Postes</div><div>{{ r.jobDescription.numberOfPositions }}</div></div>
              <div class="col-sm-4"><div class="small text-muted">Echeance</div><div>{{ r.deadline | date:'dd/MM/yyyy' }}</div></div>
              @if (r.jobDescription.technicalSkills) {
                <div class="col-12"><div class="small text-muted mb-1">Competences techniques</div>
                  <div class="d-flex flex-wrap gap-1">@for (s of r.jobDescription.technicalSkills.split(','); track s) { <span class="badge rounded-pill" style="background:#EEEDF7;color:#4B3F9E">{{ s.trim() }}</span> }</div>
                </div>
              }
              @if (r.jobDescription.softSkills) { <div class="col-12"><div class="small text-muted">Competences transversales</div><div>{{ r.jobDescription.softSkills }}</div></div> }
              @if (r.jobDescription.description) { <div class="col-12"><div class="small text-muted">Description</div><div>{{ r.jobDescription.description }}</div></div> }
            </div>
          </div></div>

          <!-- MATCHING : Top candidats -->
          <div class="card border-0 shadow-sm rounded-3"><div class="card-body p-4">
            <div class="d-flex align-items-center justify-content-between mb-3">
              <h6 class="fw-semibold mb-0"><i class="bi bi-stars text-primary me-2"></i>Candidats les plus adaptes</h6>
              @if (!matchLoaded) { <button class="btn btn-primary btn-sm" (click)="loadMatches()"><i class="bi bi-search me-1"></i>Rechercher</button> }
              @else { <button class="btn btn-outline-primary btn-sm" (click)="loadMatches()"><i class="bi bi-arrow-clockwise me-1"></i>Actualiser</button> }
            </div>
            @if (matchLoading) { <div class="text-center py-4"><span class="spinner-border spinner-border-sm text-primary me-2"></span><span class="small text-muted">Analyse des profils...</span></div> }
            @if (matchLoaded && !matchLoading) {
              @if (matches.length === 0) {
                <div class="text-center text-muted py-4"><i class="bi bi-person-x fs-3 d-block mb-2"></i><div class="small">Aucun profil correspondant. Publiez l'offre pour recevoir des candidatures.</div></div>
              } @else {
                <div class="table-responsive"><table class="table table-hover align-middle mb-0">
                  <thead><tr>
                    <th class="small fw-semibold text-muted" style="width:50px">#</th>
                    <th class="small fw-semibold text-muted">Score</th>
                    <th class="small fw-semibold text-muted">Candidat</th>
                    <th class="small fw-semibold text-muted">Specialite</th>
                    <th class="small fw-semibold text-muted">Seniorite</th>
                    <th class="small fw-semibold text-muted">Exp.</th>
                    <th class="small fw-semibold text-muted">Decision</th>
                    <th class="small fw-semibold text-muted"></th>
                  </tr></thead>
                  <tbody>@for (m of matches; track m.cv.id; let i = $index) {
                    <tr [class.table-warning]="i===0">
                      <td>
                        @if (i===0) { <span class="fw-bold text-warning">1er</span> }
                        @else if (i===1) { <span class="fw-bold text-muted">2e</span> }
                        @else if (i===2) { <span class="fw-bold text-muted">3e</span> }
                        @else { <span class="small text-muted">{{ i+1 }}</span> }
                      </td>
                      <td><div class="d-flex align-items-center gap-2">
                        <div class="progress" style="height:8px;width:70px"><div class="progress-bar" [class]="scCls(m.score)" [style.width.%]="m.score*100"></div></div>
                        <span class="small fw-bold" [class]="scTxt(m.score)">{{ (m.score*100)|number:'1.0-0' }}%</span>
                      </div></td>
                      <td><a [routerLink]="['/cvs',m.cv.id]" class="text-decoration-none text-dark fw-medium">{{ m.cv.candidateName ?? 'Sans nom' }} <i class="bi bi-arrow-right ms-1" style="font-size:.7rem"></i></a></td>
                      <td class="small">{{ m.cv.candidateSpecialty ?? '-' }}</td>
                      <td class="small">{{ m.cv.candidateSeniority ?? '-' }}</td>
                      <td class="small">{{ m.cv.yearsOfExperience != null ? m.cv.yearsOfExperience+'a' : '-' }}</td>
                      <td><app-status-badge [status]="m.cv.selectionStatus"/></td>
                      <td>
  @if (can) {
    <div class="d-flex gap-1">
      @if (m.cv.selectionStatus !== 'SHORTLISTED' && m.cv.selectionStatus !== 'RETAINED') {
        <button class="btn btn-outline-info btn-sm py-0 px-2" (click)="shortlist(m)" title="Preselectionner"><i class="bi bi-bookmark-check"></i></button>
      }
      @if (m.cv.selectionStatus !== 'RETAINED') {
        <button class="btn btn-outline-success btn-sm py-0 px-2" (click)="retain(m)" title="Retenir"><i class="bi bi-check-circle"></i></button>
      }
    </div>
  }
</td>
                    </tr>
                  }</tbody>
                </table></div>
              }
            }
          </div></div>
        </div>

        <!-- Right sidebar -->
        <div class="col-lg-4">
          <div class="card border-0 shadow-sm rounded-3 mb-3"><div class="card-body p-4">
            <h6 class="fw-semibold mb-3">Informations</h6>
            @if (retainedCvs.length > 0) {
  <div class="card border-0 shadow-sm rounded-3 mt-3"><div class="card-body p-4">
    <h6 class="fw-semibold mb-3"><i class="bi bi-person-check text-success me-2"></i>Candidats retenus ({{ retainedCvs.length }})</h6>
    @for (cv of retainedCvs; track cv.id) {
      <div class="d-flex align-items-center gap-2 mb-2">
        <div class="rounded-circle bg-success text-white d-flex align-items-center justify-content-center" style="width:28px;height:28px;font-size:.65rem">{{ cv.candidateName?.charAt(0) }}</div>
        <a [routerLink]="['/cvs',cv.id]" class="small text-decoration-none">{{ cv.candidateName }}</a>
        <app-status-badge [status]="cv.selectionStatus"/>
      </div>
    }
  </div></div>
}
            <div class="small text-muted mb-1">Departement : <strong>{{ r.department }}</strong></div>
            <div class="small text-muted mb-1">Demandeur : {{ r.requestedByName }}</div>
            <div class="small text-muted mb-1">CV recus : <strong>{{ r.cvCount }}</strong></div>
            <div class="small text-muted mb-3">Creee le {{ r.createdAt | date:'dd/MM/yyyy' }}</div>
            @if (can) { <div class="d-flex flex-column gap-2">
            <a [routerLink]="['/requests', r.id, 'edit']" class="btn btn-outline-secondary btn-sm"><i class="bi bi-pencil me-1"></i>Modifier l'offre</a>
              @if (r.status==='PENDING') { <button class="btn btn-primary btn-sm" (click)="chg('IN_PROGRESS')"><i class="bi bi-play me-1"></i>Passer en cours</button> }
              @if (r.status!=='CLOSED') { <button class="btn btn-success btn-sm" (click)="chg('CLOSED')"><i class="bi bi-check-lg me-1"></i>Cloturer</button> }
              @if (!r.published) { <button class="btn btn-outline-primary btn-sm" (click)="pub()"><i class="bi bi-globe me-1"></i>Publier l'offre</button> }
              @if (r.published) { <a href="/jobs" target="_blank" class="btn btn-outline-secondary btn-sm"><i class="bi bi-box-arrow-up-right me-1"></i>Portail candidat</a> }
            </div> }
          </div></div>
        </div>
      </div>
    } @else { <div class="text-center py-5"><span class="spinner-border text-primary"></span></div> }
  `
})
export class RequestDetailComponent implements OnInit {
  r: RecruitmentRequestResponse | null = null;
  matches: CvSimilarityResult[] = [];
  matchLoaded = false; matchLoading = false;
  retainedCvs: CvResponse[] = [];

  constructor(private route: ActivatedRoute, private rs: RecruitmentRequestService, private cvs: CvService, private auth: AuthService) {}
  get can() { return this.auth.hasRole(Role.RH, Role.ADMIN, Role.MANAGER); }

ngOnInit() {
  this.rs.findById(+this.route.snapshot.paramMap.get('id')!).subscribe(r => {
    this.r = r;
    this.loadMatches();
    this.cvs.search({ recruitmentRequestId: r.id }).subscribe(p => {
      this.retainedCvs = p.content.filter(cv => cv.selectionStatus === 'RETAINED' || cv.selectionStatus === 'SHORTLISTED');
    });
  });
}

loadMatches() {
  if (!this.r) return;
  this.matchLoading = true;
  const q = [this.r.jobDescription.title, this.r.jobDescription.technicalSkills, this.r.jobDescription.specialty].filter(Boolean).join(' ');

  this.cvs.searchSimilar(q, 0).subscribe({
    next: similar => {
      this.matches = similar.content.filter(s => s.cv.recruitmentRequestId === this.r!.id);
      this.matchLoaded = true;
      this.matchLoading = false;
    },
    error: () => { this.matchLoaded = true; this.matchLoading = false; }
  });
}

  shortlist(m: CvSimilarityResult) {
    this.cvs.decide(m.cv.id, SelectionStatus.SHORTLISTED).subscribe(cv => m.cv.selectionStatus = cv.selectionStatus);
  }

  chg(s: string) { if (this.r) this.rs.updateStatus(this.r.id, s as RequestStatus).subscribe(r => this.r = r); }
  pub() { if (this.r) this.rs.publish(this.r.id).subscribe(r => this.r = r); }
  scCls(s: number) { return s >= .6 ? 'bg-success' : s >= .3 ? 'bg-warning' : 'bg-danger'; }
  scTxt(s: number) { return s >= .6 ? 'text-success' : s >= .3 ? 'text-warning' : 'text-danger'; }
  retain(m: CvSimilarityResult) {
  this.cvs.decide(m.cv.id, SelectionStatus.RETAINED).subscribe(cv => m.cv.selectionStatus = cv.selectionStatus);
}
}
