package de.wps.ddd.kino.filmvorfuehrung.application;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Enthält die Filmvorführungen und die Zeitgrenzen eines Betriebstages.
public record BetriebstagDaten(
        LocalDate datum,
        LocalDateTime oeffnet,
        LocalDateTime schliesst,
        List<FilmvorfuehrungDaten> filmvorfuehrungen
) {
}