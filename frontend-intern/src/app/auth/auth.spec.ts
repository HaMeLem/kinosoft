import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { Auth } from './auth';
import { BenutzerSession } from './benutzerSession';

describe('Auth', () => {
  let auth: Auth;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });

    auth = TestBed.inject(Auth);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('holt ein CSRF-Cookie und meldet anschließend an', () => {
    let response: BenutzerSession | undefined;

    auth.anmelden('sabine', 'pass').subscribe((benutzer) => (response = benutzer));

    const csrf = http.expectOne('/api/intern/auth/csrf');
    expect(csrf.request.withCredentials).toBeTrue();
    csrf.flush({ token: 'csrf-token' });

    const login = http.expectOne('/api/intern/auth/login');
    expect(login.request.method).toBe('POST');
    expect(login.request.body).toEqual({ benutzername: 'sabine', passwort: 'pass' });
    expect(login.request.withCredentials).toBeTrue();

    const benutzer = { benutzername: 'sabine', authorities: ['EINLASSKONTROLLE'] };
    login.flush(benutzer);

    expect(response).toEqual(benutzer);
    expect(auth.benutzer()).toEqual(benutzer);
  });

  it('lädt eine bestehende Session', () => {
    let response: BenutzerSession | undefined;

    auth.sessionLaden().subscribe((benutzer) => (response = benutzer));

    const request = http.expectOne('/api/intern/auth/session');
    expect(request.request.withCredentials).toBeTrue();
    request.flush({ benutzername: 'manager', authorities: ['WOCHENPLANUNG'] });

    expect(response?.benutzername).toBe('manager');
    expect(auth.hatBerechtigung('WOCHENPLANUNG')).toBeTrue();
  });

  it('liefert nur Bereiche, für die der Benutzer berechtigt ist', () => {
    auth.benutzer.set({
      benutzername: 'sabine',
      authorities: ['EINLASSKONTROLLE'],
    });

    expect(auth.berechtigteBereiche()).toEqual([
      {
        titel: 'Einlasskontrolle',
        route: '/scanner',
        berechtigung: 'EINLASSKONTROLLE',
      },
    ]);
    expect(auth.startziel()).toBe('/scanner');
  });

  it('führt Benutzer mit mehreren verfügbaren Bereichen zur Startseite', () => {
    auth.benutzer.set({
      benutzername: 'manager',
      authorities: ['EINLASSKONTROLLE', 'FILMVORFUEHRUNG', 'WOCHENPLANUNG'],
    });

    const bereiche = auth.berechtigteBereiche();

    expect(bereiche.length).toBe(3);
    expect(bereiche.map((bereich) => bereich.route)).toContain('/wochenplanung');
    expect(auth.startziel()).toBe('/startseite');
  });

  it('meldet ab und entfernt den lokalen Session-Benutzer', () => {
    auth.benutzer.set({ benutzername: 'sabine', authorities: ['EINLASSKONTROLLE'] });
    auth.abmelden().subscribe();

    const request = http.expectOne('/api/intern/auth/logout');
    expect(request.request.method).toBe('POST');
    request.flush(null);

    expect(auth.benutzer()).toBeNull();
  });
});
