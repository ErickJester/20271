package com.ipn.mx.servicio;

import java.util.List;
import com.ipn.mx.entidades.Frase;

public interface FraseServicies {
    List<Frase> findAll();
    Frase findById(Long id);
    Frase save(Frase frase);
    void delete(Long id);
    Frase aleatorio(List<Frase> listaDeFrases);
}
