package de.wps.ddd.kino.nutzerverwaltung;

/**
 * Fachliche Berechtigungen der internen Anwendung.
 * Die Namen werden als Spring-Security-Authorities und im Frontend verwendet.
 */
public enum Berechtigung {
    EINLASSKONTROLLE,
    FILMVORFUEHRUNG,
    WOCHENPLANUNG
}
