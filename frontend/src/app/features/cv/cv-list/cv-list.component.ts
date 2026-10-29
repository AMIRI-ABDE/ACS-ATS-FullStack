import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { CvService } from '@core/services/cv.service';
import { CvResponse, CvSimilarityResult, Page } from '@core/models/api.models';
import { Specialty, CvProcessingStatus, SelectionStatus } from '@core/models/enums';
import { StatusBadgeComponent } from '@shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-cv-list', standalone: true, imports: [CommonModule, FormsModule, RouterLink, StatusBadgeComponent],
  template: `
    <div class="d-flex align-items-center justify-content-between mb-4">
      <div><h4 class="fw-bold mb-1">Curriculum vitae</h4><p class="text-muted small mb-0">{{ total }} CV au total</p></div>
    </div>

    <!-- Search bar + filters -->
    <div class="card border-0 shadow-sm rounded-3 mb-3"><div class="card-body py-3 px-3">
      <div class="row g-2 align-items-center">
        <div class="col"><div class="input-group input-group-sm">
          <span class="input-group-text bg-white"><i class="bi bi-search"></i></span>
          <input type="text" class="form-control" [(ngModel)]="query" placeholder="Recherche libre (TF-IDF)…" (keydown.enter)="searchSimilar()">
          @if (query) { <button class="btn btn-outline-secondary" (click)="query='';loadFiltered()"><i class="bi bi-x"></i></button> }
          <button class="btn btn-primary" (click)="searchSimilar()" [disabled]="!query.trim()">Rechercher</button>
        </div></div>
      </div>
      <div class="row g-2 mt-1">
        <div class="col-auto"><select class="form-select form-select-sm" [(ngModel)]="f.specialty" (change)="loadFiltered()"><option [ngValue]="undefined">Toutes spécialités</option>@for(s of specs;track s){<option [value]="s">{{s}}</option>}</select></div>
        <div class="col-auto"><select class="form-select form-select-sm" [(ngModel)]="f.processingStatus" (change)="loadFiltered()"><option [ngValue]="undefined">Tous statuts</option>@for(s of procSt;track s){<option [value]="s">{{s}}</option>}</select></div>
        <div class="col-auto"><select class="form-select form-select-sm" [(ngModel)]="f.selectionStatus" (change)="loadFiltered()"><option [ngValue]="undefined">Toute décision</option>@for(s of selSt;track s){<option [value]="s">{{s}}</option>}</select></div>
        <div class="d-flex gap-2 flex-wrap">
  @for (d of depts; track d) {
    <div class="form-check form-check-inline">
      <input class="form-check-input" type="radio" [id]="'dept-'+d" name="dept" [value]="d" [(ngModel)]="f.department" (change)="loadFiltered()">
      <label class="form-check-label small" [for]="'dept-'+d">{{d}}</label>
    </div>
  }
 </div>
      </div>
    </div></div>

    <!-- Results table -->
    <div class="card border-0 shadow-sm rounded-3"><div class="table-responsive">
      <table class="table table-hover align-middle mb-0">
        <thead class="bg-light"><tr>
          @if (mode==='similar') { <th class="small fw-semibold text-muted ps-3">Score</th> }
          <th class="small fw-semibold text-muted" [class.ps-3]="mode!=='similar'">Candidat</th>
          <th class="small fw-semibold text-muted">Spécialité</th><th class="small fw-semibold text-muted">Séniorité</th>
          <th class="small fw-semibold text-muted">Département</th><th class="small fw-semibold text-muted">Statut</th>
          <th class="small fw-semibold text-muted">Décision</th><th class="small fw-semibold text-muted">Reçu le</th>
          <th class="small fw-semibold text-muted">Source</th>
        </tr></thead>
        <tbody>
          @for (row of rows; track row.cv.id) {
            <tr [routerLink]="['/cvs',row.cv.id]" style="cursor:pointer">
              @if (mode==='similar') { <td class="ps-3"><div class="d-flex align-items-center gap-2"><div class="progress" style="height:6px;width:60px"><div class="progress-bar bg-success" [style.width.%]="row.score*100"></div></div><span class="small fw-medium">{{(row.score*100)|number:'1.0-0'}}%</span></div></td> }
              <td [class.ps-3]="mode!=='similar'"><div class="fw-medium">{{row.cv.candidateName??'Sans nom'}}</div><div class="text-muted small">{{row.cv.originalFileName}}</div></td>
              <td class="small">{{row.cv.candidateSpecialty??'—'}}</td>
              <td class="small">{{row.cv.candidateSeniority??'—'}}</td>
              <td class="small">{{row.cv.department}}</td>
              <td><app-status-badge [status]="row.cv.processingStatus"/></td>
              <td><app-status-badge [status]="row.cv.selectionStatus"/></td>
              <td class="small text-muted">{{row.cv.receptionDate|date:'dd/MM/yyyy'}}</td>
              <td class="small">
  @if (row.cv.source === 'EMAIL') { <span><i class="bi bi-envelope me-1"></i>Email</span> }
  @else if (row.cv.recruitmentRequestTitle) { <span><i class="bi bi-briefcase me-1"></i>{{ row.cv.recruitmentRequestTitle }}</span> }
  @else { <span><i class="bi bi-globe me-1"></i>Portail</span> }
</td>
            </tr>
          } @empty { <tr><td [attr.colspan]="mode==='similar'?8:7" class="text-center text-muted py-5">Aucun CV trouvé</td></tr> }
        </tbody>
      </table>
    </div></div>`
})
export class CvListComponent implements OnInit {
  rows: { cv: CvResponse; score: number }[] = [];
  total = 0; mode: 'filter' | 'similar' = 'filter';
  query = ''; f: any = {};
  specs = Object.values(Specialty); procSt = Object.values(CvProcessingStatus); selSt = Object.values(SelectionStatus);

  constructor(private cs: CvService) {}
  ngOnInit() { this.loadFiltered(); }

  loadFiltered() {
    this.mode = 'filter';
    this.cs.search(this.f).subscribe(p => {
      this.rows = p.content.map(cv => ({ cv, score: 1 }));
      this.total = p.totalElements;
    });
  }

  searchSimilar() {
    if (!this.query.trim()) { this.loadFiltered(); return; }
    this.mode = 'similar';
    this.cs.searchSimilar(this.query).subscribe(p => {
      this.rows = p.content;
      this.total = p.totalElements;
    });
  }
  depts = ['Cloud', 'Data', 'Développement', 'Réseaux', 'Ressources Humaines'];
}
