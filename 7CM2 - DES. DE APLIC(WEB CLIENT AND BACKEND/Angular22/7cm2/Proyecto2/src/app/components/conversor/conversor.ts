import { DecimalPipe } from '@angular/common';
import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';

@Component({
  imports: [FormsModule, DecimalPipe],
  selector: 'app-conversor',
  styleUrl: './conversor.css',
  templateUrl: './conversor.html',
})
export class Conversor {
  titulo:string = 'Conversor de temperaturas';
  numeroUno:number=10;
  resultado:number=0;
  numeroDos:number=0;
  resultadoDos:number=0;
  numeroTres:number=0;
  resultadoTres:number=0;
  numeroCuatro:number=0;
  resultadoCuatro:number=0;
  numeroCinco:number=0;
  resultadoCinco:number=0;
  numeroSeis:number=0;
  resultadoSeis:number=0;

  convertirACelsius():void{
    this.resultado = (this.numeroUno - 32) * 5 / 9;
  }

  convertirCelsiusAFahrenheit():void{
    this.resultadoDos = this.numeroDos * 9 / 5 + 32;
  }

  convertirKelvinACelsius():void{
    this.resultadoTres = this.numeroTres - 273.15;
  }

  convertirKelvinAFahrenheit():void{
    this.resultadoCuatro = (this.numeroCuatro - 273.15) * 9 / 5 + 32;
  }

  convertirCelsiusAKelvin():void{
    this.resultadoCinco = this.numeroCinco + 273.15;
  }

  convertirFahrenheitAKelvin():void{
    this.resultadoSeis = (this.numeroSeis - 32) * 5 / 9 + 273.15;
  }
}
