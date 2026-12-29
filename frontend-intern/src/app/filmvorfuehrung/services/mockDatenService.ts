// Mock Daten für zB Filme, Filmvorführungen

/*
Filmvorführung würde aus dem Backend folgendes enthalten:
filmtitel
geplanterBeginn
geplantesEnde
saal
status
filmvorfuehrungId
 */

import { Injectable } from '@angular/core';
import { FilmvorfuehrungDto } from '../dtos/filmvorfuehrungDto';

@Injectable({
  providedIn: 'root'
})
export class MockDatenService {

  /**
   * Liefert Testdaten für Filmvorführungen.
   * Wird später durch die Backend-Anbindung ersetzt.
   */
  getFilmvorfuehrungen(): FilmvorfuehrungDto[] {

    const jetzt = new Date();

    // Berechnet eine Uhrzeit relativ zum aktuellen Zeitpunkt.
    const zeitIn = (minuten: number): Date =>
      new Date(jetzt.getTime() + minuten * 60_000);


    return [
      {
        filmvorfuehrungId: 'mock-1',
        filmtitel: 'Film A',
        filmlaufzeit: 105,
        geplanterBeginn: zeitIn(-10).toISOString(),
        tatsaechlicherBeginn: '',
        geplantesEnde: zeitIn(110).toISOString(),
        saal: 'Kleiner Saal',
        status: 'GEPLANT',
        werbelaufzeitMinuten: 15,
        unterbrechungen: {}
      },
      {
        filmvorfuehrungId: 'mock-2',
        filmtitel: 'Film B',
        filmlaufzeit: 105,
        geplanterBeginn: zeitIn(170).toISOString(),
        tatsaechlicherBeginn: '',
        geplantesEnde: zeitIn(290).toISOString(),
        saal: 'Kleiner Saal',
        status: 'GEPLANT',
        werbelaufzeitMinuten: 15,
        unterbrechungen: {}
      },
      {
        filmvorfuehrungId: 'mock-3',
        filmtitel: 'Film C',
        filmlaufzeit: 105,
        geplanterBeginn: zeitIn(1).toISOString(),
        tatsaechlicherBeginn: '',
        geplantesEnde: zeitIn(121).toISOString(),
        saal: 'Großer Saal',
        status: 'GEPLANT',
        werbelaufzeitMinuten: 15,
        unterbrechungen: {}
      },
      {
        filmvorfuehrungId: 'mock-4',
        filmtitel: 'Film D',
        filmlaufzeit: 105,
        geplanterBeginn: zeitIn(181).toISOString(),
        tatsaechlicherBeginn: '',
        geplantesEnde: zeitIn(301).toISOString(),
        saal: 'Großer Saal',
        status: 'GEPLANT',
        werbelaufzeitMinuten: 15,
        unterbrechungen: {}
      }
    ];
  }
}
