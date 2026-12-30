import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { map, Observable } from 'rxjs';
import { FilmvorfuehrungDto } from '../dtos/filmvorfuehrungDto';
import {UnterbrechungDto} from '../dtos/unterbrechungDto';

interface BackendFilmvorfuehrung {
  id: { uuid: string };
  geplanterBeginn: { zeitpunkt: string };
  tatsaechlicherBeginn: { zeitpunkt: string } | null;
  geplantesEnde: string;
  saal: 'KLEINER_SAAL' | 'GROSSER_SAAL';
  unterbrechungen: Record<string, UnterbrechungDto>;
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
        //`${this.apiUrl}/${vorfuehrungId}/starten`,
        `/api/intern/filmvorfuehrung/${vorfuehrungId}/starten`,       // Ich hab den URL Pfad angepasst, da der andere nicht funktioniert hat
        null
      )
      .pipe(map(antwort => antwort.tatsaechlicherBeginn));
  }

  // Filmvorführung unterbrechen
  unterbrecheFilmvorfuehrung(vorfuehrungId: string): Observable<UnterbrechungDto>{
    return this.http
      .post<{
        unterbrechungId: { uuid: string };
        unterbrechungsbeginn: { zeitpunkt: string };
      }>(
        `/api/intern/filmvorfuehrung/${vorfuehrungId}/unterbrechen`,
        null
      )
      .pipe(map(antwort => ({
        unterbrechungId: antwort.unterbrechungId,
        unterbrechungsbeginn: antwort.unterbrechungsbeginn,
        unterbrechungsende: null
      })));  }

  //Filmvorfuehrung fortsetzen
  setzeFilmvorfuehrungFort(
    vorfuehrungId: string,
    unterbrechungId: string
    ): Observable<{ unterbrechungId: { uuid: string }; unterbrechungsende: { zeitpunkt: string } }> {
      return this.http.post<{
        unterbrechungId: { uuid: string };
        unterbrechungsende: { zeitpunkt: string };
      }>(
    `/api/intern/filmvorfuehrung/${vorfuehrungId}/${unterbrechungId}/fortsetzen`,
      null
      );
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
      unterbrechungen: vorfuehrung.unterbrechungen,
      status: vorfuehrung.status,
      werbelaufzeitMinuten: vorfuehrung.werbelaufzeit.minuten,
    };
  }
}
