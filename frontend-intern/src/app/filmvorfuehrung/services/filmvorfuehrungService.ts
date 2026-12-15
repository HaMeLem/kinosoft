import { HttpClient } from '@angular/common/http';
import {Injectable, inject, numberAttribute} from '@angular/core';
import { map, Observable } from 'rxjs';
import { FilmvorfuehrungDto } from '../dtos/filmvorfuehrungDto';

/* BackendFilmvorfuehrung beschreibt die JSON-Struktur, die vom BE kommt
*/
interface BackendFilmvorfuehrung {
  id: { uuid: string };
  geplanterBeginn: { zeitpunkt: string };
  tatsaechlicherBeginn: { zeitpunkt: string } | null;
  geplantesEnde: string ;
  saal: 'KLEINER_SAAL' | 'GROSSER_SAAL';
  status: string;
  filmtitel: { titel: string };
  filmlaufzeit: { minuten: number };
  werbelaufzeit: {minuten: number};
  /*
  unterbrechungen: Record<string, {
    unterbrechungId: { uuid: string };
    unterbrechungsbeginn: { zeitpunkt: string };
    unterbrechungsende: { zeitpunkt: string } | null;
  }>; */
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

/* auskommentiert beim Merge von dev in feature/us4.2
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
      .get<{ filmvorfuehrungen: BackendFilmvorfuehrung[] }>(
        this.apiUrl,
        { params: { datum: datumParameter } }
      )
      .pipe(map(antwort => antwort.filmvorfuehrungen.map(vorfuehrung => this.aufbereiten(vorfuehrung))));
  }
*/
  holeFilmvorfuehrungen(datum: Date): Observable<FilmvorfuehrungDto[]> {
    const datumParameter = [
      datum.getFullYear(),
      String(datum.getMonth() + 1).padStart(2, '0'),
      String(datum.getDate()).padStart(2, '0'),
    ].join('-');

    return this.http
      .get<{ filmvorfuehrungen: BackendFilmvorfuehrung[] }>(
        this.apiUrl,
        { params: { datum: datumParameter } }
      )
      .pipe(map(antwort => antwort.filmvorfuehrungen.map(vorfuehrung => this.aufbereiten(vorfuehrung))));
  }

/*wandelt die verschachtelten BE FilmvorfuehrungResponseDto Objekte in
  flachere FilmvorfuehrungDto Objekte um, die einfacher in der UI verwendet werden können 
 */
/* auskommentiert beim Merge von dev in feature/us4.2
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
*/
  private aufbereiten(vorfuehrung: BackendFilmvorfuehrung): FilmvorfuehrungDto {
    return {
      filmvorfuehrungId: vorfuehrung.id.uuid,
      filmtitel: vorfuehrung.filmtitel.titel,
      filmlaufzeit: vorfuehrung.filmlaufzeit.minuten,
      geplanterBeginn: vorfuehrung.geplanterBeginn.zeitpunkt,
      tatsaechlicherBeginn: vorfuehrung.tatsaechlicherBeginn?.zeitpunkt ?? '',
      geplantesEnde: vorfuehrung.geplantesEnde,
      saal: vorfuehrung.saal === 'KLEINER_SAAL' ? 'Kleiner Saal' : 'Großer Saal',
      status: vorfuehrung.status,
      werbelaufzeitMinuten: vorfuehrung.werbelaufzeit.minuten,
    };
  }
}
