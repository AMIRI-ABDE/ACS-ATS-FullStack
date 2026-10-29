import{Component}from'@angular/core';import{CommonModule}from'@angular/common';import{FormsModule}from'@angular/forms';import{Router,RouterLink}from'@angular/router';import{AuthService}from'@core/auth/auth.service';
@Component({selector:'app-login',standalone:true,imports:[CommonModule,FormsModule,RouterLink],
  template:`<div class="login-wrapper d-flex align-items-center justify-content-center">
    <div class="card border-0 shadow-sm" style="width:100%;max-width:420px"><div class="card-body p-5">
      <div class="text-center mb-4"><img src="assets/logo.png" alt="ACS" height="56" class="mb-3"><h5 class="fw-bold">Plateforme de recrutement</h5><p class="text-muted small">Connectez-vous pour accéder à votre espace</p></div>
      @if(error){<div class="alert alert-danger py-2 small">{{error}}</div>}
      <div class="mb-3"><label class="form-label small fw-medium">Email</label><input type="email" class="form-control" [(ngModel)]="email"></div>
      <div class="mb-4"><label class="form-label small fw-medium">Mot de passe</label><input type="password" class="form-control" [(ngModel)]="password" (keydown.enter)="login()"></div>
      <button class="btn btn-primary w-100 mb-3" (click)="login()" [disabled]="loading">@if(loading){<span class="spinner-border spinner-border-sm me-2"></span>}Connexion</button>
      <div class="text-center"><a routerLink="/register" class="small text-primary">Créer un compte</a> · <a routerLink="/jobs" class="small text-muted">Voir les offres</a></div>
    </div></div></div>`})
export class LoginComponent{
  email='';password='';error='';loading=false;
  constructor(private auth:AuthService,private router:Router){}
  login(){this.error='';this.loading=true;this.auth.login({email:this.email,password:this.password}).subscribe({next:()=>this.router.navigate(['/dashboard']),error:()=>{this.error='Email ou mot de passe incorrect.';this.loading=false;}});}
}
