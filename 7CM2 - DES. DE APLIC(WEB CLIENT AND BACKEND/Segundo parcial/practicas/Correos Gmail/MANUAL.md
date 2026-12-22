# Manual: Envío de correos con Spring Boot y Gmail (reporte `CorreosGmail.pdf`)

Explica cómo se creó el proyecto `GestionEscolar`, cómo se probó, cómo se tomaron las capturas y cómo se armó el PDF.

## Requisito previo (no cuenta como interacción)

Este manual **da por hecho** que, antes de leerlo, ya generaste la contraseña de aplicación de Gmail y definiste como variables de usuario `MAIL_USER` y `MAIL_PASSWORD` (cómo, en la sección 2 y en `..\herramientas\LEEME.md`). Con eso, la API arranca sin pedir ningún dato.

## Interacciones de usuario de este manual: 2

Los pasos marcados como **INTERACCIÓN DE USUARIO** son los que no se pueden automatizar: hay que esperar a que la persona actúe antes de continuar.

| # | Dónde | Qué haces tú |
|---|---|---|
| 1 | 4.6 | Ejecutar la prueba en Swagger y revisar el correo recibido |
| 2 | 5.2 | Tomar las capturas de la terminal y de Gmail |

## 1. Qué se entrega

| Archivo | Descripción |
|---|---|
| `CorreosGmail.pdf` | Reporte final |
| `CorreosGmail.tex`, `referencias.bib` | Fuente y bibliografía |
| `codigo/application.properties`, `codigo/CorreoServiceImpl.java`, `codigo/CorreoController.java` | Copias del código real que el reporte incluye con `\lstinputlisting` |
| `imagenes/01..06_swagger*.jpg` | Capturas de Swagger (interfaz, parámetros, adjunto, campos llenos, `curl`, respuesta 200) |
| `imagenes/07_terminal.png` | Terminal con la aplicación en ejecución (la tomaste tú) |
| `imagenes/08_correo_recibido.png` | Correo recibido en Gmail con el adjunto (la tomaste tú) |

El **proyecto** vive fuera del repositorio: `C:\Users\Samsung\Desktop\proyectos\GestionEscolar`.

## 2. Requisitos

> **Requisito previo (ya hecho):** la contraseña de aplicación se generó en https://myaccount.google.com/apppasswords con la verificación en dos pasos activa.

- JDK 21 (`java -version`) y acceso a Maven Central. El proyecto trae `mvnw`, no necesitas Maven instalado.
- Una cuenta de Gmail con **verificación en dos pasos** activada y una **contraseña de aplicación** de 16 letras (https://myaccount.google.com/apppasswords). **Esa contraseña solo la escribes tú; no se guarda en ningún archivo ni se comparte.**
- Chrome y MiKTeX (`pdflatex`, `biber`).

## 3. El proyecto

### 3.1 Estructura

```
GestionEscolar/
├─ pom.xml
├─ mvnw, mvnw.cmd, .mvn/, .gitignore, .gitattributes
├─ README.md
└─ src/main/
   ├─ resources/application.properties
   └─ java/com/ipn/mx/gestionescolar/
      ├─ GestionEscolarApplication.java
      ├─ config/OpenApiConfig.java
      ├─ controller/CorreoController.java
      ├─ dto/RespuestaDTO.java
      ├─ exception/ManejadorExcepciones.java
      └─ service/CorreoService.java, CorreoServiceImpl.java
```

### 3.2 Decisiones técnicas

- **Spring Boot 4.2.0, Java 21**, con las dependencias `spring-boot-starter-webmvc`, `spring-boot-starter-mail`, `spring-boot-starter-validation`, `springdoc-openapi-starter-webmvc-ui` 3.2.1 y Lombok. Se eligió la rama 3.2.x de springdoc porque es la que declara compatibilidad con Spring Boot 4 (se comprobó en Maven Central, ver 4.3).
- **Credenciales por variables de entorno**: `application.properties` usa `${MAIL_USER:}` y `${MAIL_PASSWORD:}`. Así la contraseña nunca está en el código.
- **Un solo endpoint**: `POST /api/email/send`, `multipart/form-data`, con `destinatario` (correo válido), `asunto`, `cuerpo` y `archivo` obligatorio de hasta 10 MB.
- **Manejo de errores centralizado** en `ManejadorExcepciones`: responde 400 (datos inválidos o sin adjunto), 413 (archivo grande) y 500 (credenciales rechazadas, falta de configuración o fallo de Gmail), siempre con un `RespuestaDTO` con el mensaje.
- **Swagger** en `http://localhost:8080/swagger-ui.html`, limitado a `/api/**`.

### 3.3 Propiedades clave

```properties
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=${MAIL_USER:}
spring.mail.password=${MAIL_PASSWORD:}
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
spring.servlet.multipart.max-file-size=10MB
spring.servlet.multipart.max-request-size=12MB
springdoc.paths-to-match=/api/**
```

El puerto 587 usa STARTTLS. Los tiempos de conexión (10 s) evitan que la API se quede colgada si Gmail no responde.

## 4. Cómo se creó, paso a paso

### 4.1 Base: copiar el wrapper de Maven de otro proyecto tuyo

Para no descargar ni generar Maven de nuevo se copiaron del proyecto `biblioteca` los archivos del wrapper:

```bash
B="/c/Users/Samsung/Desktop/proyectos/biblioteca"
D="/c/Users/Samsung/Desktop/proyectos/GestionEscolar"
mkdir -p "$D/src/main/java/com/ipn/mx/gestionescolar"/{controller,service,dto,exception,config} "$D/src/main/resources"
cp -r "$B/.mvn" "$B/mvnw" "$B/mvnw.cmd" "$B/.gitignore" "$B/.gitattributes" "$D/"
```

Primero se creó en `Segundo parcial\practicas\GestionEscolar` y, a petición tuya, se movió a `Desktop\proyectos`:

```bash
mv "/c/Users/Samsung/Desktop/20271/7CM2 - DES. DE APLIC(WEB CLIENT AND BACKEND/Segundo parcial/practicas/GestionEscolar" "/c/Users/Samsung/Desktop/proyectos/GestionEscolar"
```

### 4.2 Crear los archivos

Se escribieron `pom.xml`, `application.properties`, la clase principal, `RespuestaDTO`, `CorreoService`, `CorreoServiceImpl`, `CorreoController`, `ManejadorExcepciones`, `OpenApiConfig` y `README.md`. Todo sin comentarios en el código, como pides.

### 4.3 Elegir la versión de springdoc

```bash
curl -s https://repo1.maven.org/maven2/org/springdoc/springdoc-openapi-starter-webmvc-ui/maven-metadata.xml | grep -E "<latest>|<release>|<version>3\." | tail -6
curl -s https://repo1.maven.org/maven2/org/springdoc/springdoc-openapi/3.2.1/springdoc-openapi-3.2.1.pom | sed -n 10,16p
```

La segunda línea muestra el `parent` de Spring Boot al que apunta springdoc, y con él se confirmó que 3.2.1 es la versión para Boot 4.

### 4.4 Compilar

```bash
cd /c/Users/Samsung/Desktop/proyectos/GestionEscolar
./mvnw -q clean compile 2>&1 | grep -E "ERROR|BUILD" | head -12; echo "exit=${PIPESTATUS[0]}"
```

Debe imprimir `exit=0` sin líneas `ERROR`.

### 4.5 Arrancar (lo haces tú: lleva tu contraseña)

> **Requisito previo (ya hecho, solo referencia):** así se definieron las variables antes de empezar. Se escribe la contraseña en el prompt de `Read-Host`, **no** dentro de las comillas. Quien automatiza solo usa los nombres `MAIL_USER` y `MAIL_PASSWORD`, sin ver su valor.

```powershell
[Environment]::SetEnvironmentVariable('MAIL_USER', 'tu_correo@gmail.com', 'User')
[Environment]::SetEnvironmentVariable('MAIL_PASSWORD', (Read-Host "Contraseña de aplicación de Gmail"), 'User')
```

Las variables de usuario las ven solo los procesos que se abran **después**: cierra y abre la terminal (y la app de Claude, si la usa) antes de seguir. Comprueba sin mostrar el valor:

```powershell
$env:MAIL_USER
$env:MAIL_PASSWORD.Length
```

Con las variables ya definidas, arrancar no requiere ninguna interacción:

```powershell
cd C:\Users\Samsung\Desktop\proyectos\GestionEscolar
.\mvnw spring-boot:run
```

Debe terminar con `Started GestionEscolarApplication`. Para borrar la contraseña cuando termines: `[Environment]::SetEnvironmentVariable('MAIL_PASSWORD', $null, 'User')`.

### 4.6 Probar desde Swagger

> **INTERACCIÓN DE USUARIO 1/2:** haz tú la prueba: llena el formulario con un destinatario real, elige el archivo, pulsa **Execute** y abre Gmail para confirmar que llegó. Deja abierta esa pestaña de Swagger con el resultado: de ahí se toman las capturas.

1. Abre `http://localhost:8080/swagger-ui.html`.
2. Expande `POST /api/email/send` y pulsa **Try it out**.
3. Llena `destinatario`, `asunto`, `cuerpo` y elige un `archivo` (PDF o imagen de menos de 10 MB).
4. Pulsa **Execute** y comprueba la respuesta `200` con `Correo enviado satisfactoriamente`.
5. Abre Gmail y confirma que llegó con el adjunto.

Prueba equivalente con `curl`:

```powershell
curl.exe -X POST http://localhost:8080/api/email/send -F "destinatario=destino@gmail.com" -F "asunto=Prueba" -F "cuerpo=Mensaje de prueba" -F "archivo=@C:\ruta\reporte.pdf"
```

## 5. Cómo se tomaron las capturas

Hay dos tipos: las de Swagger las tomó Claude in Chrome sobre tu navegador y las de la terminal y de Gmail las tomaste tú.

### 5.1 Capturas de Swagger con Claude in Chrome

1. Cargar las herramientas de Chrome (`ToolSearch` con `select:mcp__claude-in-chrome__tabs_context_mcp,navigate,computer,find,read_page`).
2. Obtener las pestañas con `tabs_context_mcp` y trabajar sobre la pestaña de Swagger.
3. Interfaz y parámetros: navegar a `http://localhost:8080/swagger-ui.html`, esperar 3 s, expandir `POST /api/email/send` con un clic y hacer capturas guardándolas a disco (`save_to_disk: true`) en tres posiciones de scroll.
4. Campos llenos, `curl` y respuesta 200: se tomaron de **tu pestaña** donde ya habías ejecutado la prueba, haciendo `scroll` hacia abajo y una captura en cada posición.
5. Las imágenes quedan en `C:\Users\Samsung\.claude\projects\...\tool-results\mcp-claude-in-chrome-blob-*.jpg`. Se copiaron a la carpeta del reporte con nombre fijo:

```bash
R="/c/Users/Samsung/Desktop/20271/7CM2 - DES. DE APLIC(WEB CLIENT AND BACKEND/Segundo parcial/practicas/Correos Gmail"
T="/c/Users/Samsung/.claude/projects/C--Users-Samsung-Desktop-20271/c1b1a909-6e52-422c-908e-ca713b1c9b7e/tool-results"
cp "$T/mcp-claude-in-chrome-blob-<ID>.jpg" "$R/imagenes/01_swagger.jpg"
```

Cada captura se revisó antes de usarla: sin tu contraseña, sin otras pestañas y sin datos ajenos.

### 5.2 Capturas de la terminal y de Gmail

> **INTERACCIÓN DE USUARIO 2/2:** toma tú las dos capturas (`07_terminal.png` y `08_correo_recibido.png`) y compártelas, porque muestran tu terminal y tu bandeja de entrada.

Las tomaste tú con `Win + Shift + S` y me las enviaste; se copiaron como `07_terminal.png` y `08_correo_recibido.png`. Revisa que la terminal **no muestre tu contraseña** y que el correo no revele datos que no quieras publicar.

**Camino alterno** para la terminal, sin teclear nada en ella:

```powershell
$P = "C:\Users\Samsung\Desktop\20271\7CM2 - DES. DE APLIC(WEB CLIENT AND BACKEND\Segundo parcial\practicas"
& "$P\herramientas\capturar-ventana.ps1" -Salida "$P\Correos Gmail\imagenes\07_terminal.png" -Proceso WindowsTerminal
```

## 6. Copiar el código al reporte

```bash
P="/c/Users/Samsung/Desktop/proyectos/GestionEscolar/src/main"
cp "$P/java/com/ipn/mx/gestionescolar/controller/CorreoController.java" \
   "$P/java/com/ipn/mx/gestionescolar/service/CorreoServiceImpl.java" \
   "$P/resources/application.properties" "$R/codigo/"
```

El reporte los muestra con `\lstinputlisting{codigo/...}`, así que si cambias el código, **vuelve a copiar estos tres archivos** y recompila.

## 7. Compilar el PDF

```powershell
$P = "C:\Users\Samsung\Desktop\20271\7CM2 - DES. DE APLIC(WEB CLIENT AND BACKEND\Segundo parcial\practicas"
& "$P\herramientas\compilar-latex.ps1" -Carpeta "$P\Correos Gmail" -Nombre CorreosGmail
```

A mano: `pdflatex` → `biber` → `pdflatex` → `pdflatex` con `-output-directory=build`, y copiar `build\CorreosGmail.pdf` a la carpeta (igual que en el manual de Git, sección 4.8).

### Marcador de capturas pendientes

El `.tex` tiene un comando `\capturaopcional{archivo}{pie}{etiqueta}`: si el archivo existe en `imagenes/`, inserta la figura; si no, dibuja un recuadro rojo "PENDIENTE: agregar la captura ...". **Antes de entregar, busca esa palabra** y comprueba que no queda ningún recuadro:

```powershell
Select-String -Path "$P\Correos Gmail\CorreosGmail.tex" -Pattern "PENDIENTE"
```

(Siempre saldrá la línea de la definición del comando; lo importante es que el PDF no tenga recuadros rojos.)

## 8. Errores conocidos y caminos alternos

| Síntoma | Causa | Solución |
|---|---|---|
| `! Missing $ inserted` al compilar | El nombre del archivo del marcador tiene `_` y LaTeX lo toma como subíndice | En la macro usar `\texttt{\detokenize{#1}}`; ya está corregido |
| `Gmail rechazó las credenciales` (500) | Contraseña normal en lugar de contraseña de aplicación, o `MAIL_USER` incorrecto | Generar una contraseña de aplicación, volver a definir `MAIL_PASSWORD` (sección 4.5) y abrir una terminal nueva antes de arrancar la API |
| `Falta configurar las variables de entorno MAIL_USER y MAIL_PASSWORD` (500) | La API arrancó sin las variables (se definieron pero la terminal era anterior) | Detener la API, abrir una terminal nueva y arrancar de nuevo |
| `Authentication failed` con 2FA activa | La cuenta no tiene contraseña de aplicación | Activar la verificación en dos pasos y crearla |
| 400 `Falta el archivo adjunto obligatorio` | No se eligió archivo en Swagger | Seleccionar un archivo antes de **Execute** |
| 413 | El adjunto pesa más de 10 MB | Usar un archivo menor o subir los dos límites `spring.servlet.multipart.*` |
| Puerto 8080 ocupado | Otra aplicación lo usa | `Get-NetTCPConnection -LocalPort 8080 -State Listen`; cambiar `server.port` |
| `swagger-ui.html` da 404 | Falta `springdoc-openapi-starter-webmvc-ui` o versión incompatible | Revisar la dependencia 3.2.1 con Spring Boot 4.2.0 |
| Captura de Swagger cortada | Ventana de Chrome pequeña | Hacer más scroll y capturar varias secciones, o ampliar la ventana |
| Chrome no responde a las herramientas | Extensión desconectada | Recargar la extensión; como alterno, captura manual con `Win + Shift + S` |

## 9. Archivos creados o modificados

- Creados en el repositorio: `CorreosGmail.tex`, `CorreosGmail.pdf`, `referencias.bib`, `build/`, `codigo/` (3 archivos), `imagenes/` (8 archivos).
- Creado fuera del repositorio: `Desktop\proyectos\GestionEscolar` (proyecto completo).
- No se tocó ninguna otra práctica.
