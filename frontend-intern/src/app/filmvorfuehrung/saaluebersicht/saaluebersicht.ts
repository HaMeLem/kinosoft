import { DatePipe } from '@angular/common';
import { AfterViewInit, Component, DestroyRef, ElementRef, OnDestroy, OnInit, ViewChild, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { Saal } from '../dtos/saal';
import { SaalService } from '../services/saalService';
import { Header } from '../../shared/header/header';
import { LogoutDialog } from '../../shared/logout-dialog/logout-dialog';
import { FilmvorfuehrungDto } from '../dtos/filmvorfuehrungDto';
import { BetriebstagDto, FilmvorfuehrungService } from '../services/filmvorfuehrungService';
import { FilmvorfuehrungKachel } from '../filmvorfuehrung-kachel/filmvorfuehrung-kachel';
import { finalize, map, of, switchMap } from 'rxjs';

@Component({
  selector: 'app-saaluebersicht',
  imports: [DatePipe, Header, LogoutDialog, FilmvorfuehrungKachel],
  templateUrl: './saaluebersicht.html',
  styleUrl: './saaluebersicht.css',
})
export class Saaluebersicht implements AfterViewInit, OnDestroy, OnInit {
  private readonly filmvorfuehrungApi = inject(FilmvorfuehrungService);
  private readonly destroyRef = inject(DestroyRef);

  // Öffnungs- und Schließzeit des geladenen Betriebstags bestimmen
  // die Zeitachse und alle darauf berechneten Positionen.
  readonly betriebstagZeiten = signal<BetriebstagDto | null>(null);
  readonly oeffnungszeit = computed(() => {
    const zeiten = this.betriebstagZeiten();
    return zeiten ? new Date(zeiten.oeffnet) : null;
  });

  readonly schliesszeit = computed(() => {
    const zeiten = this.betriebstagZeiten();
    return zeiten ? new Date(zeiten.schliesst) : null;
  });

  @ViewChild('zeitplan', { static: true })
  private zeitplan?: ElementRef<HTMLElement>;

  readonly abmeldungOffen = signal(false);

  abmeldungAnzeigen(): void {
    this.abmeldungOffen.set(true);
  }

  abmeldungSchliessen(): void {
    this.abmeldungOffen.set(false);
  }

  readonly menueOffen = signal(false);

  // Lädt die Saalliste einmalig als RxJS-Signal für die Schleife im Template.
  readonly saele = toSignal(
    inject(SaalService).holeSaele(),
    { initialValue: [] as Saal[] }
  );

  // Der Startdialog bleibt bis zur Benutzerentscheidung geöffnet.
  // Ladefehler werden an derselben Stelle angezeigt wie andere API-Probleme.
  readonly filmvorfuehrungen = signal<FilmvorfuehrungDto[]>([]);
  readonly ladefehler = signal<string | null>(null);
  readonly ruecksprungAnzeigen = signal(false);
  readonly vorfuehrungZumStarten = signal<FilmvorfuehrungDto | null>(null);
  readonly vorfuehrungZumUnterbrechen = signal<FilmvorfuehrungDto | null>(null);        // speichert, welche Filmvorführung unterbrochen werden soll
  readonly vorfuehrungZumFortsetzen = signal<FilmvorfuehrungDto | null>(null); //speichert für welche Filmvorfuerhung der Bestätigungsdialog offen ist
  readonly fortsetzendeVorfuehrungen = signal<ReadonlySet<string>>(new Set()); // verhindert doppelte Requests derselben Filmvorfuerhung
  // IDs verhindern parallele Startaufrufe derselben Vorführung.
  readonly startendeVorfuehrungen = signal<ReadonlySet<string>>(new Set());


  // Liefert alle Vorführungen für den angegebenen Saal.
  vorfuehrungenFuerSaal(saalName: string): FilmvorfuehrungDto[] {
    return this.filmvorfuehrungen().filter(vorfuehrung => vorfuehrung.saal === saalName);
  }

  // Der Start-Button ist nur für eine geplante Vorführung innerhalb ihres
  // geplanten Zeitfensters aktiv. Der Status der Vorführung wird geprüft.
  aktuelleVorfuehrungFuerSaal(saalName: string): FilmvorfuehrungDto | null {
    const jetzt = this.jetzt().getTime();

    return this.vorfuehrungenFuerSaal(saalName).find(vorfuehrung => {
      const geplanterBeginn = new Date(vorfuehrung.geplanterBeginn).getTime();
      const geplantesEnde = new Date(vorfuehrung.geplantesEnde).getTime();

      return vorfuehrung.status === 'GEPLANT'
        && jetzt > geplanterBeginn
        && jetzt < geplantesEnde;
    }) ?? null;
  }

  startButtonDeaktiviert(saalName: string): boolean {
    const vorfuehrung = this.aktuelleVorfuehrungFuerSaal(saalName);

    return !vorfuehrung
      || this.startendeVorfuehrungen().has(vorfuehrung.filmvorfuehrungId);
  }

  startButtonGeklickt(saalName: string): void {
    const aktuelleVorfuehrung = this.aktuelleVorfuehrungFuerSaal(saalName);

    if (!aktuelleVorfuehrung) {
      return;
    }

    this.ladefehler.set(null);
    this.vorfuehrungZumStarten.set(aktuelleVorfuehrung);
  }

  startAbbrechen(): void {
    this.vorfuehrungZumStarten.set(null);
  }

  // Nach der Bestätigung wird der Backend-Startaufruf ausgelöst.
  // Bei Erfolg wird die lokale Vorführung auf "laufend" aktualisiert.
  vorfuehrungJetztStarten(): void {
    const vorfuehrungZumStarten = this.vorfuehrungZumStarten();
    if (!vorfuehrungZumStarten) {
      return;
    }

    const gestarteteVorfuehrungId = vorfuehrungZumStarten.filmvorfuehrungId;
    // Zusätzliche Absicherung zur Sperre des Play-Buttons im Template.
    if (this.startendeVorfuehrungen().has(gestarteteVorfuehrungId)) {
      return;
    }

    this.startendeVorfuehrungen.update(ids => new Set(ids).add(gestarteteVorfuehrungId));
    this.filmvorfuehrungApi
      .starteFilmvorfuehrung(gestarteteVorfuehrungId)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => {
          // Die Sperre gilt bis zum Abschluss, Fehler oder Abbruch des Requests.
          this.startendeVorfuehrungen.update(ids => {
            const neueIds = new Set(ids);
            neueIds.delete(gestarteteVorfuehrungId);
            return neueIds;
          });
        })
      )
      .subscribe({
        next: tatsaechlicherBeginn => {
          this.filmvorfuehrungen.update(vorfuehrungen =>
            vorfuehrungen.map(vorfuehrung =>
              vorfuehrung.filmvorfuehrungId === gestarteteVorfuehrungId
                ? { ...vorfuehrung, status: 'LAUFEND', tatsaechlicherBeginn }
                : vorfuehrung
            )
          );
          this.ladefehler.set(null);
          // Eine ältere Antwort darf keinen inzwischen geöffneten anderen Dialog schließen.
          if (this.vorfuehrungZumStarten()?.filmvorfuehrungId === gestarteteVorfuehrungId) {
            this.startAbbrechen();
          }
        },
        error: () => {
          this.ladefehler.set('Filmvorführung konnte nicht gestartet werden.');
        },
      });
  }

  // Unterbrechung
  // prüft, ob aktuell ein Film laeuft, um eine mögliche Unterbrechung anzuzeigen
  //prüft, ob Vorfuehrung noch nicht beendet wurde (Pause Button soll dann nicht mehr angezeigt werden)
  laufendeVorfuehrungFuerSaal(saalName: string): FilmvorfuehrungDto | null {
    return this.vorfuehrungenFuerSaal(saalName)
      .find(vorfuehrung => vorfuehrung.status === 'LAUFEND'&& !this.istVorfuehrungBeendet(vorfuehrung)) ?? null;
  }

  // Vorfuehrung und offene Unterbrechung für den jeweiligen Saal ermitteln
  unterbrocheneVorfuehrungFuerSaal(saalName: string): FilmvorfuehrungDto | null {
  return this.vorfuehrungenFuerSaal(saalName)
    .find(vorfuehrung => vorfuehrung.status === 'UNTERBROCHEN') ?? null;
}

