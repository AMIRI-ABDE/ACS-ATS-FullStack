import{Component}from'@angular/core';import{CommonModule}from'@angular/common';import{FormsModule}from'@angular/forms';import{Router,RouterLink}from'@angular/router';import{AuthService}from'@core/auth/auth.service';import{Role}from'@core/models/enums';
@Component({selector:'app-register',standalone:true,imports:[CommonModule,FormsModule,RouterLink],
  template:`<div class="login-wrapper d-flex align-items-center justify-content-center">
    <div class="card border-0 shadow-sm" style="width:100%;max-width:480px"><div class="card-body p-5">
      <div class="text-center mb-4"><img src="assets/logo.png" alt="ACS" height="48" class="mb-3"><h5 class="fw-bold">Créer un compte</h5></div>
      @if(error){<div class="alert alert-danger py-2 small">{{error}}</div>}
      @if(success){<div class="alert alert-success py-2 small">Compte créé. <a routerLink="/login">Se connecter</a></div>}
      <div class="row g-3">
        <div class="col-6"><label class="form-label small fw-medium">Prénom</label><input class="form-control" [(ngModel)]="f.firstName"></div>
        <div class="col-6"><label class="form-label small fw-medium">Nom</label><input class="form-control" [(ngModel)]="f.lastName"></div>
        <div class="col-12"><label class="form-label small fw-medium">Email</label><input type="email" class="form-control" [(ngModel)]="f.email"></div>
        <div class="col-12"><label class="form-label small fw-medium">Mot de passe (min 6 car.)</label><input type="password" class="form-control" [(ngModel)]="f.password"></div>
        <div class="col-6"><label class="form-label small fw-medium">Rôle</label><select class="form-select" [(ngModel)]="f.role">@for(r of roles;track r){<option [value]="r">{{r}}</option>}</select></div>
        <div class="col-6"><label class="form-label small fw-medium">Département</label><select class="form-select" [(ngModel)]="f.department"><option value="Cloud">Cloud</option><option value="Data">Data</option><option value="Développement">Développement</option><option value="Réseaux">Réseaux</option><option value="Ressources Humaines">RH</option></select></div>
      </div>
      <button class="btn btn-primary w-100 mt-4" (click)="register()" [disabled]="loading">Créer</button>
      <div class="text-center mt-3"><a routerLink="/login" class="small text-muted">Déjà un compte ? Se connecter</a></div>
    </div></div></div>`})
export class RegisterComponent{
  f:any={role:'MANAGER',department:'Cloud',password:''};error='';success=false;loading=false;
  roles=Object.values(Role);
  constructor(private auth:AuthService,private router:Router){}
  register(){this.error='';this.loading=true;this.auth.register(this.f).subscribe({next:()=>{this.success=true;this.loading=false;},error:e=>{this.error=e.error?.message??'Erreur.';this.loading=false;}});}
}
