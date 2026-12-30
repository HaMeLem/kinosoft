import { ComponentFixture, TestBed } from '@angular/core/testing';

import { FilmvorfuehrungKachel } from './filmvorfuehrung-kachel';
import { FilmvorfuehrungDto } from '../dtos/filmvorfuehrungDto';

describe('FilmvorfuehrungKachel', () => {
  let component: FilmvorfuehrungKachel;
  let fixture: ComponentFixture<FilmvorfuehrungKachel>;

  const JETZT = new Date(2026, 10, 23, 12, 0, 0);

  function filmErstellen(sekunden: number, tatsaechlicherBeginn: string | null = null): FilmvorfuehrungDto {
    const beginn = new Date(JETZT.getTime() + sekunden * 1000);
    const ende = new Date(beginn.getTime() + 2 * 60 * 60 * 1000);

    return {
      filmvorfuehrungId: 'test-1',
      filmtitel: 'Film A',
      filmlaufzeit: 105,
      geplanterBeginn: beginn.toISOString(),
      geplantesEnde: ende.toISOString(),
      tatsaechlicherBeginn,
      saal: 'Kleiner Saal',
      status: 'GEPLANT',
      werbelaufzeitMinuten: 15,
      unterbrechungen: {},
    };
  }

  function filmSetzen(sekunden: number) {
    component.filmvorfuehrung = filmErstellen(sekunden);
    component.aktuelleZeit = JETZT;
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FilmvorfuehrungKachel]
    })
    .compileComponents();

    fixture = TestBed.createComponent(FilmvorfuehrungKachel);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
  it('zeigt 10 Minuten als 10:00 an', () => {
    filmSetzen(600);
    expect(component.countdown).toBe('10:00');
  });

  it('zeigt 90 Sekunden als 01:30 an', () => {
    filmSetzen(90);
    expect(component.countdown).toBe('01:30');
  });

  it('rundet die Restzeit auf', () => {
    filmSetzen(1.5);
    expect(component.countdown).toBe('00:02');
  });

  it('zeigt 00:00 genau zum Start', () => {
    filmSetzen(0);
    expect(component.countdown).toBe('00:00');
  });

  it('zeigt die Zeit nach dem Start an', () => {
    filmSetzen(-65);
    expect(component.countdown).toBe('01:05');
  });

  it('zeigt auch mehr als 60 Minuten richtig an', () => {
    filmSetzen(5400);
    expect(component.countdown).toBe('90:00');
  });

  it('zeigt 00:00, wenn keine Vorführung vorhanden ist', () => {
    component.filmvorfuehrung = undefined;
    component.aktuelleZeit = undefined;
    expect(component.countdown).toBe('00:00');
  });

  // Ergänzende Tests für die Anzeige des Werbeblocks
  it('zeigt den Werbeblock mit W bei gesetztem tatsächlichem Beginn', () => {
  component.filmvorfuehrung = filmErstellen(0, JETZT.toISOString());
  fixture.detectChanges();

  const werbeblock = fixture.nativeElement.querySelector('.werbeblock');
  const werbebeschriftung =
  fixture.nativeElement.querySelector('.werbebeschriftung');

  expect(werbeblock).not.toBeNull();
  expect(werbebeschriftung).not.toBeNull();
  expect(werbebeschriftung.textContent.trim()).toBe('W');
  
  //prüft die Farbänderung , ohne Abhängigkeit von der genauer Schreibweise im Browser
  const farbwerte = getComputedStyle(werbeblock).backgroundColor
  .match(/[\d.]+/g)
  ?.map(Number);

expect(farbwerte?.slice(0, 3)).toEqual([209, 184, 234]);
});

it('zeigt keinen Werbeblock ohne tatsächlichen Beginn', () => {
  component.filmvorfuehrung = filmErstellen(0);
  fixture.detectChanges();

  expect(fixture.nativeElement.querySelector('.werbeblock')).toBeNull();
});

