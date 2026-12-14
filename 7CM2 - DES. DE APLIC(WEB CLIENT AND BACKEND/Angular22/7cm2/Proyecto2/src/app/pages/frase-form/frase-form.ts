import { Component } from '@angular/core';
import { Frase } from '../../models/frase';
import { FormsModule } from '@angular/forms';

@Component({
  imports: [FormsModule],
  selector: 'app-frase-form',
  styleUrl: './frase-form.css',
  templateUrl: './frase-form.html',
})
export class FraseForm {
  titulo : string ='Frases form';
  laFrase : Frase = new Frase();
}
