import { Location } from '@angular/common';
import { Component, inject } from '@angular/core';

@Component({
  selector: 'app-zugriff-verweigert',
  templateUrl: './zugriff-verweigert.html',
  styleUrl: './zugriff-verweigert.css',
})
export class ZugriffVerweigert {
  private readonly location = inject(Location);

  zurueck(): void {
    this.location.back();
  }
}
