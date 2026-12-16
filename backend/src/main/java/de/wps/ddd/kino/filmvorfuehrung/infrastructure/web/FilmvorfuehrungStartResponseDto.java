package de.wps.ddd.kino.filmvorfuehrung.infrastructure.web;

import java.time.LocalDateTime;

public record FilmvorfuehrungStartResponseDto(
        LocalDateTime tatsaechlicherBeginn
) {
}