package com.ipn.mx.gestionescolar.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
public class CorreoServiceImpl implements CorreoService {

    @Autowired
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String remitente;

    @Override
    public void enviar(String destinatario, String asunto, String cuerpo, MultipartFile archivo)
            throws MessagingException, IOException {
        if (remitente == null || remitente.isBlank()) {
            throw new IllegalStateException("Falta configurar las variables de entorno MAIL_USER y MAIL_PASSWORD");
        }

        String nombreArchivo = archivo.getOriginalFilename() == null
                ? "adjunto"
                : StringUtils.cleanPath(archivo.getOriginalFilename());
        String tipoArchivo = archivo.getContentType() == null
                ? "application/octet-stream"
                : archivo.getContentType();

        MimeMessage mensaje = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");
        helper.setFrom(remitente);
        helper.setTo(destinatario);
        helper.setSubject(asunto);
        helper.setText(cuerpo);
        helper.addAttachment(nombreArchivo, new ByteArrayResource(archivo.getBytes()), tipoArchivo);

        mailSender.send(mensaje);
    }
}
