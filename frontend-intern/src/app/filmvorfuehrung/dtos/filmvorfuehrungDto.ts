/**
 * DTO zum Übertragen der Filmvorführung aus dem Backend.
 * Status und Saal können ggf auch als Enum dargestellt werden.
 */
export interface FilmvorfuehrungDto {
  filmvorfuehrungId: number;
  filmtitel: string;
  geplanterBeginn: string;
  geplantesEnde: string;
  // geplantes Ende kommt glaube ich weg, stattdessen:
  tatsaechlicherBeginn: string;
  filmlaufzeit: number;
  //Unterbrechungen: number;
  saal: string;
  status: string;
  werbelaufzeitMinuten: number;
}
