package com.ipn.mx.servicio;

import java.security.SecureRandom;
import java.util.List;

import com.ipn.mx.entidades.Frase;
import com.ipn.mx.entidades.dao.FraseDao;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FraseServicesimpl implements FraseServicies {

    private final FraseDao dao;
    private final SecureRandom random = new SecureRandom();

    public FraseServicesimpl(FraseDao dao) {
        this.dao = dao;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Frase> findAll() {
        return dao.findAll();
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
        if (listaDeFrases.isEmpty()) {
            return null;
        }
        return listaDeFrases.get(random.nextInt(listaDeFrases.size()));
    }
}
