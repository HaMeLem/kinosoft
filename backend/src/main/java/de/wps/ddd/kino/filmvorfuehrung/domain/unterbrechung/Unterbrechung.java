package de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung;

import lombok.Getter;
import org.jmolecules.ddd.annotation.Entity;
import org.jmolecules.ddd.annotation.Identity;

@Entity 
@Getter
public class Unterbrechung {
    @Identity private final UnterbrechungId unterbrechungId;
    private final Unterbrechungsbeginn unterbrechungsbeginn;
    private Unterbrechungsende unterbrechungsende;

    // Unterbrechungsbeginn
    public Unterbrechung(
        UnterbrechungId unterbrechungId,
        Unterbrechungsbeginn unterbrechungsbeginn) {
            this.unterbrechungId = unterbrechungId;
            this.unterbrechungsbeginn = unterbrechungsbeginn;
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
    public void unterbrechungsendeSpeichern(
        Unterbrechungsende unterbrechungsende) {
            this.unterbrechungsende = unterbrechungsende;
    }
}