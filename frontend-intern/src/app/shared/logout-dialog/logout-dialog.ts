import { Component, inject, output, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Auth } from '../../auth/auth';

@Component({
  selector: 'app-logout-dialog',
  imports: [],
  templateUrl: './logout-dialog.html',
  styleUrl: './logout-dialog.css',
})
export class LogoutDialog {
  private readonly auth = inject(Auth);
  private readonly router = inject(Router);

  readonly schliessen = output<void>();
  readonly fehlermeldung = signal('');

  abmelden(): void {
    this.fehlermeldung.set('');
    this.auth.abmelden().subscribe({
      next: () => void this.router.navigateByUrl('/'),
      error: () =>
        this.fehlermeldung.set('Abmeldung momentan nicht möglich. Bitte erneut versuchen.'),
    });
  }
}
