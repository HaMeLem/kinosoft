package de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung;

import lombok.Getter;

import java.time.LocalDateTime;

import org.jmolecules.ddd.annotation.Entity;
import org.jmolecules.ddd.annotation.Identity;
import org.springframework.cglib.core.Local;

@Entity 
@Getter
public class Unterbrechung {
    @Identity private final UnterbrechungId unterbrechungId;
    private final Unterbrechungsbeginn unterbrechungsbeginn;
    private Unterbrechungsende unterbrechungsende;

    public Unterbrechung(
        UnterbrechungId unterbrechungId,
        Unterbrechungsbeginn unterbrechungsbeginn) {
            this.unterbrechungId = unterbrechungId;
            this.unterbrechungsbeginn = unterbrechungsbeginn;
            this.unterbrechungsende = null;
    }

    // Neue Unterbrechung mit Beginn anlegen
    public Unterbrechung() {
        this.unterbrechungId = UnterbrechungId.neu();
        this.unterbrechungsbeginn = new Unterbrechungsbeginn(LocalDateTime.now());
        this.unterbrechungsende = null;
    }

    // Rekonstruiere eine Unterbrechung mit Beginn und Ende bei Mapping aus der Datenbank
    public static Unterbrechung rekonstruiere(
        UnterbrechungId unterbrechungId,
        Unterbrechungsbeginn unterbrechungsbeginn,
        Unterbrechungsende unterbrechungsende) {
            var unterbrechung = new Unterbrechung(unterbrechungId, unterbrechungsbeginn);
            unterbrechung.unterbrechungsende = unterbrechungsende;
            return unterbrechung;
    }

    // Beendete Unterbrechung speichern
    public void speichereUnterbrechungsende() {
            this.unterbrechungsende = new Unterbrechungsende(LocalDateTime.now());
    }
}