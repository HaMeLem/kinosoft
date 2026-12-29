import { Film } from '../models/film.model';
import { Spielzeit } from '../models/spielzeit.model';
import { Vorstellung } from '../models/vorstellung.model';
import { Werbeblock } from '../models/werbeblock.model';

// Filmstammdaten aus der Wochenplan-Fixture im Backend.
const guardiansFilm: Film = {
  id: '8f14e45f-ea4c-4f91-b7a2-91cbbd6f4a01',
  titel: 'Guardians of the Lunacy',
  laufzeitMinuten: 95,
  fsk: 6,
};
const fastAndCuriousFilm: Film = {
  id: 'c9f0f895-fb98-4f7a-b89d-12d390a4f302',
  titel: 'The Fast and the Curious',
  laufzeitMinuten: 135,
  fsk: 16,
};
const starBoarsFilm: Film = {
  id: '45c48cce-2e2d-4d9f-9a8a-3d6f1b2c5303',
  titel: 'Star Boars',
  laufzeitMinuten: 125,
  fsk: 12,
};
const backToTheFuturaFilm: Film = {
  id: 'd3d94468-2a1b-4b6e-a4c8-5f903e7d6404',
  titel: 'Back to the Futura',
  laufzeitMinuten: 116,
  fsk: 12,
};
const clownWarsFilm: Film = {
  id: '6512bd43-d9ca-4b6f-bf3f-5f1273b86005',
  titel: 'Clown Wars',
  laufzeitMinuten: 105,
  fsk: 18,
};

// Beispiel-Werbeblöcke für jede vorhandene FSK-Stufe.
const werbeblockFsk6: Werbeblock = {
  id: 'c20ad4d7-6fe9-4e77-9c31-76e55e6d7106',
  sollAnzahl: 4,
  laufzeitMinuten: 15,
  fsk: 6,
};
const werbeblockFsk12: Werbeblock = {
  id: 'c51ce410-c124-4d2e-8d7f-91a65b145107',
  sollAnzahl: 4,
  laufzeitMinuten: 15,
  fsk: 12,
};
const werbeblockFsk16: Werbeblock = {
  id: 'aab32389-893e-4ac0-9b2b-d2d2d4f05108',
  sollAnzahl: 4,
  laufzeitMinuten: 15,
  fsk: 16,
};
const werbeblockFsk18: Werbeblock = {
  id: '9bf31c7f-0626-4d3f-a8d5-7a9c1b2e9109',
  sollAnzahl: 4,
  laufzeitMinuten: 15,
  fsk: 18,
};

// Alle Spielzeiten beziehen sich auf den Montag der aktuellen Woche.
function montagDerAktuellenWoche(): Date {
  const heute = new Date();
  const montag = new Date(heute.getFullYear(), heute.getMonth(), heute.getDate());
  const tageSeitMontag = (montag.getDay() + 6) % 7;
  montag.setDate(montag.getDate() - tageSeitMontag);
  return montag;
}

function spielzeitFuer(
  id: string,
  saal: string,
  montag: Date,
  wochentag: number,
  stunde: number,
  minute: number,
): Spielzeit {
  const geplanterStart = new Date(
    montag.getFullYear(),
    montag.getMonth(),
    montag.getDate() + wochentag,
    stunde,
    minute,
  );
  return { id, geplanterStart, saal };
}

const montag = montagDerAktuellenWoche();

// Jede Vorstellung ist bereits eine konkrete Film-Werbeblock-Kombination.
// Zulässig sind alle Werbeblöcke, deren FSK höchstens der FSK des Films entspricht.
// Nur zwei Kombinationen haben bereits eine Spielzeit; die übrigen sind noch verplanbar.
export const mockVorstellungen: Vorstellung[] = [
  {
    id: 'a87ff679-a2f4-4e98-9c2d-53e4b78b1207',
    film: guardiansFilm,
    werbeblock: werbeblockFsk6,
    spielzeiten: [
      spielzeitFuer('45c48cce-2e2d-4d9f-8a6e-7d3814206712', 'kleiner Saal', montag, 0, 15, 0),
    ],
  },
  {
    id: 'c4ca4238-a0b9-4e77-8f3a-1d6c9b275413',
    film: fastAndCuriousFilm,
    werbeblock: werbeblockFsk12,
    spielzeiten: [],
  },
  {
    id: 'c81e728d-9d4c-4f2e-9a13-5b7c0d864514',
    film: starBoarsFilm,
    werbeblock: werbeblockFsk6,
    spielzeiten: [],
  },
  {
    id: '1679091c-5a88-4fc2-9c19-8b635a6e3409',
    film: starBoarsFilm,
    werbeblock: werbeblockFsk12,
    spielzeiten: [],
  },
  {
    id: 'eccbc87e-4b5d-4d3c-a6e9-2f108c735415',
    film: backToTheFuturaFilm,
    werbeblock: werbeblockFsk6,
    spielzeiten: [],
  },
  {
    id: '8f14e45f-ceea-4b13-a8d4-20b9c36f4510',
    film: backToTheFuturaFilm,
    werbeblock: werbeblockFsk12,
    spielzeiten: [],
  },
  {
    id: 'aab32389-893e-4ac0-9b2b-d2d2d4f05120',
    film: clownWarsFilm,
    werbeblock: werbeblockFsk16,
    spielzeiten: [],
  },
  {
    id: 'c9f0f895-fb98-4124-b2c8-a9d4c17e5611',
    film: clownWarsFilm,
    werbeblock: werbeblockFsk18,
    spielzeiten: [
      spielzeitFuer('d3d94468-2a1b-4b6e-a4c8-5f903e7d6813', 'kleiner Saal', montag, 1, 23, 30),
    ],
  },
];
