/**
 * DTO zum Übertragen der Filmvorführung aus dem Backend.
 * Status und Saal können ggf auch als Enum dargestellt werden.
 */
export interface FilmvorfuehrungDto {
  filmvorfuehrungId: string;
  filmtitel: string;
  filmlaufzeit: number;
  geplanterBeginn: string;
  tatsaechlicherBeginn: string | null;
  saal: string;
  status: string;
}
