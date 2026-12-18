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
    // Werbezeit und Filmlaufzeit berechnet.
    const laufzeitMinuten = vorfuehrung.filmlaufzeit + vorfuehrung.werbelaufzeitMinuten;
    return new Date(beginn.getTime() + laufzeitMinuten * 60_000);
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
