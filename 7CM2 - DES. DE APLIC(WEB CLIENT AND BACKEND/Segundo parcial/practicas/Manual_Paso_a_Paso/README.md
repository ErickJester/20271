# Manual paso a paso: entregas del Segundo parcial (C704, 7CM2)

Carpeta autocontenida para que **otra persona** repita desde cero las cinco entregas y obtenga los PDF. Cada subcarpeta tiene su `MANUAL.md` con los pasos exactos, los comandos, los caminos alternos si algo falla y los puntos donde tienes que intervenir (marcados como **INTERACCIÓN DE USUARIO**).

## Estructura

| Carpeta | Entrega | Contiene |
|---|---|---|
| `00_herramientas` | Apoyo común | `compilar-latex.ps1`, `capturar-ventana.ps1`, `teclear-en-terminal.ps1` y `LEEME.md` (variables de entorno y llave SSH) |
| `01_Git` | Instalación y configuración de Git | `MANUAL.md`, `InstalacionGit.tex`, `referencias.bib` |
| `02_Bienestar` | Bienestar emocional | `MANUAL.md`, `BienestarEmocional.tex` |
| `03_Correos` | Envío de correos con Gmail | `MANUAL.md`, `CorreosGmail.tex`, `referencias.bib`, `codigo/`, `proyecto_GestionEscolar/` |
| `04_Yugabyte` | YugabyteDB con la API de eventos | `MANUAL.md`, `Yugabyte.tex`, `referencias.bib`, `proyecto_apieventos2/` |
| `05_SonarQube` | SonarQube con la API de frases | `MANUAL.md`, `SonarQube.tex`, `referencias.bib`, `proyecto_apifrases2/` |
| `MANUAL_GENERAL.md` | Todo lo anterior en un solo archivo | |

## Orden recomendado

1. Lee `00_herramientas\LEEME.md` y define las variables de entorno que necesites (sección "Variables de entorno globales").
2. Sigue los manuales en este orden: `01_Git`, `02_Bienestar`, `03_Correos`, `04_Yugabyte`, `05_SonarQube`. Son independientes salvo por las herramientas comunes; puedes hacerlos en otro orden.

## Antes de empezar: adapta tus datos

1. En cada manual, la variable `$P` o `RUTA_DE_ESTA_CARPETA` debe apuntar a donde copiaste esta carpeta. Ejemplo:

   ```powershell
   $P = "C:\Users\TU_USUARIO\Desktop\Manual_Paso_a_Paso"
   ```

2. Sustituye los marcadores por tus datos reales: `IP_DEL_VPS`, `TU_CORREO`, `<contrasena_propia>`, `<contrasena_db>`, `<token>`.
3. En los archivos `.tex`, la portada lleva los datos del autor original (nombre, boleta, grupo, profesor). **Cámbialos por los tuyos** antes de compilar.
4. Las capturas (`imagenes/`) **no se incluyen**: son evidencia de quien hizo la práctica. Cada manual explica cómo generar las tuyas; el PDF no compila hasta que existan las imágenes que el `.tex` menciona.

## Requisitos generales

- Windows 10/11 con PowerShell 5.1, Git Bash y WSL 2 (solo para Git).
- JDK 21 (los proyectos traen `mvnw`, no necesitas Maven).
- MiKTeX con `pdflatex` y `biber`.
- Google Chrome.
- Para Yugabyte y SonarQube: acceso SSH a un servidor Linux con Podman, y permiso de su dueño para usarlo.
- Para Correos: una cuenta de Gmail con verificación en dos pasos y una contraseña de aplicación.

## Seguridad

- No escribas contraseñas, tokens ni la IP real del servidor dentro de estos archivos ni en un repositorio público. Se pasan por variables de entorno o se teclean en el prompt.
- Los `proyecto_*` están sin comentarios en el código y sin contraseñas; leen sus credenciales de variables de entorno (`MAIL_USER`, `MAIL_PASSWORD`, `DB_URL`, `DB_USER`, `DB_PASSWORD`).
- Los manuales mencionan algunas rutas del equipo original solo como ejemplo (por ejemplo, el origen de una copia). Donde hay `RUTA_...`, pon la tuya.
