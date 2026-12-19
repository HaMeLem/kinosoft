import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Auth } from '../auth/auth';
import { Header } from '../shared/header/header';
import { LogoutDialog } from '../shared/logout-dialog/logout-dialog';

@Component({
  selector: 'app-startseite',
  imports: [Header, LogoutDialog, RouterLink],
  templateUrl: './startseite.html',
  styleUrl: './startseite.css',
})
export class Startseite {
  readonly auth = inject(Auth);
  readonly abmeldungOffen = signal(false);
}
