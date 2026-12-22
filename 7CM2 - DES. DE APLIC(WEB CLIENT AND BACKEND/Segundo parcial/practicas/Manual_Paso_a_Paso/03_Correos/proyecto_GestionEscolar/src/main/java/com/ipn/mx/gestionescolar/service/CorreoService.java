package com.ipn.mx.gestionescolar.service;

import jakarta.mail.MessagingException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface CorreoService {
    void enviar(String destinatario, String asunto, String cuerpo, MultipartFile archivo)
            throws MessagingException, IOException;
}
