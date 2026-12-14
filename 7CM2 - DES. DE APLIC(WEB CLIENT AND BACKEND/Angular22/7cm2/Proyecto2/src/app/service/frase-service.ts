import { HttpClient, HttpHeaders } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';
import { Frase } from '../models/frase';

@Service()
export class FraseService {
  private urlEndpoint : string = "http://localhost:8083/api/v1/frases/frase";
  private http = inject (HttpClient);
  private headers = new HttpHeaders (
    {
      'Content-Type': 'application/json'
    }
  );

  mostrarFrases(): Observable<Frase[]>{
    return this.http.get<Frase[]>(this.urlEndpoint);
  }

  leerFrase(id : number): Observable<Frase>{
    return this.http.get<Frase>(`${this.urlEndpoint}/${id}`);
  }

  //crearFrase();
}
