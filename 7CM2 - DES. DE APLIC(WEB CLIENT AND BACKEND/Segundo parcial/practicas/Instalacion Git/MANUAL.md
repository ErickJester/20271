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
