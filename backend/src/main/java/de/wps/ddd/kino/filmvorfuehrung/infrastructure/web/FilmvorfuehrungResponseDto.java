package de.wps.ddd.kino.filmvorfuehrung.infrastructure.web;

import java.time.LocalDateTime;
import java.util.Map;

import de.wps.ddd.kino.filmvorfuehrung.domain.film.Filmlaufzeit;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.Filmtitel;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.Unterbrechung;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.UnterbrechungId;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.GeplanterBeginn;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.Saal;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.Status;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.TatsaechlicherBeginn;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.VorfuehrungId;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.Werbelaufzeit;

public record FilmvorfuehrungResponseDto(
    VorfuehrungId id,
    GeplanterBeginn geplanterBeginn,
    TatsaechlicherBeginn tatsaechlicherBeginn,
    LocalDateTime geplantesEnde,
    Saal saal,
    Status status,
    Werbelaufzeit werbelaufzeit,
    Filmtitel filmtitel,
    Filmlaufzeit filmlaufzeit,
    Map<UnterbrechungId,Unterbrechung> unterbrechungen
){}