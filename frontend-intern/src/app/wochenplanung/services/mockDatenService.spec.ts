import { mockVorstellungen } from './mockDatenService';

describe('Wochenplanung Mockdaten', () => {
  it('kombiniert nur Werbeblöcke mit gleicher oder niedrigerer FSK als der Film', () => {
    expect(mockVorstellungen.every(
      (vorstellung) => vorstellung.werbeblock.fsk <= vorstellung.film.fsk,
    )).toBeTrue();
    expect(mockVorstellungen.some(
      (vorstellung) => vorstellung.werbeblock.fsk === vorstellung.film.fsk,
    )).toBeTrue();
    expect(mockVorstellungen.some(
      (vorstellung) => vorstellung.werbeblock.fsk < vorstellung.film.fsk,
    )).toBeTrue();
  });

  it('verwendet eindeutige UUIDs für Filme, Werbeblöcke, Vorstellungen und Spielzeiten', () => {
    const uuidMuster = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;
    const filme = [...new Map(mockVorstellungen.map((vorstellung) => [
      vorstellung.film.id,
      vorstellung.film,
    ])).values()];
    const werbebloecke = [...new Map(mockVorstellungen.map((vorstellung) => [
      vorstellung.werbeblock.id,
      vorstellung.werbeblock,
    ])).values()];
    const ids = {
      filme: filme.map((film) => film.id),
      werbebloecke: werbebloecke.map((werbeblock) => werbeblock.id),
      vorstellungen: mockVorstellungen.map((vorstellung) => vorstellung.id),
      spielzeiten: mockVorstellungen.flatMap((vorstellung) =>
        vorstellung.spielzeiten.map((spielzeit) => spielzeit.id),
      ),
    };

    for (const typIds of Object.values(ids)) {
      expect(typIds.every((id) => uuidMuster.test(id))).toBeTrue();
      expect(new Set(typIds).size).toBe(typIds.length);
    }
  });

  it('enthält nur zwei bereits geplante Spielzeiten innerhalb der aktuellen Woche', () => {
    const spielzeiten = mockVorstellungen.flatMap((vorstellung) => vorstellung.spielzeiten);
    const montag = new Date();
    montag.setHours(0, 0, 0, 0);
    montag.setDate(montag.getDate() - ((montag.getDay() + 6) % 7));
    const folgenderMontag = new Date(montag);
    folgenderMontag.setDate(folgenderMontag.getDate() + 7);

    expect(spielzeiten.length).toBe(2);
    expect(mockVorstellungen.filter((vorstellung) => vorstellung.spielzeiten.length === 0).length)
      .toBe(mockVorstellungen.length - spielzeiten.length);
    expect(spielzeiten.every(
      (spielzeit) => spielzeit.geplanterStart >= montag && spielzeit.geplanterStart < folgenderMontag,
    )).toBeTrue();
  });
});
