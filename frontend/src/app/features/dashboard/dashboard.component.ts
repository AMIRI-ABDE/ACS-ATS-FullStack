import{Component,OnInit}from'@angular/core';import{CommonModule}from'@angular/common';import{RouterLink}from'@angular/router';
import{KpiCardComponent}from'@shared/components/kpi-card/kpi-card.component';import{DashboardService}from'@core/services/dashboard.service';import{DashboardResponse}from'@core/models/api.models';
@Component({selector:'app-dashboard',standalone:true,imports:[CommonModule,RouterLink,KpiCardComponent],
  template:`<h4 class="fw-bold mb-1">Tableau de bord</h4><p class="text-muted small mb-4">Vue d'ensemble de l'activité de recrutement</p>
    @if(d){<div class="row g-3 mb-4">
      <div class="col-6 col-lg-3"><app-kpi-card icon="bi-file-earmark-arrow-down" [value]="d.totalCvReceived" label="CV reçus" color="#4B3F9E"/></div>
      <div class="col-6 col-lg-3"><app-kpi-card icon="bi-check2-circle" [value]="d.cvProcessed" label="CV traités" color="#2DBE9C"/></div>
      <div class="col-6 col-lg-3"><app-kpi-card icon="bi-hourglass-split" [value]="d.cvPending" label="CV en attente" color="#E8734A"/></div>
      <div class="col-6 col-lg-3"><app-kpi-card icon="bi-person-check" [value]="d.candidatesRetained" label="Candidats retenus" color="#2DBE9C"/></div></div>
    <div class="row g-3 mb-4">
      <div class="col-6 col-lg-3"><app-kpi-card icon="bi-clipboard-plus" [value]="d.requestsPending" label="Demandes en attente" color="#4B3F9E"/></div>
      <div class="col-6 col-lg-3"><app-kpi-card icon="bi-arrow-repeat" [value]="d.requestsInProgress" label="En cours" color="#6C63B5"/></div>
      <div class="col-6 col-lg-3"><app-kpi-card icon="bi-clipboard-check" [value]="d.requestsClosed" label="Clôturées" color="#2DBE9C"/></div>
      <div class="col-6 col-lg-3"><app-kpi-card icon="bi-exclamation-triangle" [value]="d.overdueRequests" label="En retard" color="#DC3545"/></div></div>
    <div class="d-flex gap-2"><a routerLink="/cvs" class="btn btn-outline-primary btn-sm"><i class="bi bi-file-earmark-person me-1"></i>Voir les CV</a>
      <a routerLink="/requests" class="btn btn-outline-primary btn-sm"><i class="bi bi-briefcase me-1"></i>Voir les postes</a></div>
    }@else{<div class="text-center py-5"><span class="spinner-border text-primary"></span></div>}`})
export class DashboardComponent implements OnInit{d:DashboardResponse|null=null;constructor(private ds:DashboardService){}ngOnInit(){this.ds.getKpis().subscribe(r=>this.d=r);}}
