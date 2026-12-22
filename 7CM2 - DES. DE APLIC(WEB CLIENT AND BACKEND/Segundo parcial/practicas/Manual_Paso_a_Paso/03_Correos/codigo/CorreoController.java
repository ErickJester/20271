package com.ipn.mx.gestionescolar.controller;

import com.ipn.mx.gestionescolar.dto.RespuestaDTO;
import com.ipn.mx.gestionescolar.service.CorreoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.mail.MessagingException;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/email")
@Tag(name = "Correo electrónico", description = "Envío de correos con archivos adjuntos usando SMTP de Gmail")
public class CorreoController {

    @Autowired
    private CorreoService service;

    @PostMapping(value = "/send", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Enviar un correo con archivo adjunto",
            description = "Recibe los datos como multipart/form-data y envía el correo a través de Gmail. "
                    + "El archivo adjunto es obligatorio (PDF, imagen, etc.) y pesa máximo 10 MB.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Correo enviado correctamente"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o archivo adjunto ausente"),
            @ApiResponse(responseCode = "413", description = "El archivo supera el tamaño máximo permitido"),
            @ApiResponse(responseCode = "500", description = "Error al enviar el correo o falta la configuración de Gmail")
    })
    public ResponseEntity<RespuestaDTO> enviar(
            @Parameter(description = "Correo del destinatario", example = "alumno@alumno.ipn.mx")
            @RequestParam @NotBlank @Email String destinatario,
            @Parameter(description = "Asunto del mensaje", example = "Entrega de reporte")
            @RequestParam @NotBlank String asunto,
            @Parameter(description = "Cuerpo del mensaje", example = "Buen día, adjunto el reporte solicitado.")
            @RequestParam @NotBlank String cuerpo,
            @Parameter(description = "Archivo adjunto obligatorio (PDF, imagen, etc.)")
            @RequestParam MultipartFile archivo) throws MessagingException, IOException {
        if (archivo.isEmpty()) {
            throw new IllegalArgumentException("El archivo adjunto es obligatorio y no puede estar vacío");
        }
        service.enviar(destinatario, asunto, cuerpo, archivo);
        return ResponseEntity.status(HttpStatus.OK).body(new RespuestaDTO("Correo enviado satisfactoriamente"));
    }
}
