import { Component, Input } from '@angular/core';
import { FilmvorfuehrungDto } from '../dtos/filmvorfuehrungDto';
import { DatePipe } from '@angular/common';

@Component({
  selector: 'app-filmvorfuehrung-kachel',
  imports: [DatePipe],
  templateUrl: './filmvorfuehrung-kachel.html',
  styleUrl: './filmvorfuehrung-kachel.css',
  host: {
    class: 'filmvorfuehrung-kachel',
    '[style.left.px]': 'positionPx',
    '[class.baldiger-start]': 'baldigerStart',
    '[class.ueberfaellig]': 'ueberfaellig',
    '[class.laueft]': 'laeuft',
    '[style.width.px]': 'breitePx',
  },
})
export class FilmvorfuehrungKachel {
  readonly stundenBlockBreitePx = 160;

  @Input() filmvorfuehrung?: FilmvorfuehrungDto;

  @Input() aktuelleZeit?: Date;
  @Input() betriebstagStart: Date | null = null;

  // Alias für die Verwendung an Stellen, die den allgemeineren Namen
  // "vorfuehrung" verwenden. Beide Eingaben zeigen auf dieselbe Datenquelle.
  @Input() set vorfuehrung(vorfuehrung: FilmvorfuehrungDto | undefined) {
    this.filmvorfuehrung = vorfuehrung;
  }

  /*
  get statusAnzeige(): string {
    if (!this.filmvorfuehrung) {
      return '';
    }

    const statusLabels: Record<string, string> = {
      GEPLANT: 'Geplant',
      UNTERBROCHEN: 'Unterbrochen',
      LAUFEND: 'Läuft',
      ABGEBROCHEN: 'Abgebrochen',
      BEENDET: 'Beendet',
    };

    return statusLabels[this.filmvorfuehrung.status] ?? this.filmvorfuehrung.status;
  }

  get laeuft(): boolean {
    return this.filmvorfuehrung?.status === 'LAUFEND';
  }
*/

// vergleicht die aktuelle Zeit mit kachelEnde, das die Kachel bereits aus tatsächlichem Beginn, Laufzeit, Werbung und Pausen berechnet
  get zeitlichBeendet(): boolean {
  if (
    this.filmvorfuehrung?.status !== 'LAUFEND'
    || !this.aktuelleZeit
  ) {
    return false;
  }

  const ende = this.kachelEnde;

  return ende !== null
    && this.aktuelleZeit.getTime() >= ende.getTime();
}
//zeigt Status "Beendet" an, nur im FE für Anzeige in der Kachel
get statusAnzeige(): string {
  if (!this.filmvorfuehrung) {
    return '';
  }

  if (this.zeitlichBeendet) {
    return 'Beendet';
  }

  const statusLabels: Record<string, string> = {
    GEPLANT: 'Geplant',
    UNTERBROCHEN: 'Unterbrochen',
    LAUFEND: 'Läuft',
    ABGEBROCHEN: 'Abgebrochen',
    BEENDET: 'Beendet',
  };

  return statusLabels[this.filmvorfuehrung.status]
    ?? this.filmvorfuehrung.status;
}

get laeuft(): boolean {
  return this.filmvorfuehrung?.status === 'LAUFEND'
    && !this.zeitlichBeendet;
}


  // Damit können wir im HTML und CSS prüfen, ob die Filmvorführung gerade unterbrochen ist
  get unterbrochen(): boolean {
    return this.filmvorfuehrung?.status === 'UNTERBROCHEN';
  }

