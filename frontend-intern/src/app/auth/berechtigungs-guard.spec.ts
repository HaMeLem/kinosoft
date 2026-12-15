import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree } from '@angular/router';
import { Auth } from './auth';
import { berechtigungsGuard } from './berechtigungs-guard';

describe('berechtigungsGuard', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient()],
    });
  });

  it('leitet angemeldete Benutzer ohne erforderliche Berechtigung zur Verweigerungsseite um', () => {
    TestBed.inject(Auth).benutzer.set({
      benutzername: 'sabine',
      authorities: ['EINLASSKONTROLLE'],
    });
    const route = new ActivatedRouteSnapshot();
    route.data = { berechtigung: 'FILMVORFUEHRUNG' };

    const result = TestBed.runInInjectionContext(() =>
      berechtigungsGuard(
        route,
        { url: '/saaluebersicht' } as RouterStateSnapshot,
      ),
    );

    expect(result).toBeInstanceOf(UrlTree);
    expect((result as UrlTree).toString()).toBe('/zugriff-verweigert');
  });

  it('erlaubt den Zugriff bei vorhandener Berechtigung', () => {
    TestBed.inject(Auth).benutzer.set({
      benutzername: 'sabine',
      authorities: ['EINLASSKONTROLLE'],
    });
    const route = new ActivatedRouteSnapshot();
    route.data = { berechtigung: 'EINLASSKONTROLLE' };

    const result = TestBed.runInInjectionContext(() =>
      berechtigungsGuard(
        route,
        { url: '/scanner' } as RouterStateSnapshot,
      ),
    );

    expect(result).toBeTrue();
  });
});
