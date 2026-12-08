import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, catchError, switchMap, tap, throwError } from 'rxjs';

export interface BenutzerSession {
  benutzername: string;
  authorities: string[];
}

@Injectable({ providedIn: 'root' })
export class Auth {
  private readonly http = inject(HttpClient);
  private readonly basisUrl = '/api/intern/auth';

  readonly benutzer = signal<BenutzerSession | null>(null);

  anmelden(benutzername: string, passwort: string): Observable<BenutzerSession> {
    return this.http.get(`${this.basisUrl}/csrf`, { withCredentials: true }).pipe(
      switchMap(() =>
        this.http.post<BenutzerSession>(
          `${this.basisUrl}/login`,
          { benutzername, passwort },
          { withCredentials: true },
        ),
      ),
      tap((benutzer) => this.benutzer.set(benutzer)),
    );
  }

  sessionLaden(): Observable<BenutzerSession> {
    return this.http
      .get<BenutzerSession>(`${this.basisUrl}/session`, { withCredentials: true })
      .pipe(
        tap((benutzer) => this.benutzer.set(benutzer)),
        catchError((fehler: unknown) => {
          this.benutzer.set(null);
          return throwError(() => fehler);
        }),
      );
  }

  hatBerechtigung(berechtigung: string): boolean {
    return this.benutzer()?.authorities.includes(berechtigung) ?? false;
  }

  abmelden(): Observable<void> {
    return this.http
      .post<void>(`${this.basisUrl}/logout`, null, { withCredentials: true })
      .pipe(tap(() => this.benutzer.set(null)));
  }
}
