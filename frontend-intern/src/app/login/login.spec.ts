import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter, Router } from '@angular/router';
import { of } from 'rxjs';
import { Login } from './login';
import { Auth } from '../auth/auth';
import { BenutzerSession } from '../auth/benutzerSession';

describe('Login', () => {
  let component: Login;
  let fixture: ComponentFixture<Login>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Login],
      providers: [provideHttpClient(), provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(Login);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('soll die Login-Seite anzeigen', () => {
    const element = fixture.nativeElement;

    expect(element.querySelector('#username')).not.toBeNull();
    expect(element.querySelector('#password')).not.toBeNull();
    expect(element.querySelector('.login-button')).not.toBeNull();
  });

  it('soll bei leeren Eingaben eine Fehlermeldung anzeigen', () => {
    component.anmelden();
    fixture.detectChanges();

    expect(component.fehlermeldung).toBe(
      'Bitte Benutzername und Passwort eingeben.'
    );

    const fehlermeldung =
      fixture.nativeElement.querySelector('[role="alert"]');

    expect(fehlermeldung?.textContent).toContain(
      'Bitte Benutzername und Passwort eingeben.'
    );
  });

  it('soll ein fehlendes Passwort erkennen', () => {
    component.benutzername = 'mitarbeiter';
    component.passwort = '';

    component.anmelden();

    expect(component.fehlermeldung).toBe(
      'Bitte Benutzername und Passwort eingeben.'
    );
  });

  it('leitet Nutzer mit einer Berechtigung direkt zum passenden Bereich', () => {
    const auth = TestBed.inject(Auth);
    const router = TestBed.inject(Router);
    const benutzer: BenutzerSession = {
      benutzername: 'sabine',
      authorities: ['EINLASSKONTROLLE'],
    };
    auth.benutzer.set(benutzer);
    spyOn(auth, 'anmelden').and.returnValue(of(benutzer));
    const navigation = spyOn(router, 'navigateByUrl');
    component.benutzername = 'sabine';
    component.passwort = 'pass';

    component.anmelden();

    expect(navigation).toHaveBeenCalledWith('/scanner');
  });

  it('leitet Nutzer mit mehreren verfügbaren Bereichen zur Startseite', () => {
    const auth = TestBed.inject(Auth);
    const router = TestBed.inject(Router);
    const benutzer: BenutzerSession = {
      benutzername: 'manager',
      authorities: ['EINLASSKONTROLLE', 'FILMVORFUEHRUNG'],
    };
    auth.benutzer.set(benutzer);
    spyOn(auth, 'anmelden').and.returnValue(of(benutzer));
    const navigation = spyOn(router, 'navigateByUrl');
    component.benutzername = 'manager';
    component.passwort = 'pass';

    component.anmelden();

    expect(navigation).toHaveBeenCalledWith('/startseite');
  });
});
