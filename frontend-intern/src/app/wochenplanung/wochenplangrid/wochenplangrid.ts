import { Component, signal } from '@angular/core';
import { Header } from '../../shared/header/header';
import { LogoutDialog } from '../../shared/logout-dialog/logout-dialog';

@Component({
  selector: 'app-wochenplanung',
  imports: [Header, LogoutDialog],
  templateUrl: './wochenplangrid.html',
  styleUrl: './wochenplangrid.css',
})
export class Wochenplangrid {
  readonly menueOffen = signal(false);
  readonly abmeldungOffen = signal(false);

  readonly saele = ['Saal 1', 'Saal 2'];

  private readonly wochenbeginn =
    this.ermittleWochenbeginn(new Date());

  readonly tage = Array.from({ length: 7 }, (_, index) => {
    const datum = this.datumAddieren(this.wochenbeginn, index);

    return {
      name: [
        'Montag', 'Dienstag', 'Mittwoch', 'Donnerstag',
        'Freitag', 'Samstag', 'Sonntag'
      ][index],
      datum: datum.toLocaleDateString('de-DE', {
        day: '2-digit',
        month: '2-digit',
      }),
    };
  });

  readonly kalenderwoche =
    this.ermittleKalenderwoche(this.wochenbeginn);

  readonly wochenzeitraum =
    `${this.wochenbeginn.toLocaleDateString('de-DE')} – ` +
    this.datumAddieren(this.wochenbeginn, 6)
      .toLocaleDateString('de-DE');

  readonly uhrzeiten = Array.from({ length: 19 }, (_, index) => {
    const stunde = (index + 8) % 24;
    return `${String(stunde).padStart(2, '0')}:00`;
  });

  private datumAddieren(datum: Date, tage: number): Date {
    const ergebnis = new Date(datum);
    ergebnis.setDate(ergebnis.getDate() + tage);
    return ergebnis;
  }

  private ermittleWochenbeginn(datum: Date): Date {
    const montag = new Date(datum);
    montag.setHours(12, 0, 0, 0);

    const abstand = (montag.getDay() + 6) % 7;
    montag.setDate(montag.getDate() - abstand);

    return montag;
  }

  private ermittleKalenderwoche(datum: Date): number {
    const donnerstag = new Date(Date.UTC(
      datum.getFullYear(),
      datum.getMonth(),
      datum.getDate()
    ));

    donnerstag.setUTCDate(
      donnerstag.getUTCDate() + 4 - (donnerstag.getUTCDay() || 7)
    );

    const jahresanfang = Date.UTC(
      donnerstag.getUTCFullYear(), 0, 1
    );

    return Math.ceil(
      ((donnerstag.getTime() - jahresanfang) / 86_400_000 + 1) / 7
    );
  }
}
