package de.wps.ddd.kino.filmvorfuehrung.application;

import de.wps.ddd.kino.filmvorfuehrung.domain.FilmvorfuehrungRepository;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.Unterbrechung;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.Unterbrechungsbeginn;
import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.Unterbrechungsende;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.VorfuehrungId;

import org.jmolecules.ddd.annotation.Service;

@Service
public class UnterbrechungService {

     private final FilmvorfuehrungRepository filmvorfuehrungRepository;

     public UnterbrechungService(FilmvorfuehrungRepository filmvorfuehrungRepository) {
          this.filmvorfuehrungRepository = filmvorfuehrungRepository;
     }

}
