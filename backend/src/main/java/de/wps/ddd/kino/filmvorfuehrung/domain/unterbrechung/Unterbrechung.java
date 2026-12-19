package de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung;

import lombok.Getter;

import java.time.LocalDateTime;

import org.jmolecules.ddd.annotation.Entity;
import org.jmolecules.ddd.annotation.Identity;
import org.springframework.cglib.core.Local;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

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
        // Ende darf noch nicht gesetzt sein
        if((this.unterbrechungsende) != null) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, 
                "Unterbrechung mit der ID " + this.unterbrechungId + " hat bereits einen Endzeitpunkt");
        }
        // Ende darf nicht vor Beginn liegen
        LocalDateTime beginn = this.unterbrechungsbeginn.zeitpunkt();
        LocalDateTime ende = LocalDateTime.now();
        if(!(beginn.isBefore(ende))) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, 
                "Unterbrechungsbeginn darf nicht vor dem Unterbrechungsende liegen (UnterbrechungId: " + this.unterbrechungId);
        }          
        // speichert das Ende  
        this.unterbrechungsende = new Unterbrechungsende(ende);
    }
}