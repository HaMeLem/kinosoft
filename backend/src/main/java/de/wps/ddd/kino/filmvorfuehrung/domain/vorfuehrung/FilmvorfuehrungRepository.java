package de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung;

import java.util.Optional;

public interface FilmvorfuehrungRepository {
    void speichere(Filmvorfuehrung filmvorfuehrung);
    Optional<Filmvorfuehrung> hole(VorfuehrungId id);
}
