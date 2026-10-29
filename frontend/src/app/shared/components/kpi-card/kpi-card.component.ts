import{Component,Input}from'@angular/core';
@Component({selector:'app-kpi-card',standalone:true,
  template:`<div class="card border-0 shadow-sm rounded-3 h-100 kpi-card"><div class="card-body p-4 text-center"><div class="mb-2"><i class="bi" [class]="icon" [style.color]="color" style="font-size:1.75rem"></i></div><div class="fs-2 fw-bold mb-1" [style.color]="color">{{value}}</div><div class="small text-muted">{{label}}</div></div></div>`})
export class KpiCardComponent{@Input() icon='bi-bar-chart';@Input() value:number|string=0;@Input() label='';@Input() color='#4B3F9E';}
