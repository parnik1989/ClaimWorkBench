import { Routes } from '@angular/router';
import { Dashboard } from './dashboard';
import { Details } from './details';

export const routes: Routes = [
  { path: '', component: Dashboard },
  { path: 'claims/:id', component: Details },
  { path: '**', redirectTo: '' }
];
