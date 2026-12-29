import {UnterbrechungDto} from './unterbrechungDto';

/**
 * DTO zum Übertragen der Filmvorführung aus dem Backend.
 * Status und Saal können ggf auch als Enum dargestellt werden.
 */
export interface FilmvorfuehrungDto {
  filmvorfuehrungId: string;
  filmtitel: string;
  filmlaufzeit: number;
  geplanterBeginn: string;
  geplantesEnde: string;
  tatsaechlicherBeginn: string | null;
  //Unterbrechungen: number;
  unterbrechungen: Record<string, UnterbrechungDto>;
  saal: string;
  status: string;
  werbelaufzeitMinuten: number;
}
