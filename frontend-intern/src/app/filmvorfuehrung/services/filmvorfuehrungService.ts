import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { map, Observable } from 'rxjs';
import { FilmvorfuehrungDto } from '../dtos/filmvorfuehrungDto';

interface BackendFilmvorfuehrung {
  id: { uuid: string };
  geplanterBeginn: { zeitpunkt: string };
  tatsaechlicherBeginn: { zeitpunkt: string } | null;
  geplantesEnde: string;
  saal: 'KLEINER_SAAL' | 'GROSSER_SAAL';
  status: string;
  filmtitel: { titel: string };
  filmlaufzeit: { minuten: number };
  werbelaufzeit: { minuten: number };
}

export interface BetriebstagDto {
  oeffnet: string;
  schliesst: string;
  filmvorfuehrungen: FilmvorfuehrungDto[];
}

@Injectable({ providedIn: 'root' })
export class FilmvorfuehrungService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/api/intern/filmvorfuehrungen';

  holeFilmvorfuehrungen(datum: Date): Observable<FilmvorfuehrungDto[]> {
    return this.holeBetriebstag(datum).pipe(
      map(antwort => antwort.filmvorfuehrungen)
    );
  }

  holeBetriebstag(datum: Date): Observable<BetriebstagDto> {
    const datumParameter = [
      datum.getFullYear(),
      String(datum.getMonth() + 1).padStart(2, '0'),
      String(datum.getDate()).padStart(2, '0'),
    ].join('-');

    return this.http
      .get<{
        oeffnet: string;
        schliesst: string;
        filmvorfuehrungen: BackendFilmvorfuehrung[];
      }>(
        this.apiUrl,
        { params: { datum: datumParameter } }
      )
      .pipe(
        map(antwort => ({
          oeffnet: antwort.oeffnet,
          schliesst: antwort.schliesst,
          filmvorfuehrungen: antwort.filmvorfuehrungen.map(
            vorfuehrung => this.aufbereiten(vorfuehrung)
          ),
        }))
      );
  }

  starteFilmvorfuehrung(vorfuehrungId: string): Observable<string> {
    return this.http
      .post<{ tatsaechlicherBeginn: string }>(
        `${this.apiUrl}/${vorfuehrungId}/starten`,
        null
      )
      .pipe(map(antwort => antwort.tatsaechlicherBeginn));
  }

  private aufbereiten(vorfuehrung: BackendFilmvorfuehrung): FilmvorfuehrungDto {
    return {
      filmvorfuehrungId: vorfuehrung.id.uuid,
      filmtitel: vorfuehrung.filmtitel.titel,
      filmlaufzeit: vorfuehrung.filmlaufzeit.minuten,
      geplanterBeginn: vorfuehrung.geplanterBeginn.zeitpunkt,
      tatsaechlicherBeginn: vorfuehrung.tatsaechlicherBeginn?.zeitpunkt ?? null,
      geplantesEnde: vorfuehrung.geplantesEnde,
      saal: vorfuehrung.saal === 'KLEINER_SAAL' ? 'Kleiner Saal' : 'Großer Saal',
      status: vorfuehrung.status,
      werbelaufzeitMinuten: vorfuehrung.werbelaufzeit.minuten,
    };
  }
}