  /*

  // Hier wird der Unterbrechungsbeginn ausgelesen
  get unterbrechungsbeginn(): string | null {
    const unterbrechungen = this.filmvorfuehrung?.unterbrechungen ?? {};

    return Object.values(unterbrechungen)
      .find(unterbrechung => unterbrechung.unterbrechungsende === null)
      ?.unterbrechungsbeginn.zeitpunkt ?? null;
  }
  // berechnet die Position in der Filmkachel
  get unterbrechungPositionPx(): number {
    const beginn = this.kachelBeginn;
    const unterbrechung = this.unterbrechungsbeginn;

    if (!beginn || !unterbrechung) {
      return 0;
    }
    return (new Date(unterbrechung).getTime() - beginn.getTime())
      / 3_600_000 * this.stundenBlockBreitePx;
  }
  // der farbige Abschnitt wächst mit der Dauer der Unterbrechung
  get unterbrechungBreitePx(): number {
    const beginn = this.unterbrechungsbeginn;
    if (!beginn || !this.aktuelleZeit) {
      return 0;
    }
    const dauerMs = this.aktuelleZeit.getTime() - new Date(beginn).getTime();
    return Math.max(0, dauerMs) / 3_600_000 * this.stundenBlockBreitePx;            // Math.max(0, dauerMs) -> verhindert eine negative Breite.
  }
    */
//ersetzt die bisherigen Getter für Unterbrechungsbeginn, Position und Breite, um nun alle Unterbrechungen (auch abgeschlossene) zu berücksichtigen und in Kachel darzustellen
  get unterbrechungsbloecke(): {
  id: string;
  positionPx: number;
  breitePx: number;
  beginn: Date;
  ende: Date;
  dauerMs: number;
  offen: boolean;
}[] {
  const vorfuehrung = this.filmvorfuehrung;
  const kachelBeginn = this.kachelBeginn;
  const jetzt = this.aktuelleZeit?.getTime();

  if (!vorfuehrung || !kachelBeginn || jetzt === undefined) {
    return [];
  }

  return Object.values(vorfuehrung.unterbrechungen ?? {})
    .map(unterbrechung => {
      const beginn = new Date(
        unterbrechung.unterbrechungsbeginn.zeitpunkt
      );
      
      /*
      const ende = unterbrechung.unterbrechungsende
        ? new Date(unterbrechung.unterbrechungsende.zeitpunkt).getTime()
        : jetzt;
*/
      const ende = unterbrechung.unterbrechungsende
        ? new Date(unterbrechung.unterbrechungsende.zeitpunkt)
        : new Date(jetzt);

      const beginnSekundenlos = new Date(beginn.getFullYear(), beginn.getMonth(),
       beginn.getDate(), beginn.getHours(), beginn.getMinutes()).getTime();

      const endeSekundenlos = new Date(ende.getFullYear(), ende.getMonth(),
        ende.getDate(), ende.getHours(), ende.getMinutes()).getTime();

      return {
        id: unterbrechung.unterbrechungId.uuid,
        beginn,
        ende,
        offen: unterbrechung.unterbrechungsende === null,
        dauerMs: Math.max(0, endeSekundenlos - beginnSekundenlos),
        positionPx:
          (beginnSekundenlos - kachelBeginn.getTime()) / 3_600_000 * this.stundenBlockBreitePx,
        breitePx:
          Math.max(0, endeSekundenlos - beginnSekundenlos) / 3_600_000 * this.stundenBlockBreitePx,
      };
    });
}

  //Damit werden sowohl abgeschlossene als auch laufende Unterbrechungen berücksichtigt
  get unterbrechungsdauerMs(): number {
    if (!this.filmvorfuehrung || !this.aktuelleZeit) {
      return 0;
    }

    const jetzt = this.aktuelleZeit.getTime();

    return Object.values(this.filmvorfuehrung.unterbrechungen ?? {})
      .reduce((summe, unterbrechung) => {                             // .reduce() addiert die Dauer aller Unterbrechungen in Millisekunden.
        const beginn = new Date(unterbrechung.unterbrechungsbeginn.zeitpunkt).getTime();
        const ende = unterbrechung.unterbrechungsende
          ? new Date(unterbrechung.unterbrechungsende.zeitpunkt).getTime()
          : jetzt;

        return summe + Math.max(0, ende - beginn);
      }, 0);
  }
//zur Anzeige der Unterbrechungsdauer (hover), wenn Unterbrechung läuft
  unterbrechungsdauerAnzeigen(dauerMs: number): string {
  const minuten = Math.floor(
    Math.max(0, dauerMs) / 60_000
  );

  if (minuten < 60) {
    return `${minuten} Min.`;
  }

  const stunden = Math.floor(minuten / 60);
  const restMinuten = minuten % 60;

  return restMinuten
    ? `${stunden} Std. ${restMinuten} Min.`
    : `${stunden} Std.`;
}

  /**
   * Berechnet verbleibende Zeit bis zu Filmvorführung Beginn in ms.
   * Negativer Wert bedeutet, Beginn ist überfällig.
   */
  get verbleibendeZeitMs(): number {
    // falls Filmvorführung undefined ist
    if (!this.filmvorfuehrung || !this.aktuelleZeit) {
      return 0;
    }

    // Uhrzeit-Differenz berechnen
    const beginn = new Date(this.filmvorfuehrung.geplanterBeginn).getTime();
    return beginn - this.aktuelleZeit.getTime();
  }

  /**
   * Formatiert die verbleibende Zeit bis zum geplanten Beginn
   * als Countdown im Format MM:SS.
   */
  get countdown(): string {
    const differenzMs = this.verbleibendeZeitMs;

    const sekundenGesamt = differenzMs > 0 ? Math.ceil(differenzMs / 1000) : Math.floor(Math.abs(differenzMs) / 1000);

    const minuten = Math.floor(sekundenGesamt / 60);
    const sekunden = sekundenGesamt % 60;

    return `${String(minuten).padStart(2, '0')}:${String(sekunden).padStart(2, '0')}`;
  }

