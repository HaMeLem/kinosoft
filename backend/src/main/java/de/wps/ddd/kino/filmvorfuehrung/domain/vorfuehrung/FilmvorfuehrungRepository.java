package de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface FilmvorfuehrungRepository {

    void speichere(Filmvorfuehrung filmvorfuehrung);

    Optional<Filmvorfuehrung> hole(VorfuehrungId id);

    // Lädt Vorführungen, deren geplanter Beginn
    // innerhalb des angegebenen Zeitraums liegt.
    List<Filmvorfuehrung> holeImZeitraum(
            LocalDateTime beginnInklusive,
            LocalDateTime endeExklusive
    );
}
