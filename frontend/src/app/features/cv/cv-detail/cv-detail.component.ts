import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CvService } from '@core/services/cv.service';
import { RecruitmentRequestService } from '@core/services/recruitment-request.service';
import { CvResponse, RecruitmentRequestResponse } from '@core/models/api.models';
import { SelectionStatus, Role } from '@core/models/enums';
import { StatusBadgeComponent } from '@shared/components/status-badge/status-badge.component';
import { AuthService } from '@core/auth/auth.service';

@Component({
  selector: 'app-cv-detail',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, StatusBadgeComponent],
  template: `
    @if (cv) {
      <div class="d-flex align-items-center gap-2 mb-4">
        <a routerLink="/cvs" class="btn btn-link text-muted p-0"><i class="bi bi-arrow-left"></i></a>
        <h4 class="fw-bold mb-0">{{ cv.candidateName ?? 'CV #' + cv.id }}</h4>
        <app-status-badge [status]="cv.processingStatus"/>
        <app-status-badge [status]="cv.selectionStatus"/>
      </div>

      <div class="row g-4">
        <!-- COLONNE GAUCHE -->
        <div class="col-lg-8">

          <!-- Profil candidat -->
          <div class="card border-0 shadow-sm rounded-3 mb-3"><div class="card-body p-4">
            <div class="d-flex align-items-center gap-3 mb-4">
              <div class="rounded-circle bg-primary text-white d-flex align-items-center justify-content-center" style="width:56px;height:56px;font-size:1.2rem">{{ initials }}</div>
              <div>
                <h5 class="fw-bold mb-0">{{ cv.candidateName ?? 'Candidat' }}</h5>
                <div class="text-muted small">{{ cv.department }} · {{ cv.candidateSpecialty ?? 'Non classe' }}</div>
                @if (cv.candidateEmail) { <div class="text-muted small"><i class="bi bi-envelope me-1"></i>{{ cv.candidateEmail }}</div> }
              </div>
            </div>
            <div class="row g-3">
              <div class="col-sm-4"><div class="border rounded-3 p-3 text-center h-100"><div class="small text-muted mb-1">Specialite</div><div class="fw-bold" style="color:#4B3F9E">{{ cv.candidateSpecialty ?? '-' }}</div></div></div>
              <div class="col-sm-4"><div class="border rounded-3 p-3 text-center h-100"><div class="small text-muted mb-1">Seniorite</div><div class="fw-bold" style="color:#2DBE9C">{{ cv.candidateSeniority ?? '-' }}</div></div></div>
              <div class="col-sm-4"><div class="border rounded-3 p-3 text-center h-100"><div class="small text-muted mb-1">Experience</div><div class="fw-bold" style="color:#E8734A">{{ cv.yearsOfExperience != null ? cv.yearsOfExperience + ' ans' : '-' }}</div></div></div>
            </div>
          </div></div>

          <!-- Competences -->
          @if (cv.skills) {
            <div class="card border-0 shadow-sm rounded-3 mb-3"><div class="card-body p-4">
              <h6 class="fw-semibold mb-3"><i class="bi bi-tools me-2 text-primary"></i>Competences extraites</h6>
              <div class="d-flex flex-wrap gap-2">
                @for (s of cv.skills.split(','); track s) {
                  <span class="badge rounded-pill px-3 py-2" style="background:#EEEDF7;color:#4B3F9E;font-size:.8rem">{{ s.trim() }}</span>
                }
              </div>
            </div></div>
          }

          <!-- Adequation avec le poste -->
          @if (linkedRequest) {
            <div class="card border-0 shadow-sm rounded-3 mb-3" style="border-left:4px solid #4B3F9E !important"><div class="card-body p-4">
              <h6 class="fw-semibold mb-3"><i class="bi bi-clipboard-data me-2 text-primary"></i>Adequation avec le poste</h6>
              <div class="small text-muted mb-2">Poste : <a [routerLink]="['/requests',linkedRequest.id]" class="fw-medium text-primary">{{ linkedRequest.jobDescription.title }}</a></div>
              <div class="row g-2">
                <div class="col-sm-4"><div class="small text-muted">Specialite requise</div><div class="small" [class.text-success]="cv.candidateSpecialty === linkedRequest.jobDescription.specialty" [class.text-danger]="cv.candidateSpecialty !== linkedRequest.jobDescription.specialty">{{ linkedRequest.jobDescription.specialty }} {{ cv.candidateSpecialty === linkedRequest.jobDescription.specialty ? '✓' : '✗' }}</div></div>
                <div class="col-sm-4"><div class="small text-muted">Seniorite requise</div><div class="small">{{ linkedRequest.jobDescription.seniorityLevel }} / {{ cv.candidateSeniority ?? '-' }}</div></div>
                <div class="col-sm-4"><div class="small text-muted">Exp. min requise</div><div class="small" [class.text-success]="(cv.yearsOfExperience??0) >= linkedRequest.jobDescription.minYearsExperience" [class.text-danger]="(cv.yearsOfExperience??0) < linkedRequest.jobDescription.minYearsExperience">{{ linkedRequest.jobDescription.minYearsExperience }} ans {{ (cv.yearsOfExperience??0) >= linkedRequest.jobDescription.minYearsExperience ? '✓' : '✗' }}</div></div>
              </div>
            </div></div>
          }

          <!-- Decision -->
          @if (canDecide) {
            <div class="card border-0 shadow-sm rounded-3 mb-3"><div class="card-body p-4">
              <h6 class="fw-semibold mb-3"><i class="bi bi-person-check me-2"></i>Decision</h6>
              @if (cv.selectionMotive) { <div class="alert alert-light py-2 small mb-3"><strong>Motif :</strong> {{ cv.selectionMotive }}</div> }
              <div class="mb-3"><label class="form-label small fw-medium">Motif <span class="text-danger">*</span></label>
                <textarea class="form-control" rows="2" [(ngModel)]="motive" placeholder="Motif de la decision..."></textarea></div>
              @if (err) { <div class="alert alert-danger py-2 small mb-2">{{ err }}</div> }
              <div class="d-flex gap-2 flex-wrap">
                <button class="btn btn-info btn-sm text-white" (click)="decide('SHORTLISTED')"><i class="bi bi-bookmark-check me-1"></i>Preselectionner</button>
                <button class="btn btn-success btn-sm" (click)="decide('RETAINED')"><i class="bi bi-check-lg me-1"></i>Retenir</button>
                <button class="btn btn-outline-danger btn-sm" (click)="decide('REJECTED')"><i class="bi bi-x-lg me-1"></i>Ecarter</button>
              </div>
            </div></div>
          }

          <!-- Email auto-genere apres decision -->
          @if (canDecide && cv.candidateEmail && cv.selectionStatus !== 'PENDING' && emailSubject) {
            <div class="card border-0 shadow-sm rounded-3"><div class="card-body p-4">
              <h6 class="fw-semibold mb-3"><i class="bi bi-envelope me-2"></i>Email a envoyer au candidat</h6>
              <div class="mb-2"><label class="form-label small fw-medium">Destinataire</label><input class="form-control form-control-sm bg-light" [value]="cv.candidateEmail" readonly></div>
              <div class="mb-2"><label class="form-label small fw-medium">Objet</label><input class="form-control form-control-sm" [(ngModel)]="emailSubject"></div>
              <div class="mb-3"><label class="form-label small fw-medium">Corps du message</label><textarea class="form-control" rows="10" [(ngModel)]="emailBody" style="font-size:.85rem;line-height:1.6"></textarea></div>
              <div class="d-flex gap-2">
                <button class="btn btn-primary btn-sm" (click)="copyEmail()"><i class="bi bi-clipboard me-1"></i>Copier</button>
                <a [href]="mailtoLink" class="btn btn-outline-primary btn-sm"><i class="bi bi-send me-1"></i>Ouvrir dans le client mail</a>
                @if (copied) { <span class="small text-success ms-2"><i class="bi bi-check-lg"></i> Copie !</span> }
              </div>
            </div></div>
          }

        </div>

        <!-- COLONNE DROITE -->
        <div class="col-lg-4">
          <!-- Fichier CV -->
          <div class="card border-0 shadow-sm rounded-3 mb-3"><div class="card-body p-4">
            <h6 class="fw-semibold mb-3"><i class="bi bi-file-earmark-pdf me-2 text-danger"></i>Curriculum Vitae</h6>
            <div class="small text-muted mb-1">{{ cv.originalFileName }}</div>
            <div class="small text-muted mb-3">Depose le {{ cv.receptionDate | date:'dd/MM/yyyy a HH:mm' }}</div>
            <button class="btn btn-primary btn-sm w-100 mb-2" (click)="openCv()"><i class="bi bi-eye me-1"></i>Consulter le CV</button>
            <button class="btn btn-outline-primary btn-sm w-100" (click)="downloadCv()"><i class="bi bi-download me-1"></i>Telecharger</button>
          </div></div>

          <!-- Metadonnees -->
          <div class="card border-0 shadow-sm rounded-3 mb-3"><div class="card-body p-4">
            <h6 class="fw-semibold mb-3">Metadonnees</h6>
            <div class="mb-2"><span class="small text-muted">Traitement :</span> <app-status-badge [status]="cv.processingStatus"/></div>
            <div class="mb-2"><span class="small text-muted">Selection :</span> <app-status-badge [status]="cv.selectionStatus"/></div>
            <div class="mb-2"><span class="small text-muted">Source :</span>
              @if (cv.source === 'EMAIL') { <span class="small"><i class="bi bi-envelope me-1 text-warning"></i>Email</span> }
              @else if (cv.source === 'CANDIDATE_PORTAL' || cv.recruitmentRequestTitle) { <span class="small"><i class="bi bi-briefcase me-1 text-primary"></i>Poste : {{ cv.recruitmentRequestTitle ?? 'Portail' }}</span> }
              @else { <span class="small"><i class="bi bi-upload me-1 text-muted"></i>Upload interne (RH)</span> }
            </div>
            @if (cv.recruitmentRequestId) { <div class="mb-2"><span class="small text-muted">Poste lie :</span> <a [routerLink]="['/requests',cv.recruitmentRequestId]" class="small text-primary">#{{ cv.recruitmentRequestId }} {{ cv.recruitmentRequestTitle }}</a></div> }
          </div></div>

          <!-- Autres candidatures -->
          @if (otherApplications.length > 0) {
            <div class="card border-0 shadow-sm rounded-3"><div class="card-body p-4">
              <h6 class="fw-semibold mb-3"><i class="bi bi-collection me-2 text-primary"></i>Autres candidatures ({{ otherApplications.length }})</h6>
              @for (app of otherApplications; track app.id) {
                <div class="d-flex align-items-center justify-content-between mb-2 pb-2 border-bottom">
                  <div>
                    <a [routerLink]="['/cvs', app.id]" class="small text-decoration-none fw-medium">{{ app.recruitmentRequestTitle ?? 'Poste #' + app.recruitmentRequestId }}</a>
                    <div class="text-muted" style="font-size:.7rem">{{ app.receptionDate | date:'dd/MM/yyyy' }}</div>
                  </div>
                  <div class="d-flex gap-1">
                    <app-status-badge [status]="app.processingStatus"/>
                    <app-status-badge [status]="app.selectionStatus"/>
                  </div>
                </div>
              }
            </div></div>
          }
        </div>
      </div>
    } @else { <div class="text-center py-5"><span class="spinner-border text-primary"></span></div> }
  `
})
export class CvDetailComponent implements OnInit {
  cv: CvResponse | null = null;
  linkedRequest: RecruitmentRequestResponse | null = null;
  otherApplications: CvResponse[] = [];
  motive = '';
  err = '';
  emailSubject = '';
  emailBody = '';
  copied = false;

