import{Component,Input}from'@angular/core';import{CommonModule}from'@angular/common';
const M:Record<string,{c:string;l:string}>={
  RECEIVED:{c:'bg-primary',l:'Reçu'},PROCESSING:{c:'bg-warning text-dark',l:'En traitement'},PROCESSED:{c:'bg-success',l:'Traité'},
  QUEUED_FOR_RETRY:{c:'bg-warning text-dark',l:'En file'},ERROR:{c:'bg-danger',l:'Erreur'},
  PENDING:{c:'bg-secondary',l:'En attente'},FLAGGED:{c:'bg-warning text-dark',l:'Signalé'},
  SHORTLISTED:{c:'bg-info',l:'Présélectionné'},REJECTED:{c:'bg-danger',l:'Écarté'},RETAINED:{c:'bg-success',l:'Retenu'},
  IN_PROGRESS:{c:'bg-info',l:'En cours'},CLOSED:{c:'bg-success',l:'Clôturée'},
  LOW:{c:'bg-secondary',l:'Basse'},MEDIUM:{c:'bg-info',l:'Moyenne'},HIGH:{c:'bg-warning text-dark',l:'Haute'},URGENT:{c:'bg-danger',l:'Urgente'},
  CDI:{c:'bg-primary',l:'CDI'},CDD:{c:'bg-info',l:'CDD'},INTERNSHIP:{c:'bg-success',l:'Stage'},FREELANCE:{c:'bg-warning text-dark',l:'Freelance'},
};
@Component({selector:'app-status-badge',standalone:true,imports:[CommonModule],
  template:`<span class="badge rounded-pill" [ngClass]="g.c">{{g.l}}</span>`})
export class StatusBadgeComponent{@Input() status='';get g(){return M[this.status]??{c:'bg-secondary',l:this.status};}}
