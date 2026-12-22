# Gestión Escolar: envío de correos con Spring Boot y Gmail

API REST (Spring Boot 4.2, Java 21) que envía correos electrónicos con un archivo adjunto obligatorio usando el SMTP de Gmail, documentada con Swagger (springdoc).

## Configuración de Gmail

1. Activa la verificación en dos pasos de tu cuenta de Google.
2. Genera una contraseña de aplicación en https://myaccount.google.com/apppasswords (16 letras).
3. Define dos variables de entorno antes de arrancar. La contraseña no va en el código.

```powershell
$env:MAIL_USER = "tu_correo@gmail.com"
$env:MAIL_PASSWORD = "contraseña_de_aplicacion"
.\mvnw spring-boot:run
```

Swagger: http://localhost:8080/swagger-ui.html

## Endpoint

`POST /api/email/send` con `multipart/form-data`:

| Campo | Tipo | Obligatorio | Descripción |
|---|---|---|---|
| `destinatario` | texto | sí | correo válido |
| `asunto` | texto | sí | no vacío |
| `cuerpo` | texto | sí | no vacío |
| `archivo` | archivo | sí | PDF, imagen, etc., máximo 10 MB |

Respuestas: `200` enviado, `400` datos inválidos o sin adjunto, `413` archivo muy grande, `500` error de Gmail o falta de configuración.

## Prueba con curl

```bash
curl -X POST http://localhost:8080/api/email/send \
  -F "destinatario=destino@gmail.com" \
  -F "asunto=Prueba" \
  -F "cuerpo=Mensaje de prueba" \
  -F "archivo=@reporte.pdf"
```

## Estructura

```
com.ipn.mx.gestionescolar
├── controller   CorreoController      recibe la petición
├── service      CorreoService(Impl)   arma y envía el correo con MimeMessageHelper
├── dto          RespuestaDTO          cuerpo de las respuestas
├── exception    ManejadorExcepciones  errores en JSON
└── config       OpenApiConfig         datos de Swagger
```