  constructor(
    private route: ActivatedRoute,
    public cvs: CvService,
    private rs: RecruitmentRequestService,
    private auth: AuthService
  ) {}

  get canDecide() { return this.auth.hasRole(Role.RH, Role.ADMIN); }

  get initials() {
    const n = this.cv?.candidateName ?? '?';
    const parts = n.split(' ');
    return parts.length >= 2 ? parts[0][0] + parts[parts.length - 1][0] : n[0];
  }

  get mailtoLink() {
    if (!this.cv) return '';
    return 'mailto:' + this.cv.candidateEmail + '?subject=' + encodeURIComponent(this.emailSubject) + '&body=' + encodeURIComponent(this.emailBody);
  }

  ngOnInit() {
    const id = +this.route.snapshot.paramMap.get('id')!;
    this.cvs.findById(id).subscribe(cv => {
      this.cv = cv;
      if (cv.recruitmentRequestId) {
        this.rs.findById(cv.recruitmentRequestId).subscribe(r => this.linkedRequest = r);
      }
      if (cv.candidateId) {
        this.cvs.search({ page: 0, size: 50 }).subscribe(p => {
          this.otherApplications = p.content.filter(c => c.candidateId === cv.candidateId && c.id !== cv.id);
        });
      }
      // Si le candidat a deja un statut, generer l'email correspondant
      if (cv.selectionStatus === 'SHORTLISTED') this.generateEmail('preselection');
      else if (cv.selectionStatus === 'RETAINED') this.generateEmail('retained');
      else if (cv.selectionStatus === 'REJECTED') this.generateEmail('rejected');
    });
  }

