import { provideHttpClient } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Auth } from '../../auth/auth';
import { Wochenplangrid } from './wochenplangrid';

describe('Wochenplangrid', () => {
  let fixture: ComponentFixture<Wochenplangrid>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Wochenplangrid],
      providers: [provideHttpClient(), provideRouter([])],
    }).compileComponents();

    TestBed.inject(Auth).benutzer.set({
      benutzername: 'manager',
      authorities: ['EINLASSKONTROLLE', 'FILMVORFUEHRUNG', 'WOCHENPLANUNG'],
    });

    fixture = TestBed.createComponent(Wochenplangrid);
    fixture.detectChanges();
  });

  it('erstellt die Wochenplanung erfolgreich', () => {
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('zeigt den Header an', () => {
    const element = fixture.nativeElement as HTMLElement;

    expect(element.querySelector('app-header')).not.toBeNull();
  });

  it('zeigt alle drei Planungsschritte an', () => {
    const element = fixture.nativeElement as HTMLElement;
    const schritte = element.querySelectorAll('.planungsschritte li');

    expect(schritte.length).toBe(3);
    expect(schritte[0].textContent).toContain('Ausleihen');
    expect(schritte[1].textContent).toContain('Kombinieren');
    expect(schritte[2].textContent).toContain('Planen');
  });

  it('markiert Planen als aktiven Schritt', () => {
    const element = fixture.nativeElement as HTMLElement;
    const aktiverSchritt = element.querySelector(
      '.planungsschritte li.aktiv',
    );

    expect(aktiverSchritt).not.toBeNull();
    expect(aktiverSchritt?.textContent).toContain('Planen');
    expect(aktiverSchritt?.getAttribute('aria-current')).toBe('step');
  });

  it('zeigt die Überschrift und Kalenderwocheninformationen an', () => {
    const element = fixture.nativeElement as HTMLElement;

    expect(element.querySelector('h1')?.textContent).toContain('Wochenplanung');
    expect(element.querySelector('.wocheninfo strong')?.textContent).toMatch(
      /^KW \d+$/,
    );
    expect(element.querySelector('.wocheninfo')?.textContent).toContain('–');
  });

  it('zeigt alle sieben Wochentage an', () => {
    const element = fixture.nativeElement as HTMLElement;
    const tage = element.querySelectorAll('.tag-kopf');

    expect(tage.length).toBe(7);

    const erwarteteTage = [
      'Montag',
      'Dienstag',
      'Mittwoch',
      'Donnerstag',
      'Freitag',
      'Samstag',
      'Sonntag',
    ];

    tage.forEach((tag, index) => {
      expect(tag.textContent).toContain(erwarteteTage[index]);
    });
  });

  it('zeigt zwei Säle pro Wochentag an', () => {
    const element = fixture.nativeElement as HTMLElement;
    const saele = element.querySelectorAll(
      '.wochenplan thead tr:nth-child(2) th',
    );

    expect(saele.length).toBe(14);

    saele.forEach((saal, index) => {
      expect(saal.textContent?.trim()).toBe(
        index % 2 === 0 ? 'Saal 1' : 'Saal 2',
      );
    });
  });

  it('zeigt 19 Zeitzeilen mit jeweils 14 Saalspalten an', () => {
    const element = fixture.nativeElement as HTMLElement;
    const zeilen = element.querySelectorAll('.wochenplan tbody tr');

    expect(zeilen.length).toBe(19);

    zeilen.forEach((zeile) => {
      expect(zeile.querySelectorAll('td').length).toBe(14);
    });
  });

  it('zeigt die Uhrzeiten von 08:00 bis 02:00 an', () => {
    const element = fixture.nativeElement as HTMLElement;
    const zeiten = element.querySelectorAll('.zeitlabel');

    expect(zeiten.length).toBe(19);
    expect(zeiten[0].textContent?.trim()).toBe('08:00');
    expect(zeiten[zeiten.length - 1].textContent?.trim()).toBe('02:00');
  });

  it('stellt das Wochenraster als scrollbar zugänglichen Bereich dar', () => {
    const element = fixture.nativeElement as HTMLElement;
    const scrollbereich = element.querySelector('.wochenplan-scroll');

    expect(scrollbereich).not.toBeNull();
    expect(scrollbereich?.getAttribute('role')).toBe('region');
    expect(scrollbereich?.getAttribute('tabindex')).toBe('0');
  });

  it('öffnet den Logout-Dialog über den Header', () => {
    const element = fixture.nativeElement as HTMLElement;

    expect(element.querySelector('app-logout-dialog')).toBeNull();

    const logoutButton = element.querySelector(
      'app-header .logout-button',
    ) as HTMLButtonElement;

    logoutButton.click();
    fixture.detectChanges();

    expect(element.querySelector('app-logout-dialog')).not.toBeNull();
  });
});
