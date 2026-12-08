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

  // Fragt gültige Session vom Backend ab und prüft aus den Rückgabedaten, ob die Berechtigung vorhanden ist.
  return auth.sessionLaden().pipe(
    map((benutzer) =>
      benutzer.authorities.includes(berechtigung)
        ? true
        : router.createUrlTree(['/']),
    ),
    catchError(() => of(router.createUrlTree(['/']))),
  );
};
