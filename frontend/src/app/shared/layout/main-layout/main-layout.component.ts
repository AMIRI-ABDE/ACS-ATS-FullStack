import{Component}from'@angular/core';import{RouterOutlet}from'@angular/router';
import{HeaderComponent}from'../header/header.component';import{SidebarComponent}from'../sidebar/sidebar.component';
@Component({selector:'app-main-layout',standalone:true,imports:[RouterOutlet,HeaderComponent,SidebarComponent],
  template:`<app-header/><div class="d-flex"><app-sidebar/><main class="flex-grow-1 overflow-auto" style="min-height:calc(100vh - 60px)"><div class="page-container"><router-outlet/></div></main></div>`})
export class MainLayoutComponent{}