fortsetzenButtonGeklickt(saalName: string): void {
  const vorfuehrung = this.unterbrocheneVorfuehrungFuerSaal(saalName);

  if (!vorfuehrung) {
    return;
  }

  this.ladefehler.set(null);
  this.vorfuehrungZumFortsetzen.set(vorfuehrung);
}
//Dialogfenster schließen
fortsetzenAbbrechen(): void {
  this.vorfuehrungZumFortsetzen.set(null);
}

//Auslöser durch Klick auf "Jetzt fortsetzen" im Dialogfenster
//BE Request wird ausgelöst, Anwort abgewartet, Status auf LAUFEND gesetzt, Unterbrechung wird gespeichert und Pop-up geschlossen
//sucht vor dem Request die offene Unterbrechung, wartet auf die BE Antwort und übernimmt deren Zeitpunkt
vorfuehrungJetztFortsetzen(): void {
  const vorfuehrung = this.vorfuehrungZumFortsetzen();

  if (!vorfuehrung) {
    return;
  }

  const unterbrechung = Object.values(vorfuehrung.unterbrechungen ?? {})
    .find(eintrag => eintrag.unterbrechungsende === null);

  if (!unterbrechung) {
    this.ladefehler.set('Keine offene Unterbrechung für diese Vorführung gefunden.');
    return;
  }

  const vorfuehrungId = vorfuehrung.filmvorfuehrungId;
  const unterbrechungId = unterbrechung.unterbrechungId.uuid;

  if (this.fortsetzendeVorfuehrungen().has(vorfuehrungId)) {
    return;
  }

  this.fortsetzendeVorfuehrungen.update(ids => new Set(ids).add(vorfuehrungId));

  this.filmvorfuehrungApi
    .setzeFilmvorfuehrungFort(vorfuehrungId, unterbrechungId)
    .pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => {
        this.fortsetzendeVorfuehrungen.update(ids => {
          const neueIds = new Set(ids);
          neueIds.delete(vorfuehrungId);
          return neueIds;
        });
      })
    )
    .subscribe({
      next: antwort => {
        this.filmvorfuehrungen.update(vorfuehrungen =>
          vorfuehrungen.map(eintrag => {
            if (eintrag.filmvorfuehrungId !== vorfuehrungId) {
              return eintrag;
            }

            return {
              ...eintrag,
              status: 'LAUFEND',
              unterbrechungen: {
                ...eintrag.unterbrechungen,
                [unterbrechungId]: {
                  ...eintrag.unterbrechungen[unterbrechungId],
                  unterbrechungsende: antwort.unterbrechungsende,
                },
              },
            };
          })
        );

        this.ladefehler.set(null);
        this.vorfuehrungZumFortsetzen.set(null);
      },
      // bei Fehler wird Fehlermeldung gesetzt, wird im Dialogfenster angezeigt, Dialogfenster bleibt offen und kann durch "Abbrechen" geschlossen werden
      error: () => {
        this.ladefehler.set('Filmvorführung konnte nicht fortgesetzt werden.');
      },
    });
}

  //Sucht die laufende Filmvorführung im jeweiligen Saal. Falls keine gefunden wird, wird die Methode beendet.
  pauseButtonGeklickt(saalName: string): void {
    const laufendeVorfuehrung = this.laufendeVorfuehrungFuerSaal(saalName);
    if (!laufendeVorfuehrung) {
      return;
    }
    this.vorfuehrungZumUnterbrechen.set(laufendeVorfuehrung);
  }

  // - Backend-Request wird ausgelöst. - Erfolgreiche Antwort wird abgewartet. - Status wird auf UNTERBROCHEN gesetzt.
  // - Unterbrechung wird gespeichert. - Pop-up wird geschlossen.
  vorfuehrungJetztUnterbrechen(): void {
    const laufendeVorfuehrung = this.vorfuehrungZumUnterbrechen();

    if (!laufendeVorfuehrung) {
      return;
    }
    this.filmvorfuehrungApi
      .unterbrecheFilmvorfuehrung(laufendeVorfuehrung.filmvorfuehrungId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        // Nach erfolgreicher Backend-Antwort wird die betroffene Vorführung aktualisiert,
        // ihr Status geändert und die neue Unterbrechung gespeichert
        next: unterbrechung => {
          this.filmvorfuehrungen.update(vorfuehrungen =>
            vorfuehrungen.map(vorfuehrung =>
              vorfuehrung.filmvorfuehrungId === laufendeVorfuehrung.filmvorfuehrungId
                ? {
                  ...vorfuehrung,
                  status: 'UNTERBROCHEN',
                  unterbrechungen: {
                    ...vorfuehrung.unterbrechungen,
                    [unterbrechung.unterbrechungId.uuid]: unterbrechung
                  }
                }
                : vorfuehrung
            )
          );

          this.vorfuehrungZumUnterbrechen.set(null);
        }
      });
  }

  // das Pop-up kann ohne Backend-Request geschlossen werden
  unterbrechungAbbrechen(): void {
    this.vorfuehrungZumUnterbrechen.set(null);
  }

  // Anzeige des Pause Buttons nur für laufende Filmvorfuehrungen und die ihr Vorfuerhungsende noch nicht erreicht haben
  private istVorfuehrungBeendet(vorfuehrung: FilmvorfuehrungDto): boolean {
  if (!vorfuehrung.tatsaechlicherBeginn) {
    return false;
  }

    const jetzt = this.jetzt().getTime();
    const pausenDauerMs = Object.values(vorfuehrung.unterbrechungen ?? {})
      .reduce((summe, pause) => {
        const beginn = new Date(pause.unterbrechungsbeginn.zeitpunkt).getTime();
        const ende = pause.unterbrechungsende
         ? new Date(pause.unterbrechungsende.zeitpunkt).getTime()
         : jetzt;

      return summe + Math.max(0, ende - beginn);
    }, 0);

    const ende = new Date(vorfuehrung.tatsaechlicherBeginn).getTime()
     + (vorfuehrung.filmlaufzeit + vorfuehrung.werbelaufzeitMinuten) * 60_000
     + pausenDauerMs;

    return jetzt >= ende;
  }

  // Beim Initialisieren wird der relevante Betriebstag ermittelt:
  // gegebenenfalls zählt der noch laufende Vortag.
  ngOnInit(): void {
    const aktuell = this.jetzt();

    this.filmvorfuehrungApi.holeBetriebstag(aktuell)
      .pipe(
        switchMap(heute => {
          // Nach der heutigen Öffnungszeit gilt der heutige Betriebstag.
          if (aktuell >= new Date(heute.oeffnet)) {
            return of(heute);
          }

          // Vor der Öffnung könnte noch der gestrige Betriebstag laufen.
          const gestern = new Date(aktuell);
          gestern.setDate(gestern.getDate() - 1);

          return this.filmvorfuehrungApi.holeBetriebstag(gestern).pipe(
            map(vortag => {
              const gehoertZuGestern =
                aktuell >= new Date(vortag.oeffnet) &&
                aktuell < new Date(vortag.schliesst);

              return gehoertZuGestern ? vortag : heute;
            })
          );
        }),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe({
        next: antwort => {
          this.betriebstagZeiten.set(antwort);
          this.filmvorfuehrungen.set(antwort.filmvorfuehrungen);
          this.ladefehler.set(null);

          // Erst nach dem Rendern kann zur berechneten aktuellen Uhrzeit gescrollt werden.
          requestAnimationFrame(() => {
            this.scrolleZurAktuellenUhrzeit();
          });
        },
        error: () => {
          this.ladefehler.set(
            'Filmvorführungen konnten nicht geladen werden.'
          );
        }
      });
  }

  // Wird jede Sekunde aktualisiert und steuert Linie, Countdown und Startfenster.
  readonly jetzt = signal(new Date());

  readonly stundenBlockBreitePx = 160;

  // Die Anzahl der Stundenmarkierungen wird aus Öffnungs- und Schließzeit berechnet.
  readonly anzahlStunden = computed(() => {
    const oeffnet = this.oeffnungszeit();
    const schliesst = this.schliesszeit();

    if (!oeffnet || !schliesst) {
      return 25;
    }

    const dauerStunden =
      (schliesst.getTime() - oeffnet.getTime()) / 3_600_000;

    if (!Number.isFinite(dauerStunden) || dauerStunden <= 0) {
      return 25;
    }

    return Math.max(2, Math.ceil(dauerStunden) + 1);
  });

// Anzahl der Zeitblöcke zwischen den Stundenmarkierungen.
  readonly anzahlZeitbloecke = computed(() =>
    Math.max(1, this.anzahlStunden() - 1)
  );

// Stundenbeschriftungen ab der Öffnungszeit.
  readonly uhrzeiten = computed(() => {
    const oeffnet = this.oeffnungszeit();

    return Array.from(
      { length: this.anzahlStunden() },
      (_, index) => {
        if (!oeffnet) {
          return `${String(index).padStart(2, '0')}:00`;
        }

        const zeit = new Date(
          oeffnet.getTime() + index * 3_600_000
        );

        return `${String(zeit.getHours()).padStart(2, '0')}:${String(zeit.getMinutes()).padStart(2, '0')}`;
      }
    );
  });

// Position der roten Jetzt-Linie relativ zur Öffnungszeit.
  readonly jetztPositionPx = computed(() => {
    const aktuell = this.jetzt();
    const oeffnet = this.oeffnungszeit();

    const stundenSeitBeginn = oeffnet
      ? (aktuell.getTime() - oeffnet.getTime()) / 3_600_000
      : aktuell.getHours() + aktuell.getMinutes() / 60;

    return 100 + stundenSeitBeginn * this.stundenBlockBreitePx;
  });

// Schließzeit für die Anzeige.
  readonly endUhrzeit = computed(() => {
    const schliesst = this.schliesszeit();

    return schliesst
      ? `${String(schliesst.getHours()).padStart(2, '0')}:${String(schliesst.getMinutes()).padStart(2, '0')}`
      : '24:00';
  });

  ngAfterViewInit(): void {
    this.scrolleZurAktuellenUhrzeit();
  }

  // Prüft beim Scrollen, ob die Jetzt-Linie noch sichtbar ist.
  // Andernfalls wird der Zurueckspringen-Button eingeblendet.
  aktualisiereRuecksprungButton(): void {
    const element = this.zeitplan?.nativeElement;
    const oeffnet = this.oeffnungszeit();
    const schliesst = this.schliesszeit();
    const aktuell = this.jetzt();

    if (!element || !oeffnet || !schliesst ||
      aktuell < oeffnet || aktuell >= schliesst) {
      this.ruecksprungAnzeigen.set(false);
      return;
    }

    // Position der Jetzt-Linie im sichtbaren Bereich.
    const position = this.jetztPositionPx() - element.scrollLeft;

    // Links werden 100 px durch die fixierte Saalspalte belegt.
    const istSichtbar =
      position >= 100 && position <= element.clientWidth;

    this.ruecksprungAnzeigen.set(!istSichtbar);
  }

  scrolleZurAktuellenUhrzeit(): void {
    const element = this.zeitplan?.nativeElement;
    const oeffnet = this.oeffnungszeit();
    const schliesst = this.schliesszeit();

    if (!element || !oeffnet || !schliesst) {
      return;
    }

    const aktuell = this.jetzt();

    const innerhalbDerOeffnungszeiten =
      aktuell >= oeffnet && aktuell < schliesst;

    const stundenSeitBeginn = innerhalbDerOeffnungszeiten
      ? (aktuell.getTime() - oeffnet.getTime()) / 3_600_000
      : 0;

    // 2,5 Stunden vor der aktuellen Zeit bleiben für den Kontext sichtbar.
    const startPosition =
      Math.max(0, stundenSeitBeginn - 2.5) *
      this.stundenBlockBreitePx;
    this.aktualisiereRuecksprungButton();

    element.scrollLeft = startPosition;
  }

  // Aktualisiert die aktuelle Uhrzeit jede Sekunde für die Anzeige
  // und alle davon abhängigen berechneten Werte.
  private readonly timer = setInterval(() => {
    this.jetzt.set(new Date());
  }, 1000);

  ngOnDestroy(): void {
    clearInterval(this.timer);
  }
}
