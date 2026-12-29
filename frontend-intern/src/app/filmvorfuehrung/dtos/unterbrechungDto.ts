
 // DTO zum Übertragen der Unterbrechung aus dem Backend.

 export interface UnterbrechungDto {
   unterbrechungId: { uuid: string };
   unterbrechungsbeginn: { zeitpunkt: string };
   unterbrechungsende: { zeitpunkt: string } | null;    // Null ist wichtig, weil eine laufende unterbrechung noch kein Ende hat
 }
