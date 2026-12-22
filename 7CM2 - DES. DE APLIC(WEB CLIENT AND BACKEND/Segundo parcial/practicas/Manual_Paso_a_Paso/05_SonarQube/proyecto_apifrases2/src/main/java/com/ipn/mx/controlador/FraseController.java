package com.ipn.mx.controlador;

import com.ipn.mx.dto.FraseDTO;
import com.ipn.mx.entidades.Frase;
import com.ipn.mx.servicio.FraseServicies;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/frases")
public class FraseController {

    private final FraseServicies service;

    public FraseController(FraseServicies service) {
        this.service = service;
    }

    @GetMapping("/frase")
    public List<Frase> readAll() {
        return service.findAll();
    }

    @GetMapping("/frase/{id}")
    @ResponseStatus(HttpStatus.OK)
    public Frase read(@PathVariable Long id) {
        return buscar(id);
    }

    @PostMapping("/frase")
    @ResponseStatus(HttpStatus.CREATED)
    public Frase create(@Valid @RequestBody FraseDTO dto) {
        return service.save(aEntidad(new Frase(), dto));
    }

    @PutMapping("/frase/{id}")
    @ResponseStatus(HttpStatus.OK)
    public Frase update(@Valid @RequestBody FraseDTO dto, @PathVariable Long id) {
        return service.save(aEntidad(buscar(id), dto));
    }

    @DeleteMapping("/frase/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @GetMapping("/frase/random")
    @ResponseStatus(HttpStatus.OK)
    public Frase readRandom() {
        return service.aleatorio(service.findAll());
    }

    private Frase buscar(Long id) {
        Frase frase = service.findById(id);
        if (frase == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe la frase " + id);
        }
        return frase;
    }

    private Frase aEntidad(Frase frase, FraseDTO dto) {
        frase.setTextoFrase(dto.textoFrase());
        frase.setAutorFrase(dto.autorFrase());
        return frase;
    }
}
