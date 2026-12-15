/**
 * DTO zum Übertragen der Filmvorführung aus dem Backend.
 * Status und Saal können ggf auch als Enum dargestellt werden.
 */
export interface FilmvorfuehrungDto {
  filmvorfuehrungId: string;
  filmtitel: string;
  geplanterBeginn: string;
  geplantesEnde: string;
  // geplantes Ende kommt glaube ich weg, stattdessen:
  tatsaechlicherBeginn: string;
  /* auskommentiert beim Merge von dev in feature/us4.2
  tatsaechlicherBeginn: string | null; */
  filmlaufzeit: number;
  //Unterbrechungen: number;
  saal: string;
  status: string;
  werbelaufzeitMinuten: number;
}
