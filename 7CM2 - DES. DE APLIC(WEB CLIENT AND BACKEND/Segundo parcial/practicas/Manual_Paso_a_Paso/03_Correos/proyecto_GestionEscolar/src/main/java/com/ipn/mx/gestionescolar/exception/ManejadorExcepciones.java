package com.ipn.mx.gestionescolar.exception;

import com.ipn.mx.gestionescolar.dto.RespuestaDTO;
import jakarta.mail.MessagingException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.util.stream.Collectors;

@RestControllerAdvice
public class ManejadorExcepciones {

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<RespuestaDTO> datosInvalidos(HandlerMethodValidationException e) {
        String detalle = e.getParameterValidationResults().stream()
                .flatMap(r -> r.getResolvableErrors().stream()
                        .map(err -> r.getMethodParameter().getParameterName() + ": " + err.getDefaultMessage()))
                .collect(Collectors.joining("; "));
        return respuesta(HttpStatus.BAD_REQUEST, "Datos inválidos. " + detalle);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<RespuestaDTO> parametroFaltante(MissingServletRequestParameterException e) {
        return respuesta(HttpStatus.BAD_REQUEST, "Falta el parámetro obligatorio: " + e.getParameterName());
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<RespuestaDTO> archivoFaltante(MissingServletRequestPartException e) {
        return respuesta(HttpStatus.BAD_REQUEST, "Falta el archivo adjunto obligatorio: " + e.getRequestPartName());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<RespuestaDTO> argumentoInvalido(IllegalArgumentException e) {
        return respuesta(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<RespuestaDTO> archivoGrande(MaxUploadSizeExceededException e) {
        return respuesta(HttpStatus.PAYLOAD_TOO_LARGE, "El archivo supera el tamaño máximo permitido de 10 MB");
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<RespuestaDTO> sinConfiguracion(IllegalStateException e) {
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
    }

    @ExceptionHandler(MailAuthenticationException.class)
    public ResponseEntity<RespuestaDTO> credencialesInvalidas(MailAuthenticationException e) {
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR,
                "Gmail rechazó las credenciales. Revisa MAIL_USER y la contraseña de aplicación MAIL_PASSWORD");
    }

    @ExceptionHandler({MailException.class, MessagingException.class})
    public ResponseEntity<RespuestaDTO> falloAlEnviar(Exception e) {
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo enviar el correo: " + e.getMessage());
    }

    private ResponseEntity<RespuestaDTO> respuesta(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).body(new RespuestaDTO(mensaje));
    }
}
