package de.wps.ddd.kino.filmvorfuehrung.infrastructure.web;

import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.UnterbrechungId;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.Unterbrechungsende;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.VorfuehrungId;

public record VorfuehrungFortsetzenRequestDto (
    VorfuehrungId vorfuehrungId,
    UnterbrechungId unterbrechungId,
    Unterbrechungsende unterbrechungsende
){}
