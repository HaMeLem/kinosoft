package de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import de.wps.ddd.kino.common.error.GeschaeftsregelVerletzt;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.Film;
import de.wps.ddd.kino.filmvorfuehrung.domain.film.Filmlaufzeit;
import org.jmolecules.ddd.annotation.AggregateRoot;
import org.jmolecules.ddd.annotation.Entity;
import org.jmolecules.ddd.annotation.Identity;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import de.wps.ddd.kino.filmvorfuehrung.domain.film.FilmId;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.Unterbrechung;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.UnterbrechungId;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.Unterbrechungsbeginn;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.Unterbrechungsende;
import lombok.Getter;

@AggregateRoot
@Entity  
@Getter
public class Filmvorfuehrung {

    @Identity private final VorfuehrungId id;
    private final GeplanterBeginn geplanterBeginn;
    private TatsaechlicherBeginn tatsaechlicherBeginn;
    private Saal saal;
    private Status status;
    private final Werbelaufzeit werbelaufzeit = new Werbelaufzeit(15); // Die Werbung dauert immmer 15 Minuten
    private final FilmId filmId;
    private Map<UnterbrechungId,Unterbrechung> unterbrechungen = new HashMap<>();

    public Filmvorfuehrung(
        VorfuehrungId id,
        GeplanterBeginn geplanterBeginn,
        TatsaechlicherBeginn tatsaechlicherBeginn,
        Saal saal,
        Status status,
        FilmId filmId,
        Map<UnterbrechungId,Unterbrechung> unterbrechungen) {
            this.id = id;
            this.geplanterBeginn = geplanterBeginn;
            this.tatsaechlicherBeginn = tatsaechlicherBeginn;
            this.saal = saal;
            this.status = status;
            this.filmId = filmId;
            this.unterbrechungen = unterbrechungen;
    } 

    // Konstruktor für neue Filmvorführungen aus dem Wochenplanimport
    public Filmvorfuehrung(
        VorfuehrungId id,
        GeplanterBeginn geplanterBeginn,
        Saal saal,
        FilmId filmId){
            this.id = id;
            this.geplanterBeginn = geplanterBeginn;
            this.tatsaechlicherBeginn = null;
            this.saal = saal;
            this.status = Status.GEPLANT;
            this.filmId = filmId;
            this.unterbrechungen = null;
    }

    public LocalDateTime geplantesEnde(Filmlaufzeit filmlaufzeit) {
        LocalDateTime beginn =  this.geplanterBeginn.zeitpunkt();
        return beginn.plusMinutes(filmlaufzeit.minuten() + this.werbelaufzeit.minuten());
    }
    
    public void starte(TatsaechlicherBeginn beginn) {
        // Prüfe, ob tatsächlicher Beginn not null ist
        Objects.requireNonNull(beginn, "beginn");

        // Nur wenn Status "geplant" ist kann gestartet werden
        // -> ggf anpassen, wenn andere Use Cases hinzukommen
        GeschaeftsregelVerletzt.wenn(
                status != Status.GEPLANT,
                "Filmvorführung kann nur im Status GEPLANT gestartet werden"
        );

        // Beginn und Status setzen
        this.tatsaechlicherBeginn = beginn;
        this.status = Status.LAUFEND;
    }
 
    /* --------------- Unterbrechungen --------------- */
    public Unterbrechung unterbrecheFilmvorfuehrung(){
        if(this.status == Status.GEPLANT) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, 
                "Vorfuehrung (Id: " + this.id + ") hat noch nicht begonnen. Es kann noch keine Unterbrechung angelegt werden.");
        }
        if(this.status == Status.BEENDET) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, 
                "Vorfuehrung (Id: " + this.id + ") ist bereits beendet. Es kann keine Unterbrechung mehr angelegt werden.");
        }
        if(this.status == Status.BEENDET) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, 
                "Vorfuehrung (Id: " + this.id + ") wurde abgebrochen. Es kann keine Unterbrechung mehr angelegt werden.");
        }
        if(this.status == Status.UNTERBROCHEN) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, 
                "Vorfuehrung (Id: " + this.id + ") ist unterbrochen. Es kann keine weitere Unterbrechung angelegt werden.");
        }
        // Legt neue Unterbrechung an
        Unterbrechung unterbrechung = new Unterbrechung();
        this.unterbrechungen.put(unterbrechung.getUnterbrechungId(), unterbrechung);
        this.status = Status.UNTERBROCHEN;
        return unterbrechung;
    }

    public Unterbrechungsende setzeFilmvorfuehrungFort(UnterbrechungId unterbrechungId){
        if(this.status == Status.GEPLANT) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, 
                "Vorfuehrung (Id: " + this.id + ") hat noch nicht begonnen.");
        }
        if(this.status == Status.BEENDET) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, 
                "Vorfuehrung (Id: " + this.id + ") ist bereits beendet.");
        }
        if(this.status == Status.BEENDET) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, 
                "Vorfuehrung (Id: " + this.id + ") wurde abgebrochen und kann nicht fortgesetzt werden.");
        }
        if(this.status == Status.LAUFEND) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, 
                "Vorfuehrung (Id: " + this.id + ") ist nicht unterbrochen.");
        }
        // Prüft, ob es eine Unterbrechung mit der UnterbrechungId gibt
        if(!(this.unterbrechungen.containsKey(unterbrechungId))) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, 
                "Unterbrechung mit der ID " + unterbrechungId + " nicht vorhanden");
        }
        /* Speichert Unterbrechungsende, ändert Vorführungsstatus und
        prüft, dass die Unterbrechung nicht schon ein Unterbrechungsende hat */
        Unterbrechung unterbrechung = unterbrechungen.get(unterbrechungId);
        if((unterbrechung.getUnterbrechungsende()) == null) {
            unterbrechung.speichereUnterbrechungsende();
        } else {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, 
                "Unterbrechung mit der ID " + unterbrechungId + " hat bereits einen Endzeitpunkt");
        }
        this.unterbrechungen.put(unterbrechung.getUnterbrechungId(), unterbrechung);
        this.status = Status.LAUFEND;
        return unterbrechung.getUnterbrechungsende();
    } 
}