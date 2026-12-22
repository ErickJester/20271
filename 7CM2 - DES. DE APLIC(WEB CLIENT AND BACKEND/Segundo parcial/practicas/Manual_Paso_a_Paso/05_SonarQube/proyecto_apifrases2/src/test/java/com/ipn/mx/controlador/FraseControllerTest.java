package com.ipn.mx.controlador;

import com.ipn.mx.entidades.Frase;
import com.ipn.mx.servicio.FraseServicies;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class FraseControllerTest {

    private static final String JSON_VALIDO = "{\"textoFrase\":\"Hola\",\"autorFrase\":\"Ana\"}";
    private static final String JSON_INVALIDO = "{\"textoFrase\":\"\",\"autorFrase\":\"Ana\"}";

    @Mock
    private FraseServicies service;

    @InjectMocks
    private FraseController controller;

    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void readAllRegresaLasFrases() throws Exception {
        when(service.findAll()).thenReturn(List.of(new Frase(1L, "Hola", "Ana")));
        mvc.perform(get("/api/v1/frases/frase"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].textoFrase").value("Hola"));
    }

    @Test
    void readRegresaLaFraseCuandoExiste() throws Exception {
        when(service.findById(1L)).thenReturn(new Frase(1L, "Hola", "Ana"));
        mvc.perform(get("/api/v1/frases/frase/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.autorFrase").value("Ana"));
    }

    @Test
    void readRegresa404CuandoNoExiste() throws Exception {
        when(service.findById(9L)).thenReturn(null);
        mvc.perform(get("/api/v1/frases/frase/9"))
                .andExpect(status().isNotFound());
    }

    @Test
    void createGuardaLaFraseValida() throws Exception {
        when(service.save(any(Frase.class))).thenReturn(new Frase(1L, "Hola", "Ana"));
        mvc.perform(post("/api/v1/frases/frase")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idFrase").value(1));
    }

    @Test
    void createRechazaUnaFraseInvalida() throws Exception {
        mvc.perform(post("/api/v1/frases/frase")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_INVALIDO))
                .andExpect(status().isBadRequest());
        verify(service, never()).save(any(Frase.class));
    }

    @Test
    void updateActualizaLaFraseExistente() throws Exception {
        when(service.findById(1L)).thenReturn(new Frase(1L, "Viejo", "Luis"));
        when(service.save(any(Frase.class))).thenAnswer(inv -> inv.getArgument(0));
        mvc.perform(put("/api/v1/frases/frase/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_VALIDO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.textoFrase").value("Hola"))
                .andExpect(jsonPath("$.autorFrase").value("Ana"));
    }

    @Test
    void updateRegresa404CuandoNoExiste() throws Exception {
        when(service.findById(9L)).thenReturn(null);
        mvc.perform(put("/api/v1/frases/frase/9")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_VALIDO))
                .andExpect(status().isNotFound());
        verify(service, never()).save(any(Frase.class));
    }

    @Test
    void deleteRegresa204() throws Exception {
        mvc.perform(delete("/api/v1/frases/frase/1"))
                .andExpect(status().isNoContent());
        verify(service).delete(1L);
    }

    @Test
    void readRandomRegresaUnaFrase() throws Exception {
        List<Frase> frases = List.of(new Frase(1L, "Hola", "Ana"));
        when(service.findAll()).thenReturn(frases);
        when(service.aleatorio(frases)).thenReturn(frases.get(0));
        mvc.perform(get("/api/v1/frases/frase/random"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.textoFrase").value("Hola"));
    }
}
