package de.wps.ddd.kino.filmvorfuehrung.infrastructure.web;

import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.UnterbrechungId;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.Unterbrechungsbeginn;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.VorfuehrungId;

public record VorfuehrungUnterbrechenResponseDto (
    VorfuehrungId vorfuehrungId,
    UnterbrechungId unterbrechungId,
    Unterbrechungsbeginn unterbrechungsbeginn
){}