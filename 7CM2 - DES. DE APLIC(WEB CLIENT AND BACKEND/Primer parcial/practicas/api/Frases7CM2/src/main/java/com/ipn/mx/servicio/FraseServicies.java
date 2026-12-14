package com.ipn.mx.servicio;

import java.util.List;
import com.ipn.mx.entidades.Frase;

public interface FraseServicies {
    public List<Frase> findAll();
    public Frase findById(Long id);
    public Frase save(Frase frase);
    public void delete(Long id);
    public Frase aleatorio(List<Frase> listaDeFrases);
}
