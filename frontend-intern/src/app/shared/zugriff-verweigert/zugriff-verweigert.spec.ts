import { Location } from '@angular/common';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideLocationMocks } from '@angular/common/testing';
import { ZugriffVerweigert } from './zugriff-verweigert';

describe('ZugriffVerweigert', () => {
  let fixture: ComponentFixture<ZugriffVerweigert>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ZugriffVerweigert],
      providers: [provideLocationMocks()],
    }).compileComponents();

    fixture = TestBed.createComponent(ZugriffVerweigert);
    fixture.detectChanges();
  });

  it('zeigt die Meldung und einen Zurück-Button', () => {
    expect(fixture.nativeElement.textContent).toContain('Zugriff verweigert');
    expect(fixture.nativeElement.querySelector('button')?.textContent).toContain('Zurück');
  });

  it('geht beim Klick auf Zurück zur vorherigen Seite', () => {
    const location = TestBed.inject(Location);
    const back = spyOn(location, 'back');

    fixture.nativeElement.querySelector('button').click();

    expect(back).toHaveBeenCalled();
  });
});
