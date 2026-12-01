package de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung;

import java.util.Optional;

import java.util.Optional;

public interface FilmvorfuehrungRepository {
    void fuegeVorfuehrungHinzu(Filmvorfuehrung filmvorfuehrung);
    Optional<Filmvorfuehrung> hole(VorfuehrungId id);
}
