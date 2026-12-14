import { Routes } from '@angular/router';
import { Conversor } from './components/conversor/conversor';
import { Directivas } from './components/directivas/directivas';
import { Home } from './components/home/home';

export const routes: Routes = [
  {path:'', redirectTo:'home', pathMatch:'full'},
  {path:'home', component:Home},
  {path:'conversor', component:Conversor},
  {path:'directivas', component:Directivas},
  {path:'**', redirectTo:'home'}

];
