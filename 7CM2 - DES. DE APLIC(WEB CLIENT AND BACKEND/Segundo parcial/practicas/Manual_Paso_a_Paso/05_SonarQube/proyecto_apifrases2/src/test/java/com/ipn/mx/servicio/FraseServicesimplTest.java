package com.ipn.mx.servicio;

import com.ipn.mx.entidades.Frase;
import com.ipn.mx.entidades.dao.FraseDao;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FraseServicesimplTest {

    @Mock
    private FraseDao dao;

    @InjectMocks
    private FraseServicesimpl service;

    private Frase frase(long id) {
        return new Frase(id, "texto " + id, "autor " + id);
    }

    @Test
    void findAllRegresaLaListaDelDao() {
        List<Frase> frases = List.of(frase(1), frase(2));
        when(dao.findAll()).thenReturn(frases);
        assertEquals(frases, service.findAll());
    }

    @Test
    void findByIdRegresaLaFraseCuandoExiste() {
        Frase esperada = frase(1);
        when(dao.findById(1L)).thenReturn(Optional.of(esperada));
        assertEquals(esperada, service.findById(1L));
    }

    @Test
    void findByIdRegresaNullCuandoNoExiste() {
        when(dao.findById(9L)).thenReturn(Optional.empty());
        assertNull(service.findById(9L));
    }

    @Test
    void saveDelegaEnElDao() {
        Frase nueva = frase(3);
        when(dao.save(nueva)).thenReturn(nueva);
        assertEquals(nueva, service.save(nueva));
    }

    @Test
    void deleteDelegaEnElDao() {
        service.delete(4L);
        verify(dao).deleteById(4L);
    }

    @Test
    void aleatorioRegresaNullConListaVacia() {
        assertNull(service.aleatorio(List.of()));
    }

    @Test
    void aleatorioRegresaUnElementoDeLaLista() {
        List<Frase> frases = List.of(frase(1), frase(2), frase(3));
        for (int i = 0; i < 50; i++) {
            assertTrue(frases.contains(service.aleatorio(frases)));
        }
    }
}
