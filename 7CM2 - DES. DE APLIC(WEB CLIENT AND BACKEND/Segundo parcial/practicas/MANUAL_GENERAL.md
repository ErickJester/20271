# Manual general de las entregas del Segundo parcial (C704, 7CM2)

Reúne en un solo archivo el `LEEME.md` de las herramientas y los cinco manuales de usuario. Cada parte conserva su contenido original; las referencias a `..\herramientas\LEEME.md` apuntan a la Parte 1 de este documento.

## Contenido

1. Herramientas de apoyo y variables de entorno globales
2. Instalación y configuración de Git
3. Mi caja de herramientas para el bienestar emocional
4. Envío de correos con Spring Boot y Gmail
5. YugabyteDB con la API de eventos
6. SonarQube con la API de frases

Marcadores a sustituir en todo el documento: `IP_DEL_VPS`, `TU_CORREO`, `<contrasena_propia>`, `<contrasena_db>`, `<token>`.

---

# Parte 1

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


---

# Parte 2

# Manual: Instalación y configuración de Git (reporte `InstalacionGit.pdf`)

Este manual explica, paso a paso, cómo se obtuvo el entregable de Git: el entorno aislado que se usó, los scripts, cómo se tomaron las capturas, cómo se compiló el PDF y qué hacer cuando algo falla. Todo se hizo en PowerShell 5.1 y Git Bash sobre Windows 11.

## Requisito previo (no cuenta como interacción)

Este manual **da por hecho** que, antes de leerlo, ya definiste como variables de usuario `GIT_USER_NAME` y `GIT_USER_EMAIL` (comandos en 4.3 y en `..\herramientas\LEEME.md`) y que abres una Git Bash nueva para que las vea.

## Interacciones de usuario de este manual: 3

Los pasos marcados como **INTERACCIÓN DE USUARIO** son los que no se pueden automatizar: hay que esperar a que la persona actúe antes de continuar.

| # | Dónde | Qué haces tú |
|---|---|---|
| 1 | 4.2 | Aceptar el aviso de permisos (UAC) o el reinicio que pida WSL |
| 2 | 4.6 | Revisar las seis imágenes y decidir si se quedan |
| 3 | 4.7 | Confirmar que se borra la distribución Debian |

## 1. Qué se entrega

| Archivo | Descripción |
|---|---|
| `InstalacionGit.pdf` | Reporte final con portada, índices, introducción, conceptos, desarrollo, resultados, conclusiones y referencias |
| `InstalacionGit.tex` | Fuente LaTeX del reporte |
| `referencias.bib` | Bibliografía (página oficial de Git, Pro Git, documentación de `git config`) |
| `imagenes/00_descarga_gitscm.png` | Página oficial de instalación en Linux |
| `imagenes/01_antes.png` | Debian sin Git (`command not found`) |
| `imagenes/02_instalacion.png` | `apt-get install -y git` |
| `imagenes/03_version.png` | `git --version`, `which git`, `apt-cache policy git` |
| `imagenes/04_config.png` | `git config --global ...` y `--list` |
| `imagenes/05_prueba.png` | `git init`, `git add`, `git commit`, `git log`, `git status` |

## 2. Por qué se usó un entorno aislado

Tu Windows ya tiene Git instalado y la distribución `Ubuntu` de WSL es la de Docker, así que instalar ahí no demostraba nada y habría alterado tu equipo. Para tener un Linux limpio, sin Git, se creó una distribución **Debian** de WSL desechable. Al terminar se borró, y tu Git de Windows, tu Ubuntu y Docker quedaron intactos.

## 3. Requisitos

- Windows 11 con WSL 2 (`wsl --version` responde).
- Google Chrome en `C:\Program Files\Google\Chrome\Application\chrome.exe`.
- MiKTeX con `pdflatex` y `biber` en el PATH (`pdflatex --version`, `biber --version`).
- Git Bash (viene con Git para Windows), para ejecutar el bloque que crea los scripts.
- Conexión a internet (descarga de Debian, `apt-get` y la página de Git).

## 4. Paso a paso

### 4.1 Revisar qué aislamiento hay disponible

```powershell
wsl -l -v
Test-Path "$env:WINDIR\System32\WindowsSandbox.exe"
docker version --format '{{.Server.Version}}'
winget --version
```

Se confirmó que WSL existe y que la distribución `Ubuntu` es la de Docker (no se tocó).

### 4.2 Instalar Debian sin abrirlo

> **INTERACCIÓN DE USUARIO 1/3:** si Windows muestra el aviso de permisos (UAC) o pide reiniciar, acéptalo y espera a que termine antes de seguir.

```powershell
wsl --install -d Debian --no-launch
wsl -l -q
```

`--no-launch` evita que pida crear un usuario. Se entra siempre como `root` con `-u root`. Comprobación:

```powershell
wsl -d Debian -u root -- bash -c "grep PRETTY_NAME /etc/os-release; which git || echo 'sin git'"
```

Debe decir Debian GNU/Linux 13 y `sin git`.

### 4.3 Crear la carpeta de trabajo y los scripts de cada paso

Se usa una carpeta fuera del repositorio. Ajusta la ruta si quieres otra, pero **sin espacios**:

```powershell
$env:GITCAP = "$env:TEMP\git-cap"
New-Item -ItemType Directory -Force $env:GITCAP | Out-Null
```

> **Requisito previo (ya hecho, solo referencia):** así se definieron tu usuario y correo reales de Git (son tus datos; no se inventan). Las variables de usuario solo las ven los procesos que se abren después, así que usa una **Git Bash nueva**. Quien automatiza solo usa los nombres `GIT_USER_NAME` y `GIT_USER_EMAIL`.
>
> ```powershell
> [Environment]::SetEnvironmentVariable('GIT_USER_NAME', 'tu_usuario_git', 'User')
> [Environment]::SetEnvironmentVariable('GIT_USER_EMAIL', 'tu_correo@ejemplo.com', 'User')
> ```

En **Git Bash**, pega este bloque completo. Crea `lib.sh` y los cinco scripts `01_antes.sh` ... `05_prueba.sh`:

```bash
S="$(cygpath -u "$TEMP")/git-cap"; mkdir -p "$S"; cd "$S"
cat > lib.sh <<'EOF'
printf '\033]0;GITCAP\007'
clear
run() { printf '\033[1;32mroot@debian\033[0m:\033[1;34m~\033[0m# %s\n' "$*"; eval "$@"; }
export HOME=/root
cd /root
EOF
mk() { n=$1; shift; { echo 'D=$(dirname "$0"); . "$D/lib.sh"'; printf '%s\n' "$@"; echo 'touch "$D/'$n'.done"; sleep 45'; } > $n.sh; }
mk 01_antes "run 'grep PRETTY_NAME /etc/os-release'" "run 'uname -r'" "printf '\\033[1;32mroot@debian\\033[0m:\\033[1;34m~\\033[0m# git --version\\n'; bash -c 'git --version'"
mk 02_instalacion "apt-get update -qq >/dev/null 2>&1" "run 'apt-get install -y git 2>&1 | tail -n 22'"
mk 03_version "run 'git --version'" "run 'which git'" "run 'apt-cache policy git | head -n 3'"
mk 04_config "run 'git config --global user.name \"$GIT_USER_NAME\"'" "run 'git config --global user.email \"$GIT_USER_EMAIL\"'" "run 'git config --global init.defaultBranch main'" "run 'git config --global --list'"
mk 05_prueba "rm -rf /root/practica" "run 'git init practica'" "run 'cd practica'" "run 'echo \"# Practica de Git\" > README.md'" "run 'git add README.md'" "run 'git commit -m \"Primer commit\"'" "run 'git log --oneline'" "run 'git status'"
ls
```

Qué hace cada pieza:

- `printf '\033]0;GITCAP\007'` pone el título `GITCAP` a la ventana. Con ese título el script de captura encuentra la ventana correcta.
- `run` imprime un prompt falso `root@debian:~#` en verde y azul antes de cada comando y luego lo ejecuta, para que la captura se vea como una sesión real.
- Cada script termina con `touch NN.done` (señal de "ya terminé") y `sleep 45` (mantiene la ventana abierta mientras se captura).
- `04_config.sh` toma tu usuario y correo de `GIT_USER_NAME` y `GIT_USER_EMAIL` en el momento de crear el script. Si salen vacíos (`echo "$GIT_USER_NAME"` no imprime nada), la Git Bash es anterior a la variable: ábrela de nuevo.

### 4.4 Crear el script que abre, captura y cierra cada ventana

Guarda esto como `$env:GITCAP\cap.ps1` (codificación UTF-8):

```powershell
param($S,$Out)
Add-Type -AssemblyName System.Drawing
Add-Type @"
using System; using System.Runtime.InteropServices;
public class W {
 [DllImport("user32.dll")] public static extern IntPtr FindWindow(string c,string t);
 [DllImport("user32.dll")] public static extern bool PrintWindow(IntPtr h,IntPtr dc,uint f);
 [DllImport("user32.dll")] public static extern bool GetWindowRect(IntPtr h,out RECT r);
 [DllImport("user32.dll")] public static extern bool SetProcessDpiAwarenessContext(IntPtr v);
 [DllImport("user32.dll")] public static extern bool PostMessage(IntPtr h,uint m,IntPtr w,IntPtr l);
 public struct RECT { public int L,T,R,B; }
}
"@
[W]::SetProcessDpiAwarenessContext([IntPtr](-4)) | Out-Null
New-Item -ItemType Directory -Force $Out | Out-Null
$linux = (wsl -d Debian -u root -- wslpath -a ($S.Replace([char]92,[char]47))).Trim()
foreach ($n in '01_antes','02_instalacion','03_version','04_config','05_prueba') {
  Start-Process conhost.exe -ArgumentList "wsl.exe -d Debian -u root -- bash $linux/$n.sh"
  $t = 0; while (-not (Test-Path "$S\$n.done") -and $t -lt 240) { Start-Sleep 1; $t++ }
  Start-Sleep 2
  $h = [W]::FindWindow([NullString]::Value,'GITCAP')
  if ($h -eq [IntPtr]::Zero) { "$n : ventana no encontrada"; continue }
  $r = New-Object W+RECT; [W]::GetWindowRect($h,[ref]$r) | Out-Null
  $bmp = New-Object System.Drawing.Bitmap ($r.R-$r.L), ($r.B-$r.T)
  $g = [System.Drawing.Graphics]::FromImage($bmp); $dc = $g.GetHdc()
  [W]::PrintWindow($h,$dc,2) | Out-Null
  $g.ReleaseHdc($dc); $bmp.Save("$Out\$n.png"); $g.Dispose(); $bmp.Dispose()
  [W]::PostMessage($h,0x10,[IntPtr]::Zero,[IntPtr]::Zero) | Out-Null
  Start-Sleep 2
  "$n : capturada"
}
```

Detalles que importan:

- **`conhost.exe`** abre una consola clásica en lugar de Windows Terminal. Así la ventana tiene el título `GITCAP` y se puede localizar con `FindWindow`.
- **`PrintWindow` con el indicador `2`** (`PW_RENDERFULLCONTENT`) captura el contenido de la ventana aunque esté tapada por otras.
- **`SetProcessDpiAwarenessContext(-4)`** evita capturas recortadas con la escala de pantalla de Windows.
- **`PostMessage(... 0x10 ...)`** envía `WM_CLOSE` para cerrar la ventana al terminar.

### 4.5 Dejar Debian en el estado inicial y ejecutar todo

Antes de capturar el paso 1, Debian **no debe tener Git** ni residuos:

```powershell
wsl -d Debian -u root -- bash -c 'apt-get purge -y git git-man >/dev/null 2>&1; apt-get autoremove --purge -y >/dev/null 2>&1; rm -rf /root/.gitconfig /root/practica; which git || echo sin git'
Remove-Item "$env:GITCAP\*.done" -ErrorAction SilentlyContinue
```

Después, ejecuta las capturas de las ventanas y la de la página oficial:

```powershell
$Out = "C:\Users\Samsung\Desktop\20271\7CM2 - DES. DE APLIC(WEB CLIENT AND BACKEND\Segundo parcial\practicas\Instalacion Git\imagenes"
powershell -NoProfile -ExecutionPolicy Bypass -File "$env:GITCAP\cap.ps1" -S $env:GITCAP -Out $Out
& "C:\Program Files\Google\Chrome\Application\chrome.exe" --headless=new --disable-gpu --hide-scrollbars --window-size=1280,900 --screenshot="$Out\00_descarga_gitscm.png" "https://git-scm.com/install/linux" 2>$null | Out-Null
Get-ChildItem $Out | Select-Object Name,Length
```

Debe imprimir `01_antes : capturada` ... `05_prueba : capturada` y listar seis PNG. La captura 02 tarda porque instala Git de verdad.

### 4.6 Revisar cada imagen

> **INTERACCIÓN DE USUARIO 2/3:** abre las seis imágenes tú mismo y confirma que cada una se ve bien y no muestra datos que no quieras publicar. No sigas al 4.7 hasta aprobarlas.

Abre las seis imágenes y comprueba:

- `01_antes.png` muestra `command not found` en `git --version`.
- `03_version.png` muestra la versión instalada. Si la versión no es la 2.47.3 de Debian 13, ajusta la frase del apartado "Resultados" del `.tex`.
- `04_config.png` muestra tu nombre y tu correo reales. Si prefieres no mostrar tu correo, cámbialo antes de capturar.

### 4.7 Borrar el entorno desechable

> **INTERACCIÓN DE USUARIO 3/3:** `wsl --unregister` elimina Debian y todo su contenido de forma irreversible. Confirma que ya no necesitas repetir capturas antes de ejecutarlo.

Cuando las imágenes estén bien:

```powershell
wsl --unregister Debian
wsl -l -q
git --version
```

`wsl -l -q` ya no debe listar Debian. Tu `git --version` de Windows sigue funcionando.

### 4.8 Compilar el PDF

Con el script compartido (ver `..\herramientas\LEEME.md`):

```powershell
$P = "C:\Users\Samsung\Desktop\20271\7CM2 - DES. DE APLIC(WEB CLIENT AND BACKEND\Segundo parcial\practicas"
& "$P\herramientas\compilar-latex.ps1" -Carpeta "$P\Instalacion Git" -Nombre InstalacionGit
```

Si prefieres hacerlo a mano, es el mismo flujo (dos pasadas extra para el índice y las figuras):

```powershell
cd "$P\Instalacion Git"
New-Item -ItemType Directory -Force build | Out-Null
pdflatex -interaction=nonstopmode -halt-on-error -output-directory=build InstalacionGit.tex
biber --input-directory=build --output-directory=build InstalacionGit
pdflatex -interaction=nonstopmode -output-directory=build InstalacionGit.tex
pdflatex -interaction=nonstopmode -output-directory=build InstalacionGit.tex
Copy-Item build\InstalacionGit.pdf . -Force
```

El PDF debe tener portada, índice de contenido, de figuras y de tablas, y las seis figuras con su numeración.

## 5. Caminos alternos y errores conocidos

| Síntoma | Causa | Solución |
|---|---|---|
| `wslpath: ... no such file` o la ruta sale vacía | Se usó `-replace '\\','/'`, que PowerShell interpreta como expresión regular | Usar `$S.Replace([char]92,[char]47)` como en `cap.ps1` |
| `ventana no encontrada` en todos los pasos | `FindWindow` con `$null` se marshaliza mal | Pasar `[NullString]::Value` en lugar de `$null` |
| `ventana no encontrada` aunque la consola se abre | El título `GITCAP` no se aplicó | Confirmar que `lib.sh` tiene el `printf '\033]0;GITCAP\007'`; probar con `Get-Process \| ? MainWindowTitle -eq 'GITCAP'` |
| La captura 01 muestra Git instalado | Quedó Git de una corrida anterior | Repetir el `apt-get purge` de 4.5 y borrar los `.done` |
| La captura 01 no muestra el mensaje de error | `run` ejecuta con `eval` y oculta el error de comando inexistente | Usar la variante con `printf` + `bash -c 'git --version'` (ya incluida) |
| `.done` nunca aparece (240 s) | `apt-get` sin red | Revisar `wsl -d Debian -u root -- ping -c1 deb.debian.org`; reintentar |
| `wsl --install` no funciona | WSL desactualizado | `wsl --update` y reintentar |

**Alternativas si WSL no se puede usar:**

1. **Contenedor Debian**: `docker run --rm -it debian:13 bash`, y dentro `apt-get update && apt-get install -y git`. Captura la ventana con `herramientas\capturar-ventana.ps1`.
2. **Windows Sandbox** (si el Windows lo incluye): permite instalar Git for Windows en un entorno limpio que se destruye al cerrar.
3. **Captura manual**: ejecuta los comandos de `0X_*.sh` a mano en una terminal Debian y captura con `Win + Shift + S`; guarda con los mismos nombres en `imagenes/`.

## 6. Archivos creados o modificados

- Creados: `InstalacionGit.tex`, `InstalacionGit.pdf`, `referencias.bib`, `build/`, `imagenes/00..05`.
- Fuera del repositorio (temporales): scripts en `%TEMP%\git-cap`, y la distribución Debian de WSL, que se eliminó.
- No se modificó: tu Git de Windows ni tu configuración global de Git.


---

# Parte 3

# Manual: Mi caja de herramientas para el bienestar emocional (`BienestarEmocional.pdf`)

Esta actividad no lleva código ni capturas de pantalla: es un reporte de lectura y reflexión personal. Este manual explica cómo se obtuvo el material de Moodle, cómo se construyó el reporte con tus respuestas y cómo se compila el PDF.

## Interacciones de usuario de este manual: 4

Los pasos marcados como **INTERACCIÓN DE USUARIO** son los que no se pueden automatizar: hay que esperar a que la persona actúe antes de continuar.

| # | Dónde | Qué haces tú |
|---|---|---|
| 1 | 3 | Tener la sesión de Moodle iniciada en Chrome |
| 2 | 4 | Responder la entrevista (termómetro, diálogo interno, caso de Alex, plan, conclusión) |
| 3 | 4, punto 4 | Hacer el experimento de dos días y contar qué pasó |
| 4 | 6 | Leer el PDF completo y corregir lo que no sea cierto en tu caso |

## 1. Qué se entrega

| Archivo | Descripción |
|---|---|
| `BienestarEmocional.pdf` | Reporte final de una sola pasada de compilación, sin índices ni bibliografía |
| `BienestarEmocional.tex` | Fuente LaTeX con portada y cinco secciones |

Secciones del reporte, en orden:

1. **Análisis y reflexión inicial**: mi termómetro emocional (4 preguntas) y el diálogo interno.
2. **Mi caso de estudio: el colapso de Alex**: cuatro herramientas recomendadas y cuándo buscar ayuda.
3. **Experimento personal**: dos herramientas practicadas durante dos días (día 1 en casa con el proyecto de la biblioteca, día 2 en la clase de inglés) y un balance.
4. **Mi plan de autocuidado**: hábito, cambio pequeño y cómo medirlo.
5. **Conclusión**.

## 2. Principio de este entregable

**El contenido es tuyo.** Las respuestas del reporte (cómo te sientes, qué pensamiento te afecta, qué hiciste en el experimento, tu hábito de sueño) salieron de tus respuestas en el chat. Nadie puede inventarlas por ti, y el profesor evalúa tu experiencia. Si algo no es cierto en tu caso, **cámbialo antes de entregar** en el `.tex`. Lo único que se automatizó fue la lectura del material y el formato.

## 3. Cómo se obtuvo el material de Moodle

> **INTERACCIÓN DE USUARIO 1/4:** inicia sesión en Moodle en tu Chrome antes de empezar. Si la sesión caduca durante la lectura, vuelve a iniciarla tú; las credenciales no se comparten.

La actividad en Moodle (`https://moodle.asuncionez.com/mod/page/view.php?id=231`) mostraba una presentación incrustada, no texto. Para leerla se usó Claude in Chrome sobre tu sesión ya iniciada:

1. Abrir una pestaña nueva del grupo de Chrome y navegar a la URL de la actividad.
2. Intentar extraer el texto con `get_page_text` y con JavaScript sobre los `iframe`. La presentación no exponía texto legible.
3. Reducir el zoom de la página para ver la diapositiva completa y desplazarla:

   ```javascript
   document.documentElement.style.zoom='0.55'; window.scrollTo(0, 230); 'ok'
   ```

4. Avanzar diapositiva por diapositiva con clics sobre el botón "siguiente" y una captura por cada una.
5. Leer cada captura para recuperar el contenido: instrucciones de la entrega, el termómetro emocional, el caso de Alex, la lista numerada de herramientas, el experimento de dos días y el plan de autocuidado.
6. Cerrar la pestaña usada.

**Camino alterno si esto falla** (el visor cambia, la sesión caduca o el zoom corta la diapositiva):

- Abre la actividad tú mismo, descarga la presentación (si hay botón de descarga) y pásale la ruta del archivo a quien lo procese.
- Pega el texto de cada diapositiva en el chat.
- Toma capturas con `Win + Shift + S` de cada diapositiva y compártelas.

## 4. Cómo se obtuvieron tus respuestas

> **INTERACCIÓN DE USUARIO 2/4:** responde tú cada pregunta de la entrevista, una a la vez. El reporte no puede avanzar sin tus respuestas.

> **INTERACCIÓN DE USUARIO 3/4 (punto 4 de la lista):** el experimento de dos días solo lo puedes hacer tú. Practica las herramientas y avisa qué hiciste cada día; hasta entonces ese apartado queda como pendiente.

Se hizo una entrevista guiada, una pregunta a la vez y en el mismo orden de la actividad:

1. Termómetro emocional: qué sientes, qué lo provocó, qué necesitas, qué puedes hacer para cuidarte.
2. Diálogo interno: pensamiento que más te afecta y alternativa realista.
3. Caso de Alex: cuatro herramientas de la lista numerada (se eligieron la 4, la 7, la 1 y la 2) con la razón de cada una, y en qué momento debe buscar ayuda.
4. Experimento: qué herramientas elegiste, qué hiciste cada día, si funcionó, qué fue difícil y qué adaptaste. Quedó marcado como pendiente hasta que lo hiciste; después se completó con tus respuestas del día 1 (práctica de la biblioteca con ciclos de 15 y 5 minutos) y del día 2 (clase de inglés con 25 minutos de atención y descansos de menos de dos minutos).
5. Plan de autocuidado: hábito (sueño), cambio concreto (dormir a las 10 de la noche con una rutina) y medición (libreta o notas del celular).
6. Conclusión en una o dos frases propias.

**Redacción:** las respuestas se ordenaron y se pasaron a prosa en primera persona, sin cambiar su significado ni agregar hechos que no dijiste.

## 5. Estructura técnica del `.tex`

- Clase `article` a 10 pt, A4, márgenes de 2 cm.
- Paquetes: `geometry`, `fontenc` (T1), `lmodern`, `babel` en español con `es-tabla` y `es-noquoting`, `xcolor` con `dvipsnames` y `csquotes` (para `\enquote{...}`, las comillas).
- Colores del IPN y de ESCOM: `colorIPN` = `rgb(0.5, 0, 0.13)` y `colorESCOM` = `rgb(0, 0.5, 1)`.
- Portada con instituto, escuela, materia, título, profesor, nombre del alumno, boleta, grupo y `\today`.
- Secciones en `colorIPN` y subsecciones en `colorESCOM`.
- No usa `biblatex` ni `\tableofcontents`, así que **no se necesita `biber`**.

## 6. Compilar el PDF

```powershell
$P = "C:\Users\Samsung\Desktop\20271\7CM2 - DES. DE APLIC(WEB CLIENT AND BACKEND\Segundo parcial\practicas"
& "$P\herramientas\compilar-latex.ps1" -Carpeta "$P\Bienestar emocional" -Nombre BienestarEmocional -SinBibliografia
```

A mano:

```powershell
cd "$P\Bienestar emocional"
New-Item -ItemType Directory -Force build | Out-Null
pdflatex -interaction=nonstopmode -halt-on-error -output-directory=build BienestarEmocional.tex
Copy-Item build\BienestarEmocional.pdf . -Force
```

> **INTERACCIÓN DE USUARIO 4/4:** lee el PDF completo y corrige en el `.tex` cualquier frase que no sea cierta en tu caso antes de subirlo a Moodle.

Revisión del resultado: el PDF debe tener portada y unas pocas páginas, sin recuadros rojos de "PENDIENTE". Si buscas esa palabra en el `.tex` no debe aparecer:

```powershell
Select-String -Path "$P\Bienestar emocional\BienestarEmocional.tex" -Pattern "PENDIENTE"
```

## 7. Errores conocidos y soluciones

| Síntoma | Causa | Solución |
|---|---|---|
| `File 'csquotes.sty' not found` | Falta el paquete en MiKTeX | Aceptar la instalación automática o `mpm --install=csquotes` |
| Comillas raras o `\enquote` indefinido | Se quitó `csquotes` | Mantener `\usepackage{csquotes}` |
| Acentos o ñ rotos | Archivo guardado en codificación distinta | Guardar el `.tex` en UTF-8 |
| Aparece un recuadro rojo con "PENDIENTE" | Falta completar el experimento | Reemplazarlo por tu texto real (sección 4, punto 4) |
| El PDF no se actualiza | Visor con el archivo abierto | Cerrar el visor y volver a copiar `build\...pdf` |

## 8. Archivos creados o modificados

- Creados: `BienestarEmocional.tex`, `BienestarEmocional.pdf`, `build/`.
- Modificado después: el `.tex`, para sustituir el aviso de experimento pendiente por tus respuestas reales.


---

# Parte 4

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


---

# Parte 5

# Manual: YugabyteDB con la API de eventos (`Yugabyte.pdf`)

Este manual describe, paso por paso, cómo se montó YugabyteDB en el VPS, cómo se conectó el proyecto `apieventos2` y cómo se obtuvo cada captura del reporte, para que puedas repetir el resultado y recompilar el PDF.

Marcadores que debes sustituir: `IP_DEL_VPS` (IP del servidor de tu compañero), `<contrasena_propia>` (la contraseña que tú elijas para la base). **Las contraseñas las escribes tú; nunca se pegan en el chat ni en el reporte.**

## Requisito previo (no cuenta como interacción)

Este manual **da por hecho** que, antes de leerlo, ya definiste `DB_PASSWORD` como variable de usuario, con la misma contraseña que usarás en `ALTER USER` (comando en la sección 6 y en `..\herramientas\LEEME.md`). Con eso, la API arranca sin pedir ningún dato.

## Interacciones de usuario de este manual: 5

Los pasos marcados como **INTERACCIÓN DE USUARIO** son los que no se pueden automatizar: hay que esperar a que la persona actúe antes de continuar.

| # | Dónde | Qué haces tú |
|---|---|---|
| 1 | 2 | Avisar al profesor que la base es autohospedada |
| 2 | 3, paso 1 | Escribir la contraseña SSH del servidor |
| 3 | 4, paso 2 | Escribir la contraseña de la base (`ALTER USER`) |
| 4 | 6, ventana 1 | Escribir la contraseña SSH para abrir el túnel |
| 5 | 10 | Decidir (con el dueño del servidor) si se borra el contenedor y su volumen |

Opcional: con una llave SSH en lugar de contraseña desaparecen las interacciones 2 y 4 (quedarían 3). Ver `..\herramientas\LEEME.md`, sección "Llave SSH".

## 1. Qué se entrega

| Archivo | Descripción |
|---|---|
| `Yugabyte.pdf` | Reporte final |
| `Yugabyte.tex`, `referencias.bib` | Fuentes LaTeX y bibliografía (biber) |
| `imagenes/02_contenedor_yugabyte.png` | Contenedor activo y registro de arranque |
| `imagenes/03_base_gestioneventos.png` | Lista de bases (`\l`) con `gestioneventos` |
| `imagenes/04_hibernate_crea_tablas.png` | Registro de Hibernate creando tablas |
| `imagenes/05_api_iniciada.png` | API iniciada (Tomcat 8080, `Started`) |
| `imagenes/06_api_lista_eventos.jpg` | `GET /api/v1/eventos` en el navegador |
| `imagenes/07_*` | Consulta SQL de los datos guardados |

## 2. Decisión de arquitectura y por qué

La práctica pedía una base en la plataforma de Yugabyte (Aeon, en la nube). El *endpoint* del clúster nunca resolvió en el DNS desde tu red (`nslookup` y `Resolve-DnsName` fallaban), por lo que no se pudo conectar. Se optó por **autohospedar YugabyteDB en el VPS** con Podman. Es la misma base (YSQL, compatible con PostgreSQL), pero en tu infraestructura.

- > **INTERACCIÓN DE USUARIO 1/5:** escribe tú al profesor para decirle que la base es autohospedada y por qué.
- **Avisa al profesor** que la base es autohospedada y por qué (evidencia: captura del fallo de DNS, si la conservas).
- Alternativa si el DNS de Aeon sí te resuelve: crea el clúster gratuito en Aeon, copia el *host*, y salta a la sección 6 usando ese host en `DB_URL` (con `?sslmode=require` y el puerto 5433).

## 3. Preparar el servidor (lo hace el usuario por SSH)

> **INTERACCIÓN DE USUARIO 2/5:** abre PowerShell, ejecuta el `ssh` y escribe tú la contraseña del servidor. Avisa cuando estés dentro.

1. Abre PowerShell y conéctate (tú escribes la contraseña):

   ```powershell
   ssh root@IP_DEL_VPS
   ```

2. Revisa, solo lectura, que haya recursos y que el puerto elegido esté libre:

   ```bash
   podman ps -a
   free -h
   df -h /
   ss -tlnp
   ```

   Resultado del día: 23 GiB de memoria (19 libres), 272 GiB de disco libres; los puertos 5432 y 5433 ya estaban ocupados por otras bases, por eso YSQL se publica en **5434**.

3. Descarga la imagen y crea el contenedor:

   ```bash
   podman pull docker.io/yugabytedb/yugabyte:latest
   ```

   ```bash
   podman run -d --name yugabyte-eventos -p 127.0.0.1:5434:5433 -v yugabyte-eventos-data:/home/yugabyte/yb_data docker.io/yugabytedb/yugabyte:latest bin/yugabyted start --base_dir=/home/yugabyte/yb_data --background=false --tserver_flags="ysql_enable_auth=true"
   ```

   - `127.0.0.1:5434:5433`: solo escucha en el propio servidor (no se expone a internet).
   - `-v yugabyte-eventos-data`: volumen persistente.
   - `ysql_enable_auth=true`: exige contraseña.
   - `--background=false`: mantiene el proceso en primer plano para que el contenedor no termine.

4. Espera ~1 minuto y revisa el arranque:

   ```bash
   podman ps
   podman logs --tail 30 yugabyte-eventos
   ```

   Debe aparecer el contenedor `Up` y el mensaje de inicio de YugabyteDB. **Esta salida es la captura `02`.**

### Si falla

| Síntoma | Causa | Solución |
|---|---|---|
| `address already in use` | Puerto 5434 ocupado | Cambia el primero: `-p 127.0.0.1:5435:5433` y usa 5435 también en el túnel y `DB_URL` |
| El contenedor sale en `Exited` | Poca memoria o error de arranque | `podman logs yugabyte-eventos`; libera memoria o revisa `free -h` |
| `short-name resolution` al hacer pull | Podman sin registro por defecto | Usa el nombre completo `docker.io/...` (ya incluido) |
| Permisos del volumen | SELinux/rootless | Añade `:Z` al volumen: `-v yugabyte-eventos-data:/home/yugabyte/yb_data:Z` |

## 4. Crear la contraseña y la base de datos

1. Entra a YSQL dentro del contenedor (en la primera conexión el usuario `yugabyte` no pide contraseña o usa la de fábrica):

   ```bash
   podman exec -it yugabyte-eventos bash -c 'bin/ysqlsh -h $(hostname) -U yugabyte'
   ```

> **INTERACCIÓN DE USUARIO 3/5:** en el prompt `yugabyte=#` escribe tú la contraseña dentro del `ALTER USER`. No se la compartas a nadie. Avisa cuando `\l` muestre la base.

2. En el prompt `yugabyte=#` escribe, **tú mismo**, la contraseña:

   ```sql
   ALTER USER yugabyte WITH PASSWORD '<contrasena_propia>';
   CREATE DATABASE gestioneventos;
   \l
   ```

   `\l` muestra la lista de bases con `gestioneventos`. **Esta salida es la captura `03`.**

3. Para salir: `\q`.

Notas:

- Usa una contraseña fuerte. Una débil (por ejemplo `admin`) funciona pero deja la base fácil de adivinar; cámbiala con otro `ALTER USER` cuando termines.
- Si `ysqlsh` pide contraseña y no la recuerdas: `podman exec -it yugabyte-eventos bash` y arranca `ysqlsh` con `-h $(hostname)`; si ya se activó la autenticación usa la contraseña que fijaste.

## 5. Crear `apieventos2` desde `ApiEventos` (en tu PC)

El proyecto original usaba MySQL y tenía errores de compilación. Se hizo una **copia** para no tocar el original:

```powershell
$o = "C:\Users\Samsung\Desktop\proyectos"
robocopy "$o\ApiEventos" "$o\apieventos2" /E /XD target .idea .git .vscode
```

Cambios hechos en la copia:

1. **`pom.xml`**: se sustituyó la dependencia del controlador MySQL por `org.postgresql:postgresql`.
2. **`application.properties`**:

   ```properties
   spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/gestioneventos}
   spring.datasource.username=${DB_USER:postgres}
   spring.datasource.password=${DB_PASSWORD:}
   spring.jpa.hibernate.ddl-auto=update
   ```

3. **Seguridad**: `UserSecurityService` implementa `UserDetailsService`; `AuthController` devuelve `UserSessionDTO`; `SecurityConfig` define un `SecurityFilterChain` con `BCryptPasswordEncoder`; se eliminó el `UserDetailsService` personalizado duplicado.
4. **Entidad `Usuario`**: se corrigieron las banderas `unique` y `referencedColumnName = "idUsuario"`.
5. Compila para confirmar que no hay errores:

   ```powershell
   cd "$o\apieventos2"
   .\mvnw -q clean package -DskipTests
   ```

Si `mvnw` no existe en la copia, cópialo de otro proyecto Spring Boot (`mvnw`, `mvnw.cmd`, carpeta `.mvn`).

## 6. Túnel SSH y arranque de la API

Abre **dos** ventanas de PowerShell.

> **INTERACCIÓN DE USUARIO 4/5:** en la ventana 1 ejecuta el `ssh -N -L` y escribe tú la contraseña SSH. No mostrará nada y debe quedarse abierta. Avisa cuando esté listo.

> **Requisito previo (ya hecho, solo referencia):** así se definió `DB_PASSWORD`, con la misma contraseña que fijas con `ALTER USER`. Quien automatiza solo usa el nombre `DB_PASSWORD`, sin ver su valor.
>
> ```powershell
> [Environment]::SetEnvironmentVariable('DB_PASSWORD', (Read-Host "Contrasena de la base"), 'User')
> ```
>
> Las variables de usuario las ven solo los procesos que se abran **después**: abre una terminal nueva antes de arrancar la API.

Ventana 1 (túnel; escribes la contraseña SSH y se queda abierta sin mostrar nada):

```powershell
ssh -N -L 5434:127.0.0.1:5434 root@IP_DEL_VPS
```

Ventana 2 (API):

```powershell
cd C:\Users\Samsung\Desktop\proyectos\apieventos2
$env:DB_URL = "jdbc:postgresql://localhost:5434/gestioneventos"
$env:DB_USER = "yugabyte"
.\mvnw spring-boot:run
```

`DB_URL` y `DB_USER` no son secretos y se definen en la sesión; `DB_PASSWORD` ya viene de la variable de usuario. Comprueba sin mostrar el valor con `$env:DB_PASSWORD.Length`. En el registro debe verse:

- Hibernate creando tablas (`create table ...`): **captura `04`**.
- `Tomcat started on port 8080` y `Started ... in N seconds`: **captura `05`**.

### Si falla

| Síntoma | Causa | Solución |
|---|---|---|
| `Connection refused` a `localhost:5434` | Túnel cerrado | Reabre la ventana 1 y verifica con `Test-NetConnection localhost -Port 5434` |
| `password authentication failed` | Contraseña incorrecta o usuario distinto | Repite `$env:DB_PASSWORD`; confirma `DB_USER=yugabyte` |
| `database "gestioneventos" does not exist` | Falta el paso 4 | Crea la base con `CREATE DATABASE` |
| `Port 8080 was already in use` | Otra app en 8080 | Cierra la otra o arranca con `--server.port=8081` y usa ese puerto en las URLs |
| Error `ClassNotFoundException: org.postgresql.Driver` | Dependencia ausente | Revisa el `pom.xml` y ejecuta `.\mvnw clean` |

## 7. Cargar datos de prueba

### Eventos (por la API, con la aplicación corriendo)

```powershell
$u = 'http://localhost:8080/api/v1/eventos'
$eventos = @(
 @{ nombreEvento = 'Jornada de Bienvenida'; descripcionEvento = 'Recepción de alumnos de nuevo ingreso en ESCOM'; fechaCreacion = '2026-12-10' },
 @{ nombreEvento = 'Expo ESCOM 2026'; descripcionEvento = 'Muestra de proyectos académicos de fin de semestre'; fechaCreacion = '2026-12-15' },
 @{ nombreEvento = 'Taller de Spring Boot'; descripcionEvento = 'Taller práctico de APIs REST con Spring Boot y PostgreSQL'; fechaCreacion = '2026-12-18' }
)
foreach ($e in $eventos) {
  $bytes = [Text.Encoding]::UTF8.GetBytes(($e | ConvertTo-Json -Compress))
  Invoke-WebRequest -Uri $u -Method Post -Body $bytes -ContentType 'application/json; charset=utf-8' -UseBasicParsing | Out-Null
}
```

Se envían los bytes en UTF-8 para que los acentos no se corrompan. Si aun así aparecen caracteres raros, corrígelos en SQL (sección siguiente).

### Roles (por SQL)

En `ysqlsh` conectado a `gestioneventos`, inserta cinco filas en la tabla `Rol` con tus nombres de rol. Los acentos se escriben con secuencias Unicode para no depender del teclado remoto:

```sql
UPDATE rol SET descripcion_rol = U&'Administraci\00f3n del sistema' WHERE id_rol = 1;
```

(`\00f3` = ó, `\00e1` = á, `\00e9` = é, `\00ed` = í, `\00fa` = ú, `\00f1` = ñ.) Verifica con `SELECT * FROM rol;`. Ajusta los nombres de columna a los que Hibernate creó (`\d rol`).

## 8. Capturas: cómo se tomó cada una

Regla general: **antes de cada captura, revisa que no se vea la contraseña, la IP del servidor ni otras pestañas/ventanas privadas**. Las que mostraron eso se descartaron y se repitieron.

| Captura | Método |
|---|---|
| `02`, `03` | Terminal con la sesión SSH; ver 8.1 |
| `04`, `05` | Ventana de la API; ver 8.1 |
| `06` | Navegador: abre `http://localhost:8080/api/v1/eventos` y captura la pestaña (ver 8.2) |
| `07` | Terminal con `SELECT` en `ysqlsh`; ver 8.1 |

### 8.1 Capturas de terminal

Opción recomendada (script de la carpeta `herramientas`, ver su `LEEME.md`):

```powershell
$P = "C:\Users\Samsung\Desktop\20271\7CM2 - DES. DE APLIC(WEB CLIENT AND BACKEND\Segundo parcial\practicas"
& "$P\herramientas\capturar-ventana.ps1" -Salida "$P\Yugabyte\imagenes\02_contenedor_yugabyte.png"
```

Pon la ventana de la terminal en primer plano con la información que quieres mostrar y ejecuta el script desde **otra** ventana (el script espera unos segundos y captura la ventana de `WindowsTerminal`).

Camino alterno manual: `Win + Shift + S`, recorta solo el texto relevante y guarda en `imagenes\`.

Camino alterno programático (captura a pantalla completa, solo si no hay nada privado visible):

```powershell
Add-Type -AssemblyName System.Windows.Forms, System.Drawing
$b = [System.Windows.Forms.SystemInformation]::VirtualScreen
$bmp = New-Object Drawing.Bitmap $b.Width, $b.Height
$g = [Drawing.Graphics]::FromImage($bmp)
$g.CopyFromScreen($b.Left, $b.Top, 0, 0, $bmp.Size)
$bmp.Save("$P\Yugabyte\imagenes\captura.png")
```

Importante al automatizar la terminal con teclado: `SendKeys` pierde los paréntesis y los acentos. Escapa `( ) { } [ ] + ^ % ~` entre llaves (por ejemplo `{(}`) y evita acentos en lo que escribes; si necesitas acentos usa las secuencias `U&'...'` de arriba.

### 8.2 Captura del navegador

Con la API corriendo abre `http://localhost:8080/api/v1/eventos`, verifica que sale el JSON con los tres eventos y captura solo esa pestaña (con `Win + Shift + S`, o con la extensión de Chrome si se usa Claude in Chrome con `save_to_disk` y se copia el archivo a `imagenes\06_api_lista_eventos.jpg`). No captures la ventana completa del navegador: muestra pestañas y marcadores personales.

## 9. Compilar el PDF

```powershell
$P = "C:\Users\Samsung\Desktop\20271\7CM2 - DES. DE APLIC(WEB CLIENT AND BACKEND\Segundo parcial\practicas"
& "$P\herramientas\compilar-latex.ps1" -Carpeta "$P\Yugabyte" -Nombre Yugabyte
```

Equivale a: `pdflatex` → `biber` → `pdflatex` ×2, con `-output-directory=build`, y copia `build\Yugabyte.pdf` a la carpeta.

| Síntoma | Solución |
|---|---|
| `File 'xxx.png' not found` | La captura no está en `imagenes\` o el nombre difiere del `.tex` |
| Referencias `[?]` | Falta correr `biber` (usa el script, no solo `pdflatex`) |
| `biber` no encontrado | Instala biber con MiKTeX Console |
| Imagen pasa del margen | Usa la macro `\captura{archivo}{pie}{etiqueta}` que ya escala al ancho |

## 10. Cierre y limpieza

1. Cierra el túnel (Ctrl + C en la ventana 1) y la API (Ctrl + C en la 2). Borra la variable global: `[Environment]::SetEnvironmentVariable('DB_PASSWORD', $null, 'User')`.
2. Cambia la contraseña de la base si usaste una débil.
3. > **INTERACCIÓN DE USUARIO 5/5:** decide tú, y avisa al dueño del servidor, si la base se borra. Los comandos siguientes destruyen los datos sin remedio.

   Si ya no necesitas la base en el VPS:

   ```bash
   podman stop yugabyte-eventos
   podman rm yugabyte-eventos
   podman volume rm yugabyte-eventos-data
   ```

   `volume rm` borra los datos sin posibilidad de recuperarlos.

## 11. Archivos creados o modificados

- Creados en `practicas\Yugabyte\`: `Yugabyte.tex`, `Yugabyte.pdf`, `referencias.bib`, `imagenes\`, `build\`, `MANUAL.md`.
- Creado fuera del repo: `C:\Users\Samsung\Desktop\proyectos\apieventos2\` (copia corregida).
- En el VPS: contenedor `yugabyte-eventos` y volumen `yugabyte-eventos-data`.
- Descartadas: capturas que mostraban contraseñas u otras pestañas.


---

# Parte 6

# Manual: SonarQube con la API de frases (`SonarQube.pdf`)

Describe cómo se desplegó SonarQube en el VPS, cómo se corrigió y analizó el proyecto `apifrases2`, cómo se tomó cada captura y cómo se compila el PDF.

Marcadores: `IP_DEL_VPS` (IP del servidor), `<contrasena_db>` (contraseña de la base de SonarQube), `<token>` (token de análisis). **Contraseñas y token los escribes tú; no se pegan en el chat, en el `pom.xml` ni en el reporte.**

## Requisito previo (no cuenta como interacción)

Este manual **da por hecho** que `SONAR_TOKEN` ya está definido como variable de usuario (comando en la sección 7 y en `..\herramientas\LEEME.md`). Una salvedad: el token solo se puede crear cuando SonarQube ya corre, así que **en una primera instalación desde cero** ese paso aparece como interacción 5. Si el token ya existe de una corrida anterior, se omite.

## Interacciones de usuario de este manual: 6

Los pasos marcados como **INTERACCIÓN DE USUARIO** son los que no se pueden automatizar: hay que esperar a que la persona actúe antes de continuar.

| # | Dónde | Qué haces tú |
|---|---|---|
| 1 | 2 | Escribir la contraseña SSH del servidor |
| 2 | 2, paso 2 | Escribir la contraseña de la base de SonarQube (`read -s`) |
| 3 | 3 | Escribir la contraseña SSH para abrir el túnel |
| 4 | 3 | Entrar a SonarQube y cambiar la contraseña `admin` |
| 5 | 4, punto 1 | Generar el token de análisis y definir `SONAR_TOKEN` (solo en la primera instalación) |
| 6 | 10 | Revocar el token y decidir si se borra SonarQube del servidor |

Opcional: con una llave SSH en lugar de contraseña desaparecen las interacciones 1 y 3 (quedarían 4). Ver `..\herramientas\LEEME.md`, sección "Llave SSH".

## 1. Qué se entrega

| Archivo | Descripción |
|---|---|
| `SonarQube.pdf` | Reporte (13 páginas) |
| `SonarQube.tex`, `referencias.bib` | Fuentes (biber) |
| `imagenes/01_contenedores_sonarqube.png` | `podman ps` con `sonarqube` y `sonarqube-db` |
| `imagenes/02_perfil.jpg` | Perfil "Sonar way comprehensive" (608 reglas) |
| `imagenes/03_gate_condiciones.jpg`, `03b_gate_proyecto.jpg` | Quality gate "Frases 100" y su asignación |
| `imagenes/04_issues_iniciales.jpg` | Issues encontrados en el primer análisis |
| `imagenes/05_actividad.jpg` | Historial: v0.1.0 fallida, v1.0.0 aprobada |
| `imagenes/06a_panel_final.jpg`, `06b_panel_cobertura.jpg` | Panel final y cobertura |
| `imagenes/07_maven_verify.png` | Salida de Maven con 16 pruebas y `ANALYSIS SUCCESSFUL` |

## 2. Desplegar SonarQube en el VPS (por SSH, lo haces tú)

> **INTERACCIÓN DE USUARIO 1/6:** ejecuta el `ssh` y escribe tú la contraseña del servidor. Avisa cuando estés dentro.

```powershell
ssh root@IP_DEL_VPS
```

1. Revisión de solo lectura:

   ```bash
   podman ps -a
   free -h
   df -h /
   ss -tlnp
   ```

   SonarQube necesita ~4 GB; confirma memoria libre antes de seguir.

2. Red, base de datos y volúmenes:

   > **INTERACCIÓN DE USUARIO 2/6:** cuando ejecutes `read -s SONAR_DB_PW`, escribe tú la contraseña de la base (no se ve al teclear) y pulsa Enter. No se comparte.

   ```bash
   podman network create sonarnet
   read -s SONAR_DB_PW
   export SONAR_DB_PW
   ```

   `read -s` te deja escribir la contraseña sin que se vea (escríbela tú y pulsa Enter).

   ```bash
   podman run -d --name sonarqube-db --network sonarnet --memory 1g -e POSTGRES_USER=sonar -e POSTGRES_PASSWORD="$SONAR_DB_PW" -e POSTGRES_DB=sonarqube -v sonar-pg-data:/var/lib/postgresql/data docker.io/library/postgres:17
   ```

3. IP de la base (el nombre de contenedor no resolvió como DNS en esta red):

   ```bash
   podman inspect sonarqube-db --format '{{range .NetworkSettings.Networks}}{{.IPAddress}} {{end}}'
   ```

   Anota la IP (ejemplo: `10.89.3.4`).

4. SonarQube con esa IP en la URL JDBC:

   ```bash
   podman run -d --name sonarqube --network sonarnet --memory 4g --ulimit nofile=131072:131072 -p 127.0.0.1:9000:9000 -e SONAR_JDBC_URL=jdbc:postgresql://IP_DE_LA_DB:5432/sonarqube -e SONAR_JDBC_USERNAME=sonar -e SONAR_JDBC_PASSWORD="$SONAR_DB_PW" -e SONAR_SEARCH_JAVAADDITIONALOPTS=-Dnode.store.allow_mmap=false -v sonar-data:/opt/sonarqube/data -v sonar-extensions:/opt/sonarqube/extensions -v sonar-logs:/opt/sonarqube/logs docker.io/library/sonarqube:community
   ```

   - `127.0.0.1:9000`: solo accesible desde el servidor (se entra por túnel).
   - `allow_mmap=false`: evita ajustar `vm.max_map_count` en un servidor compartido.
   - `--memory 4g`: limita el consumo para no afectar otros servicios.

5. Espera 2–3 minutos y revisa:

   ```bash
   podman logs --tail 30 sonarqube
   podman ps
   curl -s http://localhost:9000/api/system/status
   ```

   Debe responder `"status":"UP"`. **La salida de `podman ps` es la captura `01`.**

### Si falla

| Síntoma | Causa | Solución |
|---|---|---|
| `UnknownHostException: sonarqube-db` | El alias DNS de Podman no se registró | Usa la IP en `SONAR_JDBC_URL` (paso 4) |
| `NoRouteToHostException` | La IP de la base cambió (tras `network disconnect/connect` o reinicio) | Repite el paso 3 y recrea: `podman rm -f sonarqube` y el `run` del paso 4 con la IP nueva |
| `max virtual memory areas vm.max_map_count` | Elasticsearch interno | Ya mitigado con `allow_mmap=false`; si persiste, un administrador debe subir `vm.max_map_count` |
| `status` = `STARTING` mucho tiempo | Arranque lento | Espera; revisa `podman logs sonarqube` |
| Contenedor sale por falta de memoria | Servidor justo | Sube `--memory` o libera otros contenedores |

## 3. Túnel y primer ingreso

> **INTERACCIÓN DE USUARIO 3/6:** en tu PC abre una PowerShell, ejecuta el túnel y escribe tú la contraseña SSH. Debe quedarse abierta. Avisa cuando esté lista.

En tu PC, ventana de PowerShell que debe quedar abierta (escribes la contraseña SSH):

```powershell
ssh -N -L 9000:127.0.0.1:9000 root@IP_DEL_VPS
```

Comprueba:

```powershell
curl.exe -s http://localhost:9000/api/system/status
```

> **INTERACCIÓN DE USUARIO 4/6:** entra tú a SonarQube y elige la nueva contraseña de `admin`. Avisa cuando termines.

Abre `http://localhost:9000`, entra con `admin` / `admin` y cambia la contraseña cuando lo pida (la eliges tú). Si la página queda en "Loading...", espera: es la inicialización de la interfaz. Si `curl` da código 7, el túnel se cayó: reábrelo.

## 4. Token, proyecto, perfil y quality gate (interfaz web)

URLs útiles (con el túnel abierto):

| Qué | URL |
|---|---|
| Crear token | `http://localhost:9000/account/security` |
| Crear proyecto manual | `http://localhost:9000/projects/create?mode=manual` |
| Perfiles de Java | `http://localhost:9000/profiles?language=java` |
| Quality gates | `http://localhost:9000/quality_gates` |
| Gate del proyecto | `http://localhost:9000/project/quality_gate?id=apifrases2` |
| Issues | `http://localhost:9000/project/issues?id=apifrases2&issueStatuses=FIXED&resolved=false` |
| Actividad | `http://localhost:9000/project/activity?id=apifrases2` |
| Panel general | `http://localhost:9000/dashboard?id=apifrases2&codeScope=overall` |

> **INTERACCIÓN DE USUARIO 5/6 (solo en la primera instalación):** genera tú el token en `account/security` y define `SONAR_TOKEN` con el comando de la sección 7, pegándolo en el prompt y nunca en el chat. Avisa cuando esté definido.

1. **Token**: en `account/security`, tipo *Global Analysis Token*, sin caducidad corta. Cópialo una vez; guárdalo solo en una variable de entorno de la sesión (ver sección 7). No lo captures en pantalla. Si se expuso, revócalo en la misma página y crea otro.
2. **Proyecto**: *Project key* `apifrases2`, *Display name* `API Frases`, rama principal `master`/`main`.
3. **Perfil**: en `profiles?language=java`, "Sonar way comprehensive" (608 reglas) como perfil por defecto (⋮ → *Set as default*). Si la página del perfil del proyecto queda cargando (aún no hay lenguajes analizados), fijar el perfil como predeterminado de la instancia resuelve el caso. **Captura `02`.**
4. **Quality gate** "Frases 100": en `quality_gates` crea un gate nuevo con condiciones sobre *código total* (Overall): Coverage < 80 %, Duplicated Lines > 3 %, Issues > 0, Maintainability/Reliability/Security Rating peor que A, Security Hotspots Reviewed < 100 %; se conservan las condiciones por defecto del código nuevo. Asígnalo al proyecto en `project/quality_gate?id=apifrases2`. **Capturas `03` y `03b`.** Un aviso rojo de error sobre `get_ai_code_assurance` al asignar es irrelevante.

## 5. Preparar `apifrases2` en tu PC

Copia del proyecto original (no se toca el original):

```powershell
$o = "C:\Users\Samsung\Desktop\proyectos"
robocopy "$o\Frases7CM2" "$o\apifrases2" /E /XD target .idea .git .vscode
```

### 5.1 Cambios en el código (corrigen los problemas que SonarQube reportó)

| Regla | Problema | Corrección |
|---|---|---|
| S4684 | La entidad `Frase` se usaba como cuerpo de la petición | Nuevo `dto/FraseDTO.java` (record con `@NotBlank` y `@Size`) y `@Valid @RequestBody FraseDTO` |
| S2119 | `new Random()` en cada llamada | Campo `private final SecureRandom random = new SecureRandom();` |
| S6813 | Inyección en campo con `@Autowired` | Inyección por constructor en controlador y servicio |
| S1488 | Variable local devuelta de inmediato | `return` directo de la expresión |
| (otros) | Métodos públicos innecesarios en la interfaz | Se quitó `public` en `FraseServicies` |

Estructura final bajo `src/main/java/com/ipn/mx/`: `dto/FraseDTO.java`, `entidades/dao/FraseDao.java` (`ListCrudRepository<Frase, Long>`), `servicio/FraseServicies.java`, `servicio/FraseServicesimpl.java`, `controlador/FraseController.java`. El controlador lanza `ResponseStatusException(NOT_FOUND, ...)` cuando no existe el id, y `DELETE` devuelve 204.

Credenciales fuera del código, en `application.properties`:

```properties
spring.datasource.username=${DB_USER:root}
spring.datasource.password=${DB_PASSWORD}
```

### 5.2 Pruebas y cobertura

- `src/test/java/com/ipn/mx/servicio/FraseServicesimplTest.java`: 7 pruebas con `@Mock FraseDao` e `@InjectMocks`.
- `src/test/java/com/ipn/mx/controlador/FraseControllerTest.java`: 9 pruebas con `MockMvcBuilders.standaloneSetup`.
- Se eliminó `Frases7Cm2ApplicationTests.java` (necesitaba base de datos real).
- Total: 16 pruebas, sin comentarios en el código.

### 5.3 `pom.xml` y `lombok.config`

Propiedades de Sonar (sin token):

```xml
<sonar.projectKey>apifrases2</sonar.projectKey>
<sonar.projectName>API Frases</sonar.projectName>
<sonar.host.url>http://localhost:9000</sonar.host.url>
<sonar.coverage.exclusions>**/Frases7Cm2Application.java</sonar.coverage.exclusions>
<sonar.coverage.jacoco.xmlReportPaths>target/site/jacoco/jacoco.xml</sonar.coverage.jacoco.xmlReportPaths>
```

Plugins: `jacoco-maven-plugin` 0.8.16 (ejecuciones `preparar-agente` en `prepare-agent` y `reporte` en `report`, fase `verify`) y `sonar-maven-plugin` 5.9.0.7382.

`lombok.config` en la raíz del proyecto:

```properties
lombok.addLombokGeneratedAnnotation = true
```

Sin esa línea, JaCoCo cuenta el código generado por Lombok y baja la cobertura.

## 6. Primer análisis (v0.1.0, falla a propósito) y análisis corregido

El primer análisis se hizo con el código original para mostrar los *issues* y el gate en rojo (**capturas `04` y parte de `05`**).

## 7. Ejecutar el análisis

> **Requisito previo (ya hecho, solo referencia):** así se definió `SONAR_TOKEN`; el token se pega en el prompt, **no** dentro de las comillas ni del texto del comando (si lo haces se imprime y no se guarda). Quien automatiza solo usa el nombre `SONAR_TOKEN`, sin ver su valor.
>
> ```powershell
> [Environment]::SetEnvironmentVariable('SONAR_TOKEN', (Read-Host "Pega el token"), 'User')
> ```
>
> Las variables de usuario las ven solo los procesos que se abran **después**: abre una terminal nueva antes de seguir.

En la terminal nueva, dentro de `apifrases2`, con el túnel abierto, verifica sin mostrar el valor:

```powershell
cd C:\Users\Samsung\Desktop\proyectos\apifrases2
$env:SONAR_TOKEN.Length
```

Debe ser un número mayor que 0. Ejecuta (sin más interacción):

```powershell
.\mvnw clean verify sonar:sonar -Dsonar.token=$env:SONAR_TOKEN -Dsonar.projectVersion=1.0.0
```

Resultado esperado: `Tests run: 16, Failures: 0`, y al final `ANALYSIS SUCCESSFUL` y `BUILD SUCCESS`. **Esa salida es la captura `07`.** En SonarQube el estado pasa a *Passed*: 0 issues, calificaciones A/A/A, cobertura 100 % y duplicación 0 %.

Para el primer análisis (sin pruebas, solo para mostrar problemas): `.\mvnw clean verify -DskipTests sonar:sonar -Dsonar.token=$env:SONAR_TOKEN -Dsonar.projectVersion=0.1.0`.

### Si falla

| Síntoma | Causa | Solución |
|---|---|---|
| `HTTP 401 Unauthorized` | Token vacío/incorrecto/revocado, o terminal anterior a la variable | Abre una terminal nueva; comprueba `.Length`; si sigue, crea otro token y repite la interacción 6 |
| `Read-Host` imprime el token y la variable queda vacía | Pegaste el token dentro del texto del prompt | Usa exactamente `Read-Host "Pega el token"` y pega el token en la línea de respuesta |
| `Connection refused localhost:9000` | Túnel caído | Reabre la ventana del túnel; verifica con `curl.exe` |
| `Unable to find the Java plugin / language not analyzed` | `target/classes` ausente | Usa `clean verify sonar:sonar` en el mismo comando |
| Cobertura menor al 100 % | Lombok o la clase `Application` cuentan | Revisa `lombok.config` y `sonar.coverage.exclusions` |
| `Quality gate failed` | Una condición no se cumple | Abre `project/quality_gate?id=apifrases2` y corrige lo que aparezca en rojo |

## 8. Capturas de la interfaz web (Claude in Chrome)

Se navegó en una pestaña nueva del grupo de Chrome a cada URL de la sección 4 y se tomó la captura de la pestaña (`computer` → `screenshot` con guardado a disco, escala 1). Los archivos quedan en `...\tool-results\mcp-claude-in-chrome-blob-*.jpg`; se copian con:

```powershell
Copy-Item "RUTA\mcp-claude-in-chrome-blob-XXXX.jpg" "$P\SonarQube\imagenes\06a_panel_final.jpg"
```

Qué falló y se descartó:

- `PrintWindow` sobre la ventana de Chrome exponía tus pestañas y marcadores.
- Reducir el zoom con CSS rompía el diseño de la página.
- Capturas recortadas quedaban desalineadas; con `scale` bajo (0.3) salían diminutas. Usa escala 1.
- Cualquier captura que mostrara el token se rehizo y el token se revocó.

Camino alterno manual: abre las URLs en tu navegador, `Win + Shift + S`, y guarda en `imagenes\` con los mismos nombres.

Captura `01` y `07` (terminal): con `herramientas\capturar-ventana.ps1` (ver su `LEEME.md`) o `Win + Shift + S`.

## 9. Compilar el PDF

```powershell
$P = "C:\Users\Samsung\Desktop\20271\7CM2 - DES. DE APLIC(WEB CLIENT AND BACKEND\Segundo parcial\practicas"
& "$P\herramientas\compilar-latex.ps1" -Carpeta "$P\SonarQube" -Nombre SonarQube
```

`pdflatex` → `biber` → `pdflatex` ×2. Errores típicos: imagen no encontrada (nombre distinto en `imagenes\`), `[?]` por no correr biber, y `\_` en nombres con guion bajo dentro de macros (usa `\detokenize{...}`).

## 10. Cierre y limpieza

> **INTERACCIÓN DE USUARIO 6/6:** revoca tú el token en `account/security` y decide, con el dueño del servidor, si se borra SonarQube del VPS. Los borrados de volúmenes no se pueden deshacer.

1. Cierra el túnel (Ctrl + C) y borra el token:

   ```powershell
   [Environment]::SetEnvironmentVariable('SONAR_TOKEN', $null, 'User')
   Remove-Item Env:SONAR_TOKEN -ErrorAction SilentlyContinue
   ```

   y revócalo en `account/security`.
2. Cambia la contraseña `admin` si aún es la inicial.
3. Si ya no hace falta en el VPS (confírmalo con el dueño del servidor; el borrado de volúmenes es irreversible):

   ```bash
   podman rm -f sonarqube sonarqube-db
   podman volume rm sonar-data sonar-extensions sonar-logs sonar-pg-data
   podman network rm sonarnet
   ```

## 11. Archivos creados o modificados

- Creados en `practicas\SonarQube\`: `SonarQube.tex`, `SonarQube.pdf`, `referencias.bib`, `imagenes\`, `build\`, `MANUAL.md`.
- Creado fuera del repo: `C:\Users\Samsung\Desktop\proyectos\apifrases2\` (copia corregida, con pruebas, `lombok.config`, plugins en el `pom.xml`).
- En el VPS: contenedores `sonarqube` y `sonarqube-db`, volúmenes `sonar-*`, red `sonarnet`.
