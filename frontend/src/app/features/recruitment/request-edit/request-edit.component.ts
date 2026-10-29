import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { RecruitmentRequestService } from '@core/services/recruitment-request.service';
import { RecruitmentRequestResponse, RecruitmentRequestDto } from '@core/models/api.models';
import { ContractType, Priority, SeniorityLevel, Specialty } from '@core/models/enums';

@Component({
  selector: 'app-request-edit',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    @if (loaded) {
      <div class="d-flex align-items-center gap-2 mb-4">
        <a [routerLink]="['/requests', id]" class="btn btn-link text-muted p-0"><i class="bi bi-arrow-left"></i></a>
        <h4 class="fw-bold mb-0">Modifier l'offre</h4>
      </div>
      <div class="card border-0 shadow-sm rounded-3"><div class="card-body p-4">
        <h6 class="fw-semibold mb-3">Fiche de poste</h6>
        <div class="row g-3">
          <div class="col-sm-8"><label class="form-label small fw-medium">Intitule *</label><input class="form-control" [(ngModel)]="jd.title"></div>
          <div class="col-sm-4"><label class="form-label small fw-medium">Postes *</label><input type="number" class="form-control" [(ngModel)]="jd.numberOfPositions" min="1"></div>
          <div class="col-sm-4"><label class="form-label small fw-medium">Contrat *</label><select class="form-select" [(ngModel)]="jd.contractType">@for(c of cts;track c){<option [value]="c">{{c}}</option>}</select></div>
          <div class="col-sm-4"><label class="form-label small fw-medium">Specialite *</label><select class="form-select" [(ngModel)]="jd.specialty">@for(s of sps;track s){<option [value]="s">{{s}}</option>}</select></div>
          <div class="col-sm-4"><label class="form-label small fw-medium">Seniorite *</label><select class="form-select" [(ngModel)]="jd.seniorityLevel">@for(s of sns;track s){<option [value]="s">{{s}}</option>}</select></div>
          <div class="col-sm-4"><label class="form-label small fw-medium">Exp. min (ans)</label><input type="number" class="form-control" [(ngModel)]="jd.minYearsExperience" min="0"></div>
          <div class="col-sm-4"><label class="form-label small fw-medium">Priorite *</label><select class="form-select" [(ngModel)]="priority">@for(p of prs;track p){<option [value]="p">{{p}}</option>}</select></div>
          <div class="col-sm-4"><label class="form-label small fw-medium">Echeance *</label><input type="date" class="form-control" [(ngModel)]="deadline"></div>
          <div class="col-12"><label class="form-label small fw-medium">Departement *</label>
            <select class="form-select" [(ngModel)]="dept"><option value="Cloud">Cloud</option><option value="Data">Data</option><option value="Développement">Développement</option><option value="Réseaux">Réseaux</option><option value="Ressources Humaines">RH</option></select>
          </div>
          <div class="col-12"><label class="form-label small fw-medium">Competences techniques</label><input class="form-control" [(ngModel)]="jd.technicalSkills"></div>
          <div class="col-12"><label class="form-label small fw-medium">Competences transversales</label><input class="form-control" [(ngModel)]="jd.softSkills"></div>
          <div class="col-12"><label class="form-label small fw-medium">Description</label><textarea class="form-control" rows="3" [(ngModel)]="jd.description"></textarea></div>
        </div>
        @if (error) { <div class="alert alert-danger py-2 small mt-3">{{ error }}</div> }
        <div class="mt-4 d-flex gap-2">
          <button class="btn btn-primary" (click)="save()" [disabled]="loading">
            @if (loading) { <span class="spinner-border spinner-border-sm me-2"></span> }
            <i class="bi bi-check-lg me-1"></i>Enregistrer
          </button>
          <a [routerLink]="['/requests', id]" class="btn btn-outline-secondary">Annuler</a>
        </div>
      </div></div>
    } @else { <div class="text-center py-5"><span class="spinner-border text-primary"></span></div> }
  `
})
export class RequestEditComponent implements OnInit {
  id = 0;
  jd: any = {};
  priority = '';
  deadline = '';
  dept = '';
  loading = false;
  error = '';
  loaded = false;
  cts = Object.values(ContractType);
  sps = Object.values(Specialty);
  sns = Object.values(SeniorityLevel);
  prs = Object.values(Priority);

  constructor(
    private route: ActivatedRoute,
    private rs: RecruitmentRequestService,
    private router: Router
  ) {}

  ngOnInit() {
    this.id = +this.route.snapshot.paramMap.get('id')!;
    this.rs.findById(this.id).subscribe(r => {
      this.jd = {
        title: r.jobDescription.title,
        contractType: r.jobDescription.contractType,
        specialty: r.jobDescription.specialty,
        seniorityLevel: r.jobDescription.seniorityLevel,
        minYearsExperience: r.jobDescription.minYearsExperience,
        technicalSkills: r.jobDescription.technicalSkills,
        softSkills: r.jobDescription.softSkills,
        numberOfPositions: r.jobDescription.numberOfPositions,
        description: r.jobDescription.description
      };
      this.priority = r.priority;
      this.deadline = r.deadline;
      this.dept = r.department;
      this.loaded = true;
    });
  }

  save() {
    this.loading = true;
    this.error = '';
    const dto: RecruitmentRequestDto = {
      jobDescription: this.jd,
      deadline: this.deadline,
      priority: this.priority as Priority,
      department: this.dept
    };
    this.rs.update(this.id, dto).subscribe({
      next: () => this.router.navigate(['/requests', this.id]),
      error: e => { this.error = e.error?.message ?? 'Erreur.'; this.loading = false; }
    });
  }
}