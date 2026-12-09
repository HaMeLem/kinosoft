package de.wps.ddd.kino.filmvorfuehrung.infrastructure.persistence.repositories;

import de.wps.ddd.kino.filmvorfuehrung.infrastructure.persistence.model.FilmvorfuehrungEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface FilmvorfuehrungJpaRepository
        extends JpaRepository<FilmvorfuehrungEntity, UUID> {

    // Beginn inklusive, Ende exklusiv.
    // Unterbrechungen werden zusammen mit den Vorführungen geladen.
    // Die Prüfung, dass Filme noch vor Ende des Betriebstages enden, erfolgt im Service
    @Query("""
            SELECT DISTINCT v
            FROM FilmvorfuehrungEntity v
            LEFT JOIN FETCH v.unterbrechungen
            WHERE v.geplanterBeginn >= :beginn
              AND v.geplanterBeginn < :ende
            ORDER BY v.geplanterBeginn
            """)
    List<FilmvorfuehrungEntity> findeImZeitraum(
            @Param("beginn") LocalDateTime beginn,
            @Param("ende") LocalDateTime ende
    );
}
