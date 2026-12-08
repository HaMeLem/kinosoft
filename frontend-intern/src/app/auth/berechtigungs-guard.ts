import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of } from 'rxjs';
import { Auth } from './auth';

export const berechtigungsGuard: CanActivateFn = (route) => {
  const auth = inject(Auth);
  const router = inject(Router);
  // Berechtigungen werden als Metdaten der Route gesetzt,
  // sodass diese aus der Route heraus abgefragt werden können.
  const berechtigung = route.data['berechtigung'] as string;

  // Simple Prüfung im Frontend reicht aus, aufgrund Absicherung konkreter Daten über die Endpunkte im Backend.
  const zugriffErlauben = () =>
    auth.hatBerechtigung(berechtigung) ? true : router.createUrlTree(['/']);

  if (auth.benutzer() !== null) {
    return zugriffErlauben();
  }

  return auth.sessionLaden().pipe(
    map(zugriffErlauben),
    catchError(() => of(router.createUrlTree(['/']))),
  );
};
