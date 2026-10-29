import{Component,EventEmitter,Output}from'@angular/core';import{CommonModule}from'@angular/common';
@Component({selector:'app-file-upload',standalone:true,imports:[CommonModule],
  template:`<div class="drop-zone text-center p-5" [class.drag-over]="drag" (dragover)="$event.preventDefault();drag=true" (dragleave)="drag=false" (drop)="onDrop($event)" (click)="fi.click()" style="cursor:pointer">
    <i class="bi bi-cloud-arrow-up fs-1 text-primary mb-2 d-block"></i>
    @if(file){<p class="mb-1 fw-medium">{{file.name}}</p><p class="small text-muted mb-0">{{(file.size/1024)|number:'1.0-0'}} Ko</p>}
    @else{<p class="mb-1">Glissez un fichier ici ou <span class="text-primary fw-medium">parcourir</span></p><p class="small text-muted mb-0">PDF ou Word, 10 Mo max</p>}
    </div><input #fi type="file" accept=".pdf,.docx,.doc" class="d-none" (change)="onSel($event)">`})
export class FileUploadComponent{
  @Output() fileSelected=new EventEmitter<File>();file:File|null=null;drag=false;
  onDrop(e:DragEvent){e.preventDefault();this.drag=false;const f=e.dataTransfer?.files[0];if(f)this.pick(f);}
  onSel(e:Event){const f=(e.target as HTMLInputElement).files?.[0];if(f)this.pick(f);}
  private pick(f:File){this.file=f;this.fileSelected.emit(f);}
}
