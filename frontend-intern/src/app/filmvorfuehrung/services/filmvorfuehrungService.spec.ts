import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { FilmvorfuehrungDto } from '../dtos/filmvorfuehrungDto';
import { FilmvorfuehrungService } from './filmvorfuehrungService';

describe('FilmvorfuehrungService', () => {
  let service: FilmvorfuehrungService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(FilmvorfuehrungService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('fragt den Betriebstag ab und mappt die Backend-Daten auf das Anzeige-DTO', () => {
    let ergebnis: FilmvorfuehrungDto[] = [];

    service.holeFilmvorfuehrungen(new Date(2026, 11, 9)).subscribe(vorfuehrungen => {
      ergebnis = vorfuehrungen;
    });

    const anfrage = httpMock.expectOne('/api/intern/filmvorfuehrungen?datum=2026-12-09');
    expect(anfrage.request.method).toBe('GET');
    anfrage.flush({
      filmvorfuehrungen: [
        {
          id: { uuid: 'b6f7d8f0-04e6-4f97-aeba-df4b013d65f2' },
          geplanterBeginn: { zeitpunkt: '2026-12-09T18:00:00' },
          tatsaechlicherBeginn: null,
          geplantesEnde: '2026-12-09T20:00:00',
          saal: 'KLEINER_SAAL',
          status: 'GEPLANT',
          werbelaufzeit: { minuten: 15 },
          filmtitel: { titel: 'Backend-Film' },
          filmlaufzeit: { minuten: 120 },
          unterbrechungen: {},
        },
      ],
    });

    expect(ergebnis).toEqual([
      {
        filmvorfuehrungId: 'b6f7d8f0-04e6-4f97-aeba-df4b013d65f2',
        filmtitel: 'Backend-Film',
        filmlaufzeit: 120,
        geplanterBeginn: '2026-12-09T18:00:00',
        tatsaechlicherBeginn: null,
        geplantesEnde: '2026-12-09T20:00:00',
        saal: 'Kleiner Saal',
        status: 'GEPLANT',
        werbelaufzeitMinuten: 15,
        unterbrechungen: {},
      },
    ]);
  });

  // Unterbrechungs Test
  // - Richtiger URL-Pfad
  // - POST-Request ohne Request-Body
  // - Korrekte Verarbeitung der simulierten Backend-Antwort
  // - Unterbrechungsende wird auf null gesetzt
  it('unterbricht eine Filmvorführung und verarbeitet die Backend-Antwort', () => {
    const vorfuehrungId = 'film-1';
    const ergebnis = jasmine.createSpy('ergebnis');

    service.unterbrecheFilmvorfuehrung(vorfuehrungId)
      .subscribe(ergebnis);

    const anfrage = httpMock.expectOne(
      `/api/intern/filmvorfuehrung/${vorfuehrungId}/unterbrechen`
    );

    expect(anfrage.request.method).toBe('POST');
    expect(anfrage.request.body).toBeNull();

    // Backend-Antwort simulieren
    anfrage.flush({
      vorfuehrungId: { uuid: vorfuehrungId },
      unterbrechungId: { uuid: 'pause-1' },
      unterbrechungsbeginn: { zeitpunkt: '2026-12-09T18:30:00' }
    }, { status: 201, statusText: 'Created' });

    // Verarbeitung der Antwort prüfen
    expect(ergebnis).toHaveBeenCalledOnceWith({
      unterbrechungId: { uuid: 'pause-1' },
      unterbrechungsbeginn: { zeitpunkt: '2026-12-09T18:30:00' },
      unterbrechungsende: null
    });
  });

  //prüft also den Frontend-Service-Vertrag: URL, HTTP-Methode, Request-Body und Weitergabe der Antwort
  it('setzt eine Filmvorführung fort und gibt die Backend-Antwort zurück', () => {
    const vorfuehrungId = 'film-1';
    const unterbrechungId = 'pause-1';
    //merkt sich, ob und mit welchem Wert die Antwort beim Subscriber ankommt
    const ergebnis = jasmine.createSpy('ergebnis');

    service
      .setzeFilmvorfuehrungFort(vorfuehrungId, unterbrechungId)
      .subscribe(ergebnis);

    const anfrage = httpMock.expectOne(
      `/api/intern/filmvorfuehrung/${vorfuehrungId}/${unterbrechungId}/fortsetzen`
    );

    expect(anfrage.request.method).toBe('POST');
    expect(anfrage.request.body).toBeNull();
    //simulierte BE-Antwort mit UnterbrechungId und Unterbrechungsende
    const antwort = {
      unterbrechungId: { uuid: unterbrechungId },
      unterbrechungsende: { zeitpunkt: '2026-12-30T18:45:00' },
    };
    //liefert simulierte Antwort zurück an Service, der sie an Subscriber weitergibt
    anfrage.flush(antwort, { status: 201, statusText: 'Created' });
    // prüft, ob die simulierte Antwort genau einmal beim Subscriber angekommen ist
    expect(ergebnis).toHaveBeenCalledOnceWith(antwort);
  });
}); // describe -Block