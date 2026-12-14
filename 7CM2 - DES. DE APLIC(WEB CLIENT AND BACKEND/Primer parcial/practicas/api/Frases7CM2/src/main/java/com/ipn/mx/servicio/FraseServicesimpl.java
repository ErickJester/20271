package com.ipn.mx.servicio;

import java.util.List;
import java.util.Random;

import com.ipn.mx.entidades.Frase;
import com.ipn.mx.entidades.dao.FraseDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FraseServicesimpl implements FraseServicies{
    @Autowired
    FraseDao dao;

    @Override
    @Transactional(readOnly = true)
    public List<Frase> findAll() {
        return (List<Frase>) dao.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Frase findById(Long id) {
        return dao.findById(id).orElse(null);
    }

    @Override
    @Transactional
    public Frase save(Frase frase) {
        return dao.save(frase);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        dao.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Frase aleatorio(List<Frase> listaDeFrases) {
        int cont = listaDeFrases.size();
        if (cont == 0){
            return null;
        } else {
            int alea = new Random().nextInt(cont);
            Frase elegida = listaDeFrases.get(alea);

            return elegida;
        }

    }
}
