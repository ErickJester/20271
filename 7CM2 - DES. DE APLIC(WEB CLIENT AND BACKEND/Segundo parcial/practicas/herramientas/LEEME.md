# Herramientas de apoyo

Tres scripts de PowerShell usados para producir los reportes de `practicas\`. Se ejecutan desde PowerShell 5.1 en Windows.

Define una vez, en cada sesión:

```powershell
$P = "C:\Users\Samsung\Desktop\20271\7CM2 - DES. DE APLIC(WEB CLIENT AND BACKEND\Segundo parcial\practicas"
```

Si PowerShell bloquea los scripts: `powershell -ExecutionPolicy Bypass -File "$P\herramientas\NOMBRE.ps1" ...`.

## Variables de entorno globales

Los secretos se escriben **una sola vez** como variables de usuario; después quien automatiza solo conoce el nombre y nunca ve el valor.

Los nombres **no se inventaron para los manuales**: son los que ya leen los `application.properties` de las prácticas (`${NOMBRE:valor}`). Si cambias un nombre, hay que cambiarlo también en el código.

| Variable | Dónde la lee el código | Valor por defecto en el código | Secreta | Manual |
|---|---|---|---|---|
| `MAIL_USER` | `GestionEscolar`, `apieventos2` | vacío | No | Correos Gmail |
| `MAIL_PASSWORD` | `GestionEscolar`, `apieventos2` | vacío | Sí | Correos Gmail |
| `DB_URL` | `apieventos2` | `jdbc:postgresql://localhost:5432/gestioneventos` | No | Yugabyte |
| `DB_USER` | `apieventos2`, `apifrases2` | `postgres` / `root` | No | Yugabyte |
| `DB_PASSWORD` | `apieventos2`, `apifrases2` | vacío / ninguno | Sí | Yugabyte |
| `MAIL_TO` | `apieventos2` | vacío | No | (opcional) |
| `ARCHIVOS_DIR` | `apieventos2` | `archivos-subidos` | No | (opcional) |
| `SONAR_TOKEN` | Se pasa en la línea de Maven (`-Dsonar.token=$env:SONAR_TOKEN`) | — | Sí | SonarQube |
| `GIT_USER_NAME`, `GIT_USER_EMAIL` | Solo los manuales (script `04_config.sh`); **no existían en las prácticas** | — | No | Instalación de Git |

Estado al revisar esta máquina: ninguna de estas variables está definida todavía como variable de usuario (solo existen `CARBON_MEM_DISABLE`, `CLAUDE_CODE_GIT_BASH_PATH`, `IntelliJ IDEA`, `OneDrive`, `Path`, `TEMP` y `TMP`), así que hay que definirlas una vez antes de usar los manuales.

**Ojo con `DB_USER` y `DB_PASSWORD`:** `apieventos2` (YugabyteDB, usuario `yugabyte`) y `apifrases2` (MySQL, usuario `root`) usan **los mismos nombres** con valores distintos, y la variable global solo guarda uno. La variable global corresponde a YugabyteDB. `apifrases2` no la necesita para nada del manual de SonarQube, porque sus 16 pruebas usan mocks y el análisis no abre la base. Solo la necesitaría para correr esa API contra MySQL; en ese caso se define en la sesión de esa terminal:

```powershell
$env:DB_USER = "root"
$env:DB_PASSWORD = Read-Host "Contrasena de MySQL"
```

Definir una secreta (el valor se pega en el prompt, nunca en el comando):

```powershell
[Environment]::SetEnvironmentVariable('SONAR_TOKEN', (Read-Host "Pega el token"), 'User')
```

Borrar una:

```powershell
[Environment]::SetEnvironmentVariable('SONAR_TOKEN', $null, 'User')
```

Cosas que debes saber:

- Solo las ven los procesos que se abren **después** de definirlas: abre una terminal nueva (y reinicia la app de Claude si debe usarlas).
- Verifica sin mostrar el valor: `$env:SONAR_TOKEN.Length`. No uses `echo $env:...` con secretos.
- Quedan guardadas sin cifrar en el registro de Windows (`HKCU\Environment`) y cualquier programa tuyo puede leerlas. Bórralas al terminar y revoca los tokens.
- Si una variable cambia (nuevo token, nueva contraseña), vuelve a definirla y abre una terminal nueva.

## Llave SSH (opcional)

Sustituye la contraseña SSH del VPS por una llave. Toca el servidor de tu compañero (agrega una línea a `~/.ssh/authorized_keys` de `root`), así que consúltalo antes. La contraseña SSH la sigues escribiendo tú, una sola vez.

```powershell
ssh-keygen -t ed25519 -f "$env:USERPROFILE\.ssh\id_vps"
```

Cuando pida *passphrase*, elige una (o Enter para ninguna; sin ella, quien tenga el archivo `id_vps` entra al servidor).

```powershell
Get-Content "$env:USERPROFILE\.ssh\id_vps.pub" | ssh root@IP_DEL_VPS "umask 077; mkdir -p ~/.ssh; cat >> ~/.ssh/authorized_keys"
```

Desde entonces se entra con:

```powershell
ssh -i "$env:USERPROFILE\.ssh\id_vps" root@IP_DEL_VPS
```

y el túnel con `ssh -i "$env:USERPROFILE\.ssh\id_vps" -N -L 9000:127.0.0.1:9000 root@IP_DEL_VPS`.

Para revocarla: borra de `~/.ssh/authorized_keys` del servidor la línea que termina en tu llave (la reconoces por el comentario del final) y borra los archivos `id_vps*`.

## compilar-latex.ps1

Compila un reporte a PDF.

| Parámetro | Descripción |
|---|---|
| `-Carpeta` | Carpeta que contiene el `.tex` |
| `-Nombre` | Nombre del `.tex` sin extensión |
| `-SinBibliografia` | Omite `biber` (una sola pasada extra de `pdflatex`) |

Con bibliografía: `pdflatex` → `biber` → `pdflatex` ×2. Sin ella: `pdflatex` ×2. Usa `build\` como directorio de salida y copia el PDF a la carpeta.

```powershell
& "$P\herramientas\compilar-latex.ps1" -Carpeta "$P\SonarQube" -Nombre SonarQube
& "$P\herramientas\compilar-latex.ps1" -Carpeta "$P\Bienestar emocional" -Nombre BienestarEmocional -SinBibliografia
```

Si falla, imprime las líneas de error (`!`) del log. Requiere MiKTeX (`pdflatex`, `biber`) en el `PATH`.

## capturar-ventana.ps1

Captura una ventana con `PrintWindow` (funciona aunque quede detrás de otra) y la guarda como PNG.

| Parámetro | Descripción |
|---|---|
| `-Salida` | Ruta del archivo de imagen |
| `-Proceso` | Proceso de la ventana (por defecto `WindowsTerminal`) |
| `-TituloContiene` | Texto que debe contener el título de la ventana |

```powershell
& "$P\herramientas\capturar-ventana.ps1" -Salida "$P\Yugabyte\imagenes\02_contenedor_yugabyte.png"
```

Advertencias:

- Toma la **primera** ventana del proceso que coincida; si tienes varias de Windows Terminal, usa `-TituloContiene`.
- Captura la ventana completa: revisa que no se vean contraseñas, tokens ni la IP del servidor.
- No lo uses con Chrome: muestra tus pestañas y marcadores.
- Si sale en negro, la ventana está minimizada; restáurala.

## teclear-en-terminal.ps1

Escribe líneas en la pestaña activa de Windows Terminal con `SendKeys`. **No se volvió a ejecutar al consolidarlo; pruébalo con un `echo` antes de usarlo en serio.**

| Parámetro | Descripción |
|---|---|
| `-Lineas` | Una o varias líneas a teclear (cada una termina con Enter) |
| `-PausaMs` | Pausa entre líneas (700 por defecto) |

```powershell
& "$P\herramientas\teclear-en-terminal.ps1" -Lineas 'podman ps','free -h'
```

Comportamiento y límites:

- Activa la ventana de Windows Terminal y **aborta sin teclear nada** si no queda en primer plano.
- Escapa `+ ^ % ~ ( ) { } [ ]` entre llaves.
- Los acentos y la ñ se pierden con `SendKeys`; evítalos o usa `U&'...\00f3...'` en SQL.
- No lo uses para contraseñas: esas las escribes tú.
- Teclea en la pestaña activa: confirma que es la correcta antes de ejecutar.
