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
import { map, of, switchMap } from 'rxjs';

@Component({
  selector: 'app-saaluebersicht',
  imports: [DatePipe, Header, LogoutDialog, FilmvorfuehrungKachel],
  templateUrl: './saaluebersicht.html',
  styleUrl: './saaluebersicht.css',
})
export class Saaluebersicht implements AfterViewInit, OnDestroy, OnInit {
  private readonly filmvorfuehrungApi = inject(FilmvorfuehrungService);
  private readonly destroyRef = inject(DestroyRef);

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

  // Lädt die Saaldaten über den Service.
  readonly saele = toSignal(
    inject(SaalService).holeSaele(),
    { initialValue: [] as Saal[] }
  );

  readonly filmvorfuehrungen = signal<FilmvorfuehrungDto[]>([]);
  readonly ladefehler = signal<string | null>(null);
  readonly ruecksprungAnzeigen = signal(false);
  readonly vorfuehrungZumStarten = signal<FilmvorfuehrungDto | null>(null);

  vorfuehrungenFuerSaal(saalName: string): FilmvorfuehrungDto[] {
    return this.filmvorfuehrungen().filter(vorfuehrung => vorfuehrung.saal === saalName);
  }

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

  vorfuehrungJetztStarten(): void {
    const vorfuehrungZumStarten = this.vorfuehrungZumStarten();
    if (!vorfuehrungZumStarten) {
      return;
    }

    const gestarteteVorfuehrungId = vorfuehrungZumStarten.filmvorfuehrungId;
    this.filmvorfuehrungApi
      .starteFilmvorfuehrung(gestarteteVorfuehrungId)
      .pipe(takeUntilDestroyed(this.destroyRef))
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
          this.startAbbrechen();
        },
        error: () => {
          this.ladefehler.set('Filmvorführung konnte nicht gestartet werden.');
        },
      });
  }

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

  // Aktuelle Uhrzeit.
  readonly jetzt = signal(new Date());

  readonly stundenBlockBreitePx = 160;

// Anzahl der Stundenmarkierungen anhand des Betriebstages.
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

    const startPosition =
      Math.max(0, stundenSeitBeginn - 2.5) *
      this.stundenBlockBreitePx;
    this.aktualisiereRuecksprungButton();

    element.scrollLeft = startPosition;
  }

  // Aktualisiert die aktuelle Uhrzeit alle 30 Sekunden.
  private readonly timer = setInterval(() => {
    this.jetzt.set(new Date());
  }, 1000);

  ngOnDestroy(): void {
    clearInterval(this.timer);
  }
}
