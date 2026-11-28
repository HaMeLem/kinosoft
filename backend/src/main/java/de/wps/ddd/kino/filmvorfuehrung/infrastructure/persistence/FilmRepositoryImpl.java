package de.wps.ddd.kino.filmvorfuehrung.infrastructure.persistence;

import de.wps.ddd.kino.filmvorfuehrung.domain.film.Film;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.FilmId;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.FilmRepository;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.persistence.mappers.FilmEntityMapper;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.persistence.repositories.FilmJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class FilmRepositoryImpl implements FilmRepository
{
    private final FilmJpaRepository repository;
    private final FilmEntityMapper mapper;

    @Override
    public Optional<Film> hole(FilmId id) {
        return repository.findById(id.uuid())
                .map(mapper::toDomain);
    }

    // behelf wenn FilmId noch nicht existiert, Eindeutigkeit kann nicht garrantiert werden
    // daher ersten Treffer zurückgeben
    @Override
    public Optional<Film> holeFilmUeberTitel(String titel) {
        return repository.findFirstByFilmtitel(titel)
                .map(mapper::toDomain);
    }

    @Override
    public List<Film> fuegeFilmeHinzu(List<Film> filme) {
        return repository.saveAll(
                        filme.stream()
                                .map(mapper::toEntity)
                                .toList())
                .stream()
                .map(mapper::toDomain)
                .toList();
    }
}
