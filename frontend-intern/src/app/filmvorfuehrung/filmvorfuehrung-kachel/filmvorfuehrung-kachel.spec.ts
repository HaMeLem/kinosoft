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
  expect(werbeblock).not.toBeNull();
  expect(werbeblock.textContent.trim()).toBe('W');
  //prüft die Farbänderung , ohne Abhängigkeit von der genauer Schreibweise im Browser
  const farbwerte = getComputedStyle(werbeblock).backgroundColor
  .match(/[\d.]+/g)
  ?.map(Number);

expect(farbwerte?.slice(0, 3)).toEqual([197, 174, 227]);
expect(farbwerte?.[3]).toBeCloseTo(128 / 255, 2);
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
});
