package de.wps.ddd.kino.filmvorfuehrung.domain.film;

import java.util.List;
import java.util.Optional;

public interface FilmRepository {
    List<Film> fuegeFilmeHinzu(List<Film> filme);
    Optional<Film> hole(FilmId id);
}
