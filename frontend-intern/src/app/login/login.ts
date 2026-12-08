import { Component, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Auth } from '../auth/auth';

@Component({
  selector: 'app-login',
  imports: [FormsModule],
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class Login {
  private readonly auth = inject(Auth);
  private readonly router = inject(Router);

  benutzername = '';
  passwort = '';
  fehlermeldung = '';

  anmelden(): void {
    this.fehlermeldung = '';

    if (!this.benutzername.trim() || !this.passwort.trim()) {
      this.fehlermeldung = 'Bitte Benutzername und Passwort eingeben.';
      return;
    }

    this.auth.anmelden(this.benutzername.trim(), this.passwort).subscribe({
      next: (benutzer) => {
        const ziel = benutzer.authorities.includes('EINLASSKONTROLLE')
          ? '/scanner'
          : '/saaluebersicht';
        void this.router.navigateByUrl(ziel);
      },
      error: (fehler: HttpErrorResponse) => {
        this.fehlermeldung = fehler.status === 401
          ? 'Benutzername oder Passwort ist falsch.'
          : 'Anmeldung momentan nicht möglich. Bitte versuche es erneut.';
      },
    });
  }
}
