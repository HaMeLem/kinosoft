package de.wps.ddd.kino.filmvorfuehrung.infrastructure.web;

import de.wps.ddd.kino.filmvorfuehrung.domain.unterbrechung.UnterbrechungId;
import de.wps.ddd.kino.filmvorfuehrung.domain.vorfuehrung.VorfuehrungId;

public record UnterbrechungResponseDto (
    VorfuehrungId vorfuehrungId,
    UnterbrechungId unterbrechungId
){}

// Derzeit ist das DTO noch als Response für den BEginn und das Abschließen einer Unterbrechung gedacht.
// Tatsächlich sollen aber bei Responses immer noch die jeweilige Uhrzeit mitgegeben werden.
// Daher muss es später in zwei Response DTOs aufgeteilt werden, die dann jeweils die Uhrzeit mitliefern.
