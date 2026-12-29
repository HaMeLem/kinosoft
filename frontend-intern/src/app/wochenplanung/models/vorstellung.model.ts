import { Film } from './film.model';
import { Spielzeit } from './spielzeit.model';
import { Werbeblock } from './werbeblock.model';

export interface Vorstellung {
  id: string;
  film: Film;
  werbeblock: Werbeblock;
  spielzeiten: Spielzeit[];
}
