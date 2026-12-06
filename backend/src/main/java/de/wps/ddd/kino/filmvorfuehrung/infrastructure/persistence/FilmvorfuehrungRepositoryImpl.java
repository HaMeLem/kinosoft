package de.wps.ddd.kino.filmvorfuehrung.infrastructure.persistence;

import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.Filmvorfuehrung;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.FilmvorfuehrungRepository;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.VorfuehrungId;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.persistence.mappers.FilmvorfuehrungEntityMapper;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.persistence.repositories.FilmJpaRepository;
import de.wps.ddd.kino.filmvorfuehrung.infrastructure.persistence.repositories.FilmvorfuehrungJpaRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class FilmvorfuehrungRepositoryImpl implements FilmvorfuehrungRepository {
    private final FilmvorfuehrungJpaRepository repository;
    private final FilmJpaRepository filmRepository;
    private final FilmvorfuehrungEntityMapper mapper;

    @Transactional(readOnly = true)
    @Override
    public Optional<Filmvorfuehrung> hole(VorfuehrungId id) {
        return repository.findById(id.uuid())
                .map(mapper::toDomain);
    }

    // wird für das initiale Befüllen der DB nach Wochenplan-Import verwendet,
    // als auch für das Überschreiben von bestehenden Vorführungen
    @Transactional
    @Override
    public void speichere(Filmvorfuehrung filmvorfuehrung) {
        var filmId = filmvorfuehrung.getFilmId().uuid();
        var film = filmRepository.findById(filmId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Film nicht gefunden: " + filmId));

        repository.save(mapper.toEntity(filmvorfuehrung, film));
    }


    @Override
    @Transactional(readOnly = true)
    public List<Filmvorfuehrung> holeImZeitraum(
            LocalDateTime beginnInklusive,
            LocalDateTime endeExklusive) {

        // Filmvorführungen anhand ihres geplanten Beginns laden.
        return repository.findeImZeitraum(
                        beginnInklusive,
                        endeExklusive
                ).stream()
                .map(mapper::toDomain)
                .toList();
    }




}
