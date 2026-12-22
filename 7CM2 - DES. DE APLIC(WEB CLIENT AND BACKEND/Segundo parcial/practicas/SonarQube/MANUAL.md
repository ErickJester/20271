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
