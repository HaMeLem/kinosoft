import { Routes } from '@angular/router';
import { Login } from './login/login';
import { Scanner } from './einlasskontrolle/scanner/scanner';
import { Ergebnis } from './einlasskontrolle/ergebnis/ergebnis';
import { Saaluebersicht } from './filmvorfuehrung/saaluebersicht/saaluebersicht';
import { berechtigungsGuard } from './auth/berechtigungs-guard';
import { startseitenGuard } from './auth/startseiten-guard';
import { Startseite } from './startseite/startseite';

export const routes: Routes = [
  { path: '', component: Login },
  { path: 'startseite', component: Startseite, canActivate: [startseitenGuard] },
  { path: 'scanner', component: Scanner, canActivate: [berechtigungsGuard], data: { berechtigung: 'EINLASSKONTROLLE' } },
  { path: 'ergebnis', component: Ergebnis, canActivate: [berechtigungsGuard], data: { berechtigung: 'EINLASSKONTROLLE' } },
  { path: 'saaluebersicht', component: Saaluebersicht, canActivate: [berechtigungsGuard], data: { berechtigung: 'FILMVORFUEHRUNG' } },
];
