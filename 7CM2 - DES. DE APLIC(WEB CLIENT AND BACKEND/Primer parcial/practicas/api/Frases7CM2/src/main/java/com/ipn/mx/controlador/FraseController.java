package com.ipn.mx.controlador;

import com.ipn.mx.servicio.FraseServicies;
import com.ipn.mx.entidades.Frase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/frases")
public class FraseController {
    @Autowired
    private FraseServicies service;

    @GetMapping("/frase")
    public List<Frase> readAll(){
        return service.findAll();
    }


    @GetMapping("/frase/{id}")
    @ResponseStatus(HttpStatus.OK)
    public Frase read(@PathVariable Long id){
        return service.findById(id);
    }

    @PostMapping("/frase")
    @ResponseStatus(HttpStatus.CREATED)
    public Frase create(@RequestBody Frase frase){
        if(frase.getIdFrase() != null && frase.getIdFrase() == 0L){
            frase.setIdFrase(null);
        }
        return service.save(frase);
    }

    @PutMapping("/frase/{id}")
    @ResponseStatus(HttpStatus.OK)
    public Frase update(@RequestBody Frase frase,
                        @PathVariable Long id){
        Frase f=service.findById(id);
        f.setAutorFrase(frase.getAutorFrase());
        f.setTextoFrase(frase.getTextoFrase());

        return service.save(f);
    }

    @DeleteMapping("/frase/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id){
        service.delete(id);
    }

    @GetMapping("/frase/random")
    @ResponseStatus(HttpStatus.OK)
    public Frase readRandom(){
        
        return service.aleatorio(service.findAll());
    }
}
