import { provideHttpClient } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Auth } from '../auth/auth';
import { Startseite } from './startseite';

describe('Startseite', () => {
  let fixture: ComponentFixture<Startseite>;
  let auth: Auth;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Startseite],
      providers: [provideHttpClient(), provideRouter([])],
    }).compileComponents();

    auth = TestBed.inject(Auth);
    auth.benutzer.set({
      benutzername: 'manager',
      authorities: ['EINLASSKONTROLLE', 'FILMVORFUEHRUNG'],
    });
    fixture = TestBed.createComponent(Startseite);
    fixture.detectChanges();
  });

  it('zeigt Buttons zu den berechtigten Bereichen', () => {
    const links = fixture.nativeElement.querySelectorAll(
      '.startseite-links a',
    ) as NodeListOf<HTMLAnchorElement>;

    expect(links.length).toBe(2);
    expect(links[0].textContent).toContain('Einlasskontrolle');
    expect(links[1].textContent).toContain('Filmvorführungen verwalten');
  });

  it('zeigt keinen Button für einen nicht berechtigten Bereich', () => {
    auth.benutzer.set({
      benutzername: 'sabine',
      authorities: ['EINLASSKONTROLLE'],
    });
    fixture.detectChanges();

    const links = fixture.nativeElement.querySelectorAll(
      '.startseite-links a',
    ) as NodeListOf<HTMLAnchorElement>;

    expect(links.length).toBe(1);
    expect(links[0].getAttribute('href')).toBe('/scanner');
  });
});
