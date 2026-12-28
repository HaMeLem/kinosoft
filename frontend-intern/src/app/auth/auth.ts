import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, catchError, switchMap, tap, throwError } from 'rxjs';
import { BenutzerSession } from './benutzerSession';
import { Anwendungsbereich } from './anwendungsbereich';

@Injectable({ providedIn: 'root' })
export class Auth {
  private readonly http = inject(HttpClient);
  private readonly basisUrl = '/api/intern/auth';

  // Zuordnung der unterstützten internen Ansichten zu ihren Berechtigungen.
  // Diese Liste steuert nur Navigation und Anzeige; die API prüft die Rechte serverseitig erneut.
  private readonly bereiche: Anwendungsbereich[] = [
    {
      titel: 'Einlasskontrolle',
      route: '/scanner',
      berechtigung: 'EINLASSKONTROLLE' },
    {
      titel: 'Filmvorführungen verwalten',
      route: '/saaluebersicht',
      berechtigung: 'FILMVORFUEHRUNG',
    },
    {
      titel: 'Wochenplanung',
      route: '/wochenplanung',
      berechtigung: 'WOCHENPLANUNG',
    },
  ];

  // Das Backend hält die Anmeldung in einer Session; Angular speichert kein Authentifizierungs-Token.
  // Der zwischengespeicherte Benutzerzustand vermeidet Session-Abfragen bei jeder Navigation.
  readonly benutzer = signal<BenutzerSession | null>(null);

  anmelden(benutzername: string, passwort: string): Observable<BenutzerSession> {
    // Erst CSRF-Cookie beziehen, dann den zustandsändernden Login-Request senden.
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
    // Nach einem Reload ist das Signal leer, die Browser-Session kann aber noch gültig sein.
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

  // Wichtig zum Filtern von Menüoptionen und Routing.
  berechtigteBereiche(): Anwendungsbereich[] {
    return this.bereiche.filter((bereich) => this.hatBerechtigung(bereich.berechtigung));
  }

  // Bestimmt ob Startseite angezeigt wird oder nicht.
  startziel(): string {
    const bereiche = this.berechtigteBereiche();
    return bereiche.length === 1 ? bereiche[0].route : '/startseite';
  }

  abmelden(): Observable<void> {
    return this.http
      .post<void>(`${this.basisUrl}/logout`, null, { withCredentials: true })
      .pipe(tap(() => this.benutzer.set(null)));
  }
}