  /**
   * Prüft, ob Filmvorführung innerhalb der nächsten
   * 15 Minuten beginnt und noch geplant ist.
   */
  get baldigerStart(): boolean {
    return this.filmvorfuehrung?.status === 'GEPLANT'
      && this.verbleibendeZeitMs > 0
      && this.verbleibendeZeitMs <= 15 * 60_000;
  }

  /**
   * Prüft, ob geplanter Beginn überschritten wurde,
   * aber Filmvorführung noch Status "geplant" hat.
   */
  get ueberfaellig(): boolean {
    return this.filmvorfuehrung?.status === 'GEPLANT'
      && this.verbleibendeZeitMs <= 0;
  }

  // Positioniert die Kachel ab Betriebsbeginn; ohne Betriebsbeginn wird
  // auf die bisherige Positionierung ab Mitternacht zurückgegriffen.
  private berechnePosition(beginn: Date | string): number {
    const start = new Date(beginn);

    if (this.betriebstagStart) {
      const differenzMs =
        start.getTime() - this.betriebstagStart.getTime();

      return differenzMs / 3_600_000 * this.stundenBlockBreitePx;
    }

    // Bisheriges Verhalten, solange keine Betriebszeiten vorliegen.
    const stunde = start.getHours() + start.getMinutes() / 60;
    return stunde * this.stundenBlockBreitePx;
  }

  get positionPx(): number {
    const beginn = this.kachelBeginn;
    if (!beginn) {
      return 0;
    }

    return this.berechnePosition(beginn);
  }

  get kachelBeginn(): Date | null {
    const vorfuehrung = this.filmvorfuehrung;
    if (!vorfuehrung) {
      return null;
    }

    // Nach dem Start bestimmt der tatsächliche Beginn die Darstellung.
    return new Date(vorfuehrung.tatsaechlicherBeginn ?? vorfuehrung.geplanterBeginn);
  }

  // Filmende wird berechnet aus: Tatsächlicher Beginn + Werbung + Filmlaufzeit + Unterbrechungsdauer
  get kachelEnde(): Date | null {
    const vorfuehrung = this.filmvorfuehrung;
    const beginn = this.kachelBeginn;
    if (!vorfuehrung || !beginn) {
      return null;
    }

    if (!vorfuehrung.tatsaechlicherBeginn) {
      return new Date(vorfuehrung.geplantesEnde);
    }

    // Nach dem Start wird das Ende aus tatsächlichem Beginn,
    // Werbezeit, Unterbrechungsdauer und Filmlaufzeit berechnet.
    const laufzeitMinuten = vorfuehrung.filmlaufzeit + vorfuehrung.werbelaufzeitMinuten;
    return new Date(
      beginn.getTime()
      + laufzeitMinuten * 60_000
      + this.unterbrechungsdauerMs
    );
  }

  get breitePx(): number {
    const beginn = this.kachelBeginn;
    const ende = this.kachelEnde;
    if (!beginn || !ende) {
      return 0;
    }

    const dauerMs = Math.max(0, ende.getTime() - beginn.getTime());
    return dauerMs / 3_600_000 * this.stundenBlockBreitePx;
  }

  // Erweiterung zur Berechnung der Werbelaufzeit
  get werbungEndetUm(): number | null {
    if (!this.filmvorfuehrung?.tatsaechlicherBeginn) {
      return null;
    }
    // DateObjekt mit tatsächlichem Beginn erstellen
    // getTime()holt den Zeitstempel (in Millisekunden) von DateObjekt mit tatsächlichem Beginn
    //Werbelaufzeit in Minuten wird in Millisekunden umgerechnet
    return new Date(this.filmvorfuehrung.tatsaechlicherBeginn).getTime()
      + this.filmvorfuehrung.werbelaufzeitMinuten * 60_000;
  }


    // Berechnet die Breite des Werbeblocks in Pixeln
  get werbungBreitePx(): number {
    const vorfuehrung = this.filmvorfuehrung;

    if (!vorfuehrung?.tatsaechlicherBeginn) {
      return 0;
    }

    return Math.max(0, vorfuehrung.werbelaufzeitMinuten)
      / 60
      * this.stundenBlockBreitePx;
  }

//Berechnet den Platz für den Text hinter dem Werbeblock in Pixeln, wenn tats. Beginn gesetzt ist
  get werbungTextVersatzPx(): number {
    if (!this.filmvorfuehrung?.tatsaechlicherBeginn) {
      return 0;
    }

    return this.werbungBreitePx;
  }

  positionFuerVorfuehrung(vorfuehrung: FilmvorfuehrungDto): number {
    return this.berechnePosition(vorfuehrung.tatsaechlicherBeginn ?? vorfuehrung.geplanterBeginn);
  }
}
