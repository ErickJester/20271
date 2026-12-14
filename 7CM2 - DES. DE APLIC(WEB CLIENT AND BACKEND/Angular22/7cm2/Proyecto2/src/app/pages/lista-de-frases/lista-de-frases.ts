import { Component } from '@angular/core';
import { Frase } from '../../models/frase';
import Swal from 'sweetalert2';

@Component({
  imports: [],
  selector: 'app-lista-de-frases',
  styleUrl: './lista-de-frases.css',
  templateUrl: './lista-de-frases.html',
})
export class ListaDeFrases {
  titulo: string = 'Lista de Frases';
  listaDeFrases: Frase[] =[];

  eliminarFrase(laFrase: Frase): void {
    Swal.fire({
      title: "Estas seguro?",
      text: "Esta acción no se podrá revertir!",
      icon: "warning",
      showCancelButton: true,
      confirmButtonColor: "#3085d6",
      cancelButtonColor: "#d33",
      confirmButtonText: "Sí, eliminalo!"
    }).then((result) => {
      if (result.isConfirmed){
        Swal.fire({
          title: "Frase eliminada!",
          text: "La frase seleccionada se eliminó satisfactoriamente.",
          icon: "success"
        });
      }
    });
  }
}
