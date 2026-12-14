import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of } from 'rxjs';
import { Auth } from './auth';

// Reiner Komfort für die Navigation, keine Sicherheitsgrenze: geschützte Daten sichert das Backend ab.
export const berechtigungsGuard: CanActivateFn = (route) => {
  const auth = inject(Auth);
  const router = inject(Router);
  // Die benötigte Berechtigung wird als Metadatum in app.routes.ts an der Route hinterlegt.
  const berechtigung = route.data['berechtigung'] as string;

  const zugriffErlauben = () =>
    auth.hatBerechtigung(berechtigung)
      ? true
      : router.createUrlTree(['/zugriff-verweigert']);

  if (auth.benutzer() !== null) {
    return zugriffErlauben();
  }

  // Nach einem Reload ist das Signal leer; dann wird die noch aktive Backend-Session einmal geladen.
  return auth.sessionLaden().pipe(
    map(zugriffErlauben),
    catchError(() => of(router.createUrlTree(['/']))),
  );
};
