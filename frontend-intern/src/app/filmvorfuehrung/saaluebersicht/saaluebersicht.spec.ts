import { registerLocaleData } from '@angular/common';
import localeDe from '@angular/common/locales/de';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { of, Subject } from 'rxjs';
import { Saaluebersicht } from './saaluebersicht';
import { FilmvorfuehrungDto } from '../dtos/filmvorfuehrungDto';
import { FilmvorfuehrungService } from '../services/filmvorfuehrungService';

registerLocaleData(localeDe);

describe('Saaluebersicht', () => {
  let component: Saaluebersicht;
  let fixture: ComponentFixture<Saaluebersicht>;
  let filmvorfuehrungService: jasmine.SpyObj<FilmvorfuehrungService>;

  beforeEach(async () => {
    filmvorfuehrungService = jasmine.createSpyObj<FilmvorfuehrungService>(
      'FilmvorfuehrungService',
      ['holeBetriebstag', 'starteFilmvorfuehrung', 'unterbrecheFilmvorfuehrung',
  'setzeFilmvorfuehrungFort',]
    );
    filmvorfuehrungService.holeBetriebstag.and.returnValue(of({
      oeffnet: '2026-11-18T08:00:00',
      schliesst: '2026-11-19T03:00:00',
      filmvorfuehrungen: [],
    }));

    await TestBed.configureTestingModule({
      imports: [Saaluebersicht],
      providers: [
        provideHttpClient(),
        provideRouter([]),
        { provide: FilmvorfuehrungService, useValue: filmvorfuehrungService },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(Saaluebersicht);
    component = fixture.componentInstance;

   // Feste Testzeit, damit der Test unabhängig von der echten Uhrzeit ist.
    component.jetzt.set(new Date(2026, 10, 18, 14, 30));

    fixture.detectChanges();

  });

  it('soll die Saaluebersicht erstellen', () => {
    expect(component).toBeTruthy();
  });

  it('soll beide Kinosaele anzeigen', () => {
    const saele = fixture.nativeElement.querySelectorAll('.saalzeile h2');

    expect(saele.length).toBe(2);
    expect(saele[0].textContent).toContain('Kleiner Saal');
    expect(saele[1].textContent).toContain('Großer Saal');
  });

  it('setzt nach erfolgreichem Start den tatsächlichen Beginn und den Status auf laufend', () => {
    const vorfuehrung: FilmvorfuehrungDto = {
      filmvorfuehrungId: 'filmvorfuehrung-1',
      filmtitel: 'Testfilm',
      filmlaufzeit: 100,
      geplanterBeginn: '2026-11-18T14:00:00',
      geplantesEnde: '2026-11-18T16:00:00',
      tatsaechlicherBeginn: null,
      saal: 'Kleiner Saal',
      status: 'GEPLANT',
      werbelaufzeitMinuten: 15,
      unterbrechungen: {},
    };
    const tatsaechlicherBeginn = '2026-11-18T14:35:00';
    component.filmvorfuehrungen.set([vorfuehrung]);
    filmvorfuehrungService.starteFilmvorfuehrung.and.returnValue(of(tatsaechlicherBeginn));

    component.startButtonGeklickt('Kleiner Saal');
    fixture.detectChanges();

    expect(filmvorfuehrungService.starteFilmvorfuehrung).not.toHaveBeenCalled();
    expect(fixture.nativeElement.querySelector('.start-modal-film').textContent)
      .toContain('Testfilm');
    expect(fixture.nativeElement.querySelector('.start-modal-saal').textContent)
      .toContain('Kleiner Saal');

    fixture.nativeElement.querySelector('.start-abbrechen').click();
    expect(component.vorfuehrungZumStarten()).toBeNull();
    expect(filmvorfuehrungService.starteFilmvorfuehrung).not.toHaveBeenCalled();

    component.startButtonGeklickt('Kleiner Saal');
    fixture.detectChanges();
    fixture.nativeElement.querySelector('.start-bestaetigen').click();
    expect(filmvorfuehrungService.starteFilmvorfuehrung)
      .toHaveBeenCalledOnceWith(vorfuehrung.filmvorfuehrungId);
    expect(component.filmvorfuehrungen()[0]).toEqual({
      ...vorfuehrung,
      status: 'LAUFEND',
      tatsaechlicherBeginn,
    });
    expect(component.vorfuehrungZumStarten()).toBeNull();
  });

  it('aktiviert den Play-Button nur zwischen geplantem Beginn und geplantem Ende', () => {
    const vorfuehrung: FilmvorfuehrungDto = {
      filmvorfuehrungId: 'filmvorfuehrung-zeitfenster',
      filmtitel: 'Testfilm',
      filmlaufzeit: 100,
      geplanterBeginn: '2026-11-18T14:00:00',
      geplantesEnde: '2026-11-18T16:00:00',
      tatsaechlicherBeginn: null,
      saal: 'Kleiner Saal',
      status: 'GEPLANT',
      werbelaufzeitMinuten: 15,
      unterbrechungen: {},
    };
    const playButton: HTMLButtonElement =
      fixture.nativeElement.querySelector('.saal-starten');

    component.filmvorfuehrungen.set([vorfuehrung]);

    component.jetzt.set(new Date(2026, 10, 18, 14, 0));
    fixture.detectChanges();
    expect(playButton.disabled).toBeTrue();

    component.jetzt.set(new Date(2026, 10, 18, 14, 0, 0, 1));
    fixture.detectChanges();
    expect(playButton.disabled).toBeFalse();

    component.jetzt.set(new Date(2026, 10, 18, 16, 0));
    fixture.detectChanges();
    expect(playButton.disabled).toBeTrue();
  });

  it('startet die Vorführung nach Bestätigung auch, wenn das Zeitfenster inzwischen abgelaufen ist', () => {
    const vorfuehrung: FilmvorfuehrungDto = {
      filmvorfuehrungId: 'filmvorfuehrung-abgelaufen',
      filmtitel: 'Testfilm',
      filmlaufzeit: 100,
      geplanterBeginn: '2026-11-18T14:00:00',
      geplantesEnde: '2026-11-18T16:00:00',
      tatsaechlicherBeginn: null,
      saal: 'Kleiner Saal',
      status: 'GEPLANT',
      werbelaufzeitMinuten: 15,
      unterbrechungen: {},
    };
    component.filmvorfuehrungen.set([vorfuehrung]);

    component.startButtonGeklickt('Kleiner Saal');
    component.jetzt.set(new Date(2026, 10, 18, 16, 0));
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.start-bestaetigen').disabled).toBeFalse();
    filmvorfuehrungService.starteFilmvorfuehrung.and.returnValue(of('2026-11-18T16:00:00'));
    component.vorfuehrungJetztStarten();

    expect(filmvorfuehrungService.starteFilmvorfuehrung)
      .toHaveBeenCalledOnceWith(vorfuehrung.filmvorfuehrungId);
    expect(component.vorfuehrungZumStarten()).toBeNull();
  });

  it('verhindert einen zweiten Startaufruf, solange der erste noch läuft', () => {
    const vorfuehrung: FilmvorfuehrungDto = {
      filmvorfuehrungId: 'filmvorfuehrung-in-arbeit',
      filmtitel: 'Testfilm',
      filmlaufzeit: 100,
      geplanterBeginn: '2026-11-18T14:00:00',
      geplantesEnde: '2026-11-18T16:00:00',
      tatsaechlicherBeginn: null,
      saal: 'Kleiner Saal',
      status: 'GEPLANT',
      werbelaufzeitMinuten: 15,
      unterbrechungen: {},
    };
    // Die Testantwort bleibt offen, bis der Test den Request ausdrücklich abschließt.
    const startAntwort = new Subject<string>();
    component.filmvorfuehrungen.set([vorfuehrung]);
    filmvorfuehrungService.starteFilmvorfuehrung.and.returnValue(startAntwort);
    component.startButtonGeklickt('Kleiner Saal');
    fixture.detectChanges();

    component.vorfuehrungJetztStarten();
    fixture.detectChanges();

    const playButton: HTMLButtonElement =
      fixture.nativeElement.querySelector('.saal-starten');
    const bestaetigenButton: HTMLButtonElement =
      fixture.nativeElement.querySelector('.start-bestaetigen');
    expect(playButton.disabled).toBeTrue();
    expect(bestaetigenButton.disabled).toBeFalse();
    expect(component.startendeVorfuehrungen().has(vorfuehrung.filmvorfuehrungId)).toBeTrue();

    component.vorfuehrungJetztStarten();
    expect(filmvorfuehrungService.starteFilmvorfuehrung)
      .toHaveBeenCalledOnceWith(vorfuehrung.filmvorfuehrungId);

    startAntwort.next('2026-11-18T14:35:00');
    startAntwort.complete();
    fixture.detectChanges();

    expect(component.startendeVorfuehrungen().has(vorfuehrung.filmvorfuehrungId)).toBeFalse();
    expect(component.vorfuehrungZumStarten()).toBeNull();
  });

  it('soll die Zeitachse von 08 bis 03 Uhr am Folgetag anzeigen', () => {
    const uhrzeiten =
      fixture.nativeElement.querySelectorAll('.zeitachse span');

    // 20 Zeitmarkierungen plus die Überschrift "Saal".
    expect(uhrzeiten.length).toBe(21);
    expect(uhrzeiten[1].textContent).toBe('08:00');
    expect(uhrzeiten[20].textContent).toBe('03:00');

    expect(component.anzahlZeitbloecke()).toBe(19);
  });

  it('soll den Ausloggen-Dialog öffnen und schließen', () => {
    component.abmeldungAnzeigen();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.logout-dialog')).not.toBeNull();

    component.abmeldungSchliessen();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.logout-dialog')).toBeNull();
  });

  it('soll die aktuelle Position relativ zur Oeffnungszeit aktualisieren', () => {
    component.jetzt.set(new Date(2026, 10, 18, 14, 30));
    fixture.detectChanges();

    expect(component.uhrzeiten()[0]).toBe('08:00');
    expect(component.endUhrzeit()).toBe('03:00');
    expect(component.jetztPositionPx()).toBe(1140);

    component.jetzt.set(new Date(2026, 10, 18, 15, 0));
    fixture.detectChanges();

    expect(component.jetztPositionPx()).toBe(1220);
  });

  it('soll den Zurueckspringen-Button nur bei Bedarf anzeigen', () => {
    const zeitplan: HTMLElement =
      fixture.nativeElement.querySelector('.zeitplan');

    // Feste sichtbare Breite für den Test.
    Object.defineProperty(zeitplan, 'clientWidth', {
      configurable: true,
      value: 800,
    });

    // Jetzt-Linie ist sichtbar.
    zeitplan.scrollLeft = 640;
    zeitplan.dispatchEvent(new Event('scroll'));
    fixture.detectChanges();

    expect(
      fixture.nativeElement.querySelector('.zur-aktuellen-zeit')
    ).toBeNull();

    // Nach links scrollen: Jetzt-Linie ist nicht mehr sichtbar.
    zeitplan.scrollLeft = 0;
    zeitplan.dispatchEvent(new Event('scroll'));
    fixture.detectChanges();

    const button: HTMLButtonElement | null =
      fixture.nativeElement.querySelector('.zur-aktuellen-zeit');

    expect(button).not.toBeNull();

    // Button anklicken: Zur aktuellen Uhrzeit zurückspringen.
    button?.click();

    // Scroll-Ereignis im Test ausdrücklich auslösen.
    zeitplan.dispatchEvent(new Event('scroll'));
    fixture.detectChanges();

    expect(zeitplan.scrollLeft).toBe(640);

    // Danach soll der Button wieder verschwinden.
    expect(
      fixture.nativeElement.querySelector('.zur-aktuellen-zeit')
    ).toBeNull();
  });

  // - Der Pause-Button lässt sich anklicken.
  // - Das Pop-up erscheint mit dem richtigen Filmtitel.
  // - Vor der Bestätigung wird noch kein Backend-Request ausgelöst.
  it('öffnet beim Klick auf Pause das Bestätigungsfenster', () => {
    const vorfuehrung: FilmvorfuehrungDto = {
      filmvorfuehrungId: 'filmvorfuehrung-1',
      filmtitel: 'Testfilm',
      filmlaufzeit: 100,
      geplanterBeginn: '2026-11-18T14:00:00',
      geplantesEnde: '2026-11-18T16:00:00',
      tatsaechlicherBeginn: '2026-11-18T14:00:00',
      saal: 'Kleiner Saal',
      status: 'LAUFEND',
      werbelaufzeitMinuten: 15,
      unterbrechungen: {},
    };

    component.filmvorfuehrungen.set([vorfuehrung]);
    fixture.detectChanges();

    fixture.nativeElement.querySelector('.saal-pausieren').click();
    fixture.detectChanges();

    expect(component.vorfuehrungZumUnterbrechen()).toEqual(vorfuehrung);
    expect(fixture.nativeElement.querySelector('.start-modal-film').textContent)
      .toContain('Testfilm');
    expect(filmvorfuehrungService.unterbrecheFilmvorfuehrung)
      .not.toHaveBeenCalled();
  });
  
//kein Request vor Bestätigung, keine lokale Fortsetzung vor erfolgreicher Antwort, korrekte Aktualisierung nach Erfolg
  it('setzt die Vorführung erst nach erfolgreicher Bestätigung fort', () => {
    const vorfuehrung: FilmvorfuehrungDto = {
     filmvorfuehrungId: 'film-1',
     filmtitel: 'Testfilm',
     filmlaufzeit: 100,
     geplanterBeginn: '2026-11-18T14:00:00',
     geplantesEnde: '2026-11-18T16:00:00',
     tatsaechlicherBeginn: '2026-11-18T14:00:00',
     saal: 'Kleiner Saal',
     status: 'UNTERBROCHEN',
     werbelaufzeitMinuten: 15,
     unterbrechungen: {
      'pause-1': {
        unterbrechungId: { uuid: 'pause-1' },
        unterbrechungsbeginn: { zeitpunkt: '2026-11-18T14:30:00' },
        unterbrechungsende: null,
      },
    },
    };

    const antwort = new Subject<{
      unterbrechungId: { uuid: string };
      unterbrechungsende: { zeitpunkt: string };
    }>();

    filmvorfuehrungService.setzeFilmvorfuehrungFort.and.returnValue(antwort);
    component.filmvorfuehrungen.set([vorfuehrung]);
    fixture.detectChanges();

    // Play öffnet den Dialog, führt den Request aber noch nicht aus.
    fixture.nativeElement.querySelector('.saal-starten').click();
    fixture.detectChanges();

    expect(filmvorfuehrungService.setzeFilmvorfuehrungFort).not.toHaveBeenCalled();

    // Bestätigung löst den Request aus.
    fixture.nativeElement.querySelector('.start-bestaetigen').click();

    expect(filmvorfuehrungService.setzeFilmvorfuehrungFort)
      .toHaveBeenCalledOnceWith('film-1', 'pause-1');
    expect(component.filmvorfuehrungen()[0].status).toBe('UNTERBROCHEN');

    const ende = { zeitpunkt: '2026-11-18T14:45:00' };
    antwort.next({
     unterbrechungId: { uuid: 'pause-1' },
     unterbrechungsende: ende,
    });
     antwort.complete();
     fixture.detectChanges();

    expect(component.filmvorfuehrungen()[0].status).toBe('LAUFEND');
    expect(component.filmvorfuehrungen()[0].unterbrechungen['pause-1'].unterbrechungsende)
     .toEqual(ende);
    expect(component.vorfuehrungZumFortsetzen()).toBeNull();
  });

 //prüft, dass Fehler angezeigt wird, die Vorführung und ihre offene Pause unverändert bleiben, der Dialog offen bleibt und finalize() die Request-Sperre aufhebt.
  it('lässt die Vorführung bei einem Fortsetzen-Fehler unterbrochen und gibt die Sperre frei', () => {
    const vorfuehrung: FilmvorfuehrungDto = {
     filmvorfuehrungId: 'film-fehler',
     filmtitel: 'Testfilm',
     filmlaufzeit: 100,
     geplanterBeginn: '2026-11-18T14:00:00',
     geplantesEnde: '2026-11-18T16:00:00',
     tatsaechlicherBeginn: '2026-11-18T14:00:00',
     saal: 'Kleiner Saal',
     status: 'UNTERBROCHEN',
     werbelaufzeitMinuten: 15,
     unterbrechungen: {
      'pause-1': {
        unterbrechungId: { uuid: 'pause-1' },
        unterbrechungsbeginn: { zeitpunkt: '2026-11-18T14:30:00' },
        unterbrechungsende: null,
      },
    },
   };

    const antwort = new Subject<{
     unterbrechungId: { uuid: string };
     unterbrechungsende: { zeitpunkt: string };
    }>();

   filmvorfuehrungService.setzeFilmvorfuehrungFort.and.returnValue(antwort);
   component.filmvorfuehrungen.set([vorfuehrung]);
   fixture.detectChanges();

   // Play öffnet den Dialog.
   fixture.nativeElement.querySelector('.saal-starten').click();
   fixture.detectChanges();

   // Bestätigung startet den Request.
   fixture.nativeElement.querySelector('.start-bestaetigen').click();

   expect(component.fortsetzendeVorfuehrungen().has('film-fehler')).toBeTrue();

   // Simuliert eine fehlgeschlagene Backend-Antwort.
   antwort.error(new Error('Backend nicht erreichbar'));
   fixture.detectChanges();

   expect(component.filmvorfuehrungen()[0].status).toBe('UNTERBROCHEN');
   expect(component.filmvorfuehrungen()[0].unterbrechungen['pause-1'].unterbrechungsende)
    .toBeNull();

   expect(component.vorfuehrungZumFortsetzen()).toEqual(vorfuehrung);
   expect(fixture.nativeElement.querySelector('.start-modal')).not.toBeNull();
   expect(fixture.nativeElement.querySelector('.ladefehler').textContent)
    .toContain('Filmvorführung konnte nicht fortgesetzt werden.');

   // finalize() hat die Sperre aufgehoben, ein erneuter Versuch ist möglich.
   expect(component.fortsetzendeVorfuehrungen().has('film-fehler')).toBeFalse();
   expect(fixture.nativeElement.querySelector('.start-bestaetigen').disabled).toBeFalse();
  });
});