  decide(s: string) {
    this.err = '';
    if (!this.cv) return;
    if (s === 'REJECTED' && !this.motive.trim()) { this.err = 'Motif obligatoire pour un rejet (RGPD).'; return; }
    this.cvs.decide(this.cv.id, s as SelectionStatus, this.motive || undefined).subscribe(cv => {
      this.cv = cv;
      this.motive = '';
      // Generer automatiquement l'email apres la decision
      if (s === 'SHORTLISTED') this.generateEmail('preselection');
      else if (s === 'RETAINED') this.generateEmail('retained');
      else if (s === 'REJECTED') this.generateEmail('rejected');
    });
  }

  generateEmail(type: string) {
    if (!this.cv) return;
    this.copied = false;
    const nom = this.cv.candidateName ?? 'Candidat';
    const poste = this.cv.recruitmentRequestTitle ?? 'le poste';
    const motif = this.cv.selectionMotive ?? 'votre profil ne correspond pas aux criteres recherches pour cette offre';

    if (type === 'preselection') {
      this.emailSubject = 'Votre candidature pour le poste ' + poste + ' — Preselection';
      this.emailBody =
        'Bonjour ' + nom + ',\n\n' +
        'Nous avons le plaisir de vous informer que votre candidature pour le poste de ' + poste + ' au sein d\'Atlas Cloud Services a retenu toute notre attention.\n\n' +
        'Apres examen de votre dossier, votre profil a ete preselectionne pour la suite du processus de recrutement.\n\n' +
        'Prochaines etapes :\n' +
        '- Un entretien technique sera programme dans les prochains jours.\n' +
        '- Vous recevrez une convocation avec les details (date, heure, modalites).\n\n' +
        'En attendant, n\'hesitez pas a nous contacter pour toute question.\n\n' +
        'Cordialement,\n' +
        'Departement Ressources Humaines\n' +
        'Atlas Cloud Services\n' +
        'contact@atlascs.ma';
    } else if (type === 'retained') {
      this.emailSubject = 'Felicitations — Votre candidature pour ' + poste + ' est retenue';
      this.emailBody =
        'Bonjour ' + nom + ',\n\n' +
        'Nous avons le plaisir de vous confirmer que votre candidature pour le poste de ' + poste + ' au sein d\'Atlas Cloud Services est officiellement retenue.\n\n' +
        'Suite aux differentes etapes du processus de recrutement (entretiens, evaluation technique), votre profil a ete valide par notre equipe.\n\n' +
        'Prochaines etapes :\n' +
        '- Notre equipe RH vous contactera pour les formalites administratives.\n' +
        '- Une proposition detaillee vous sera envoyee sous peu.\n' +
        '- La date de debut prevue vous sera communiquee.\n\n' +
        'Nous sommes ravis de vous accueillir dans notre equipe et restons a votre disposition pour toute question.\n\n' +
        'Felicitations et bienvenue !\n\n' +
        'Cordialement,\n' +
        'Departement Ressources Humaines\n' +
        'Atlas Cloud Services\n' +
        'contact@atlascs.ma';
    } else if (type === 'rejected') {
      this.emailSubject = 'Suite a votre candidature pour ' + poste + ' — Atlas Cloud Services';
      this.emailBody =
        'Bonjour ' + nom + ',\n\n' +
        'Nous vous remercions pour l\'interet que vous avez porte a Atlas Cloud Services et pour le temps consacre a votre candidature pour le poste de ' + poste + '.\n\n' +
        'Apres un examen attentif de votre dossier, nous avons le regret de vous informer que votre candidature n\'a pas ete retenue pour les raisons suivantes :\n\n' +
        '   ' + motif + '\n\n' +
        'Cette decision ne remet en aucun cas en question la qualite de votre profil. Nous vous encourageons a consulter regulierement nos offres sur notre portail, car d\'autres opportunites correspondant davantage a votre parcours pourraient se presenter.\n\n' +
        'Nous vous souhaitons plein succes dans vos demarches professionnelles.\n\n' +
        'Cordialement,\n' +
        'Departement Ressources Humaines\n' +
        'Atlas Cloud Services\n' +
        'contact@atlascs.ma';
    }
  }

  copyEmail() {
    const full = 'A : ' + this.cv?.candidateEmail + '\nObjet : ' + this.emailSubject + '\n\n' + this.emailBody;
    navigator.clipboard.writeText(full);
    this.copied = true;
    setTimeout(() => this.copied = false, 3000);
  }

  openCv() {
    if (!this.cv) return;
    this.cvs.download(this.cv.id).subscribe(blob => {
      const pdfBlob = new Blob([blob], { type: 'application/pdf' });
      const url = URL.createObjectURL(pdfBlob);
      window.open(url, '_blank');
    });
  }

  downloadCv() {
    if (!this.cv) return;
    this.cvs.download(this.cv.id).subscribe(blob => {
      const pdfBlob = new Blob([blob], { type: 'application/pdf' });
      const url = URL.createObjectURL(pdfBlob);
      const a = document.createElement('a');
      a.href = url;
      a.download = this.cv!.originalFileName;
      a.click();
      URL.revokeObjectURL(url);
    });
  }
}