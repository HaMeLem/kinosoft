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
  geplantesEnde: { zeitpunkt: string };
  saal: 'KLEINER_SAAL' | 'GROSSER_SAAL';
  status: string;
  filmtitel: { titel: string };
  filmlaufzeit: { minuten: number };
  werbelaufzeitMinuten: {minuten: number};
  /*
  unterbrechungen: Record<string, {
    unterbrechungId: { uuid: string };
    unterbrechungsbeginn: { zeitpunkt: string };
    unterbrechungsende: { zeitpunkt: string } | null;
  }>;

   */
}

@Injectable({ providedIn: 'root' })
export class FilmvorfuehrungService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/api/intern/filmvorfuehrungen';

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
  private aufbereiten(vorfuehrung: BackendFilmvorfuehrung): FilmvorfuehrungDto {
    return {
      filmvorfuehrungId: vorfuehrung.id.uuid,
      filmtitel: vorfuehrung.filmtitel.titel,
      filmlaufzeit: vorfuehrung.filmlaufzeit.minuten,
      geplanterBeginn: vorfuehrung.geplanterBeginn.zeitpunkt,
      tatsaechlicherBeginn: vorfuehrung.tatsaechlicherBeginn?.zeitpunkt ?? '',
      geplantesEnde: vorfuehrung.geplantesEnde.zeitpunkt,
      saal: vorfuehrung.saal === 'KLEINER_SAAL' ? 'Kleiner Saal' : 'Großer Saal',
      status: vorfuehrung.status,
      werbelaufzeitMinuten: vorfuehrung.werbelaufzeitMinuten.minuten,
    };
  }
}
