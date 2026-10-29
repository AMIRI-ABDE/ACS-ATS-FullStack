import{Component}from'@angular/core';import{CommonModule}from'@angular/common';import{FormsModule}from'@angular/forms';import{Router,RouterLink}from'@angular/router';
import{RecruitmentRequestService}from'@core/services/recruitment-request.service';import{RecruitmentRequestDto}from'@core/models/api.models';import{ContractType,Priority,SeniorityLevel,Specialty}from'@core/models/enums';import{AuthService}from'@core/auth/auth.service';
@Component({selector:'app-request-create',standalone:true,imports:[CommonModule,FormsModule,RouterLink],
  template:`<div class="d-flex align-items-center gap-2 mb-4"><a routerLink="/requests" class="btn btn-link text-muted p-0"><i class="bi bi-arrow-left"></i></a><h4 class="fw-bold mb-0">Nouveau poste</h4></div>
    <div class="card border-0 shadow-sm rounded-3"><div class="card-body p-4"><h6 class="fw-semibold mb-3">Fiche de poste</h6>
      <div class="row g-3">
        <div class="col-sm-8"><label class="form-label small fw-medium">Intitulé *</label><input class="form-control" [(ngModel)]="jd.title"></div>
        <div class="col-sm-4"><label class="form-label small fw-medium">Postes *</label><input type="number" class="form-control" [(ngModel)]="jd.numberOfPositions" min="1"></div>
        <div class="col-sm-4"><label class="form-label small fw-medium">Contrat *</label><select class="form-select" [(ngModel)]="jd.contractType">@for(c of cts;track c){<option [value]="c">{{c}}</option>}</select></div>
        <div class="col-sm-4"><label class="form-label small fw-medium">Spécialité *</label><select class="form-select" [(ngModel)]="jd.specialty">@for(s of sps;track s){<option [value]="s">{{s}}</option>}</select></div>
        <div class="col-sm-4"><label class="form-label small fw-medium">Séniorité *</label><select class="form-select" [(ngModel)]="jd.seniorityLevel">@for(s of sns;track s){<option [value]="s">{{s}}</option>}</select></div>
        <div class="col-sm-4"><label class="form-label small fw-medium">Exp. min (ans)</label><input type="number" class="form-control" [(ngModel)]="jd.minYearsExperience" min="0"></div>
        <div class="col-sm-4"><label class="form-label small fw-medium">Priorité *</label><select class="form-select" [(ngModel)]="priority">@for(p of prs;track p){<option [value]="p">{{p}}</option>}</select></div>
        <div class="col-sm-4"><label class="form-label small fw-medium">Échéance *</label><input type="date" class="form-control" [(ngModel)]="deadline"></div>
        <div class="col-12"><label class="form-label small fw-medium">Département *</label><select class="form-select" [(ngModel)]="dept"><option value="">—</option><option value="Cloud">Cloud</option><option value="Data">Data</option><option value="Développement">Développement</option><option value="Réseaux">Réseaux</option><option value="Ressources Humaines">RH</option></select></div>
        <div class="col-12"><label class="form-label small fw-medium">Compétences techniques</label><input class="form-control" [(ngModel)]="jd.technicalSkills"></div>
        <div class="col-12"><label class="form-label small fw-medium">Compétences transversales</label><input class="form-control" [(ngModel)]="jd.softSkills"></div>
        <div class="col-12"><label class="form-label small fw-medium">Description</label><textarea class="form-control" rows="3" [(ngModel)]="jd.description"></textarea></div>
      </div>
      @if(error){<div class="alert alert-danger py-2 small mt-3">{{error}}</div>}
      <button class="btn btn-primary mt-4" (click)="submit()" [disabled]="loading||!jd.title||!deadline||!dept">@if(loading){<span class="spinner-border spinner-border-sm me-2"></span>}<i class="bi bi-check-lg me-1"></i>Soumettre</button>
    </div></div>`})
export class RequestCreateComponent{
  jd:any={numberOfPositions:1,contractType:'CDI',minYearsExperience:0,seniorityLevel:'JUNIOR',specialty:'CLOUD'};
  priority='MEDIUM';deadline='';dept='';loading=false;error='';
  cts=Object.values(ContractType);sps=Object.values(Specialty);sns=Object.values(SeniorityLevel);prs=Object.values(Priority);
  constructor(private rs:RecruitmentRequestService,private router:Router,private auth:AuthService){this.dept=auth.currentUser()?.department??'';}
  submit(){this.loading=true;this.error='';const dto:RecruitmentRequestDto={jobDescription:this.jd,deadline:this.deadline,priority:this.priority as Priority,department:this.dept};
    this.rs.create(dto).subscribe({next:()=>this.router.navigate(['/requests']),error:e=>{this.error=e.error?.message??'Erreur.';this.loading=false;}});}
}