it('setzt Beginn und Ende nach dem Start auf tatsächlichen Beginn und berechnetes Ende', () => {
  const tatsaechlicherBeginn = new Date(2026, 10, 23, 13, 15);
  component.filmvorfuehrung = {
    ...filmErstellen(0, tatsaechlicherBeginn.toISOString()),
    filmlaufzeit: 105,
    werbelaufzeitMinuten: 15,
    geplantesEnde: new Date(2026, 10, 23, 14, 0).toISOString(),
  };
  fixture.detectChanges();

  const erwartetesEnde = new Date(2026, 10, 23, 15, 15);
  const zeitText = fixture.nativeElement.querySelector('.kachel-zeit').textContent;

  expect(component.kachelBeginn?.getTime()).toBe(tatsaechlicherBeginn.getTime());
  expect(component.kachelEnde?.getTime()).toBe(erwartetesEnde.getTime());
  expect(component.positionPx).toBe((13 + 15 / 60) * 160);
  expect(component.breitePx).toBe(2 * 160);
  expect(zeitText).toContain('13:15–15:15');
});

  // Tests für die Unterbrechung
  // 1. prüft, ob der Getter unterbrochen bei entsprechendem Status true zurückgibt
  it('erkennt eine unterbrochene Filmvorführung', () => {
    component.filmvorfuehrung = {
      ...filmErstellen(0),
      status: 'UNTERBROCHEN'
    };

    expect(component.unterbrochen).toBe(true);
  });

  // 2. Gibt der Getter bei einer laufenden Vorführung korrekt false zurückgibt.
  it('erkennt eine laufende Filmvorführung als nicht unterbrochen', () => {
    component.filmvorfuehrung = {
      ...filmErstellen(0),
      status: 'LAUFEND'
    };

    expect(component.unterbrochen).toBe(false);
  });

  // 3. Simulieren einer Unterbrechung, die vor fünf Minuten begonnen hat und noch läuft.
  it('berechnet die Dauer einer laufenden Unterbrechung', () => {
    component.aktuelleZeit = JETZT;
    component.filmvorfuehrung = {
      ...filmErstellen(-600),
      status: 'UNTERBROCHEN',
      unterbrechungen: {
        'pause-1': {
          unterbrechungId: { uuid: 'pause-1' },
          unterbrechungsbeginn: {
            zeitpunkt: new Date(JETZT.getTime() - 5 * 60_000).toISOString()
          },
          unterbrechungsende: null
        }
      }
    };

    expect(component.unterbrechungsdauerMs).toBe(300_000);
  });

  // 4. Verschiebung des Filmendes testen
  it('verschiebt das Filmende um die Unterbrechungsdauer', () => {
    const beginn = new Date(JETZT.getTime() - 10 * 60_000);

    component.aktuelleZeit = JETZT;
    component.filmvorfuehrung = {
      ...filmErstellen(-600, beginn.toISOString()),
      status: 'UNTERBROCHEN',
      unterbrechungen: {
        'pause-1': {
          unterbrechungId: { uuid: 'pause-1' },
          unterbrechungsbeginn: {
            zeitpunkt: new Date(JETZT.getTime() - 5 * 60_000).toISOString()
          },
          unterbrechungsende: null
        }
      }
    };

    const erwartetesEnde = new Date(2026, 10, 23, 13, 55);

    expect(component.kachelEnde?.getTime()).toBe(erwartetesEnde.getTime());
  });

  // Position und Breite des Unterbrechungsblocks testen
  it('berechnet Position und Breite des Unterbrechungsblocks korrekt', () => {
    const beginn = new Date(JETZT.getTime() - 30 * 60_000);

    component.aktuelleZeit = JETZT;
    component.filmvorfuehrung = {
      ...filmErstellen(-1800, beginn.toISOString()),
      status: 'UNTERBROCHEN',
      unterbrechungen: {
        'pause-1': {
          unterbrechungId: { uuid: 'pause-1' },
          unterbrechungsbeginn: {
            zeitpunkt: new Date(JETZT.getTime() - 15 * 60_000).toISOString()
          },
          unterbrechungsende: null
        }
      }
    };

    //expect(component.unterbrechungPositionPx).toBe(40);
    expect(component.unterbrechungsbloecke[0].positionPx).toBe(40)
    expect(component.unterbrechungsbloecke[0].breitePx).toBe(40);
    // Sichtbarkeit des Unterbrechungsblocks testen
    fixture.detectChanges();

    const unterbrechungsblock =
      fixture.nativeElement.querySelector('.unterbrechungsblock');

    expect(unterbrechungsblock).not.toBeNull();
  });

  // Keine Anzeige bei laufender Vorstellung
  it('zeigt keinen Unterbrechungsblock bei laufender Vorführung', () => {
    component.aktuelleZeit = JETZT;
    component.filmvorfuehrung = {
      ...filmErstellen(0, JETZT.toISOString()),
      status: 'LAUFEND'
    };

    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.unterbrechungsblock'))
      .toBeNull();
  });

  it('zeigt eine abgeschlossene Unterbrechung auch nach dem Fortsetzen an', () => {
  const filmBeginn = new Date(JETZT.getTime() - 30 * 60_000);
  const pauseBeginn = new Date(JETZT.getTime() - 15 * 60_000);
  const pauseEnde = new Date(JETZT.getTime() - 10 * 60_000);

  component.aktuelleZeit = JETZT;
  component.filmvorfuehrung = {
    ...filmErstellen(-1800, filmBeginn.toISOString()),
    status: 'LAUFEND',
    unterbrechungen: {
      'pause-1': {
        unterbrechungId: { uuid: 'pause-1' },
        unterbrechungsbeginn: { zeitpunkt: pauseBeginn.toISOString() },
        unterbrechungsende: { zeitpunkt: pauseEnde.toISOString() },
      },
    },
  };

  fixture.detectChanges();

  expect(component.unterbrechungsbloecke.length).toBe(1);
  expect(component.unterbrechungsbloecke[0].positionPx).toBeCloseTo(40);
  expect(component.unterbrechungsbloecke[0].breitePx).toBeCloseTo(5 / 60 * 160);
  expect(fixture.nativeElement.querySelector('.unterbrechungsblock')).not.toBeNull();
});

  // prüft, dass nach zwei Minuten sowohl der Pausenblock als auch die Filmkachel länger sind und sich das Filmende verschiebt
  it('verlängert eine laufende Unterbrechung und die Kachel mit der Zeit', () => {
  const filmBeginn = new Date(JETZT.getTime() - 10 * 60_000);
  const pauseBeginn = new Date(JETZT.getTime() - 5 * 60_000);

  component.aktuelleZeit = JETZT;
  component.filmvorfuehrung = {
    ...filmErstellen(-10 * 60, filmBeginn.toISOString()),
    status: 'UNTERBROCHEN',
    unterbrechungen: {
      'pause-1': {
        unterbrechungId: { uuid: 'pause-1' },
        unterbrechungsbeginn: { zeitpunkt: pauseBeginn.toISOString() },
        unterbrechungsende: null,
      },
    },
  };

  const pauseBreiteVorher = component.unterbrechungsbloecke[0].breitePx;
  const kachelBreiteVorher = component.breitePx;
  const filmEndeVorher = component.kachelEnde!.getTime();

  component.aktuelleZeit = new Date(JETZT.getTime() + 2 * 60_000);

  const erwarteteZusaetzlicheBreite = (2 / 60) * 160;
 
  expect(component.unterbrechungsbloecke[0].breitePx - pauseBreiteVorher)
    .toBeCloseTo(erwarteteZusaetzlicheBreite);
  expect(component.breitePx - kachelBreiteVorher)
    .toBeCloseTo(erwarteteZusaetzlicheBreite);
  expect(component.kachelEnde!.getTime() - filmEndeVorher)
    .toBe(2 * 60_000);
});

});
