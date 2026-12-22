# Manual: YugabyteDB con la API de eventos (`Yugabyte.pdf`)

Este manual describe, paso por paso, cómo se montó YugabyteDB en el VPS, cómo se conectó el proyecto `apieventos2` y cómo se obtuvo cada captura del reporte, para que puedas repetir el resultado y recompilar el PDF.

Marcadores que debes sustituir: `IP_DEL_VPS` (IP del servidor de tu compañero), `<contrasena_propia>` (la contraseña que tú elijas para la base). **Las contraseñas las escribes tú; nunca se pegan en el chat ni en el reporte.**

## Requisito previo (no cuenta como interacción)

Este manual **da por hecho** que, antes de leerlo, ya definiste `DB_PASSWORD` como variable de usuario, con la misma contraseña que usarás en `ALTER USER` (comando en la sección 6 y en `..\00_herramientas\LEEME.md`). Con eso, la API arranca sin pedir ningún dato.

## Interacciones de usuario de este manual: 6

Los pasos marcados como **INTERACCIÓN DE USUARIO** son los que no se pueden automatizar: hay que esperar a que la persona actúe antes de continuar.

| # | Dónde | Qué haces tú |
|---|---|---|
| 1 | 2 | Avisar al profesor que la base es autohospedada |
| 2 | 3, paso 1 | Escribir la contraseña SSH del servidor |
| 3 | 4, paso 2 | Escribir la contraseña de la base (`ALTER USER`) |
| 4 | 6, ventana 1 | Escribir la contraseña SSH para abrir el túnel |
| 5 | 7 | Entrar a la base `gestioneventos` con `c` y escribir la contraseña |
| 6 | 10 | Decidir (con el dueño del servidor) si se borra el contenedor y su volumen |

Opcional: con una llave SSH en lugar de contraseña desaparecen las interacciones 2 y 4 (quedarían 4). Ver `..\00_herramientas\LEEME.md`, sección "Llave SSH".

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

- > **INTERACCIÓN DE USUARIO 1/6:** escribe tú al profesor para decirle que la base es autohospedada y por qué.
- **Avisa al profesor** que la base es autohospedada y por qué (evidencia: captura del fallo de DNS, si la conservas).
- Alternativa si el DNS de Aeon sí te resuelve: crea el clúster gratuito en Aeon, copia el *host*, y salta a la sección 6 usando ese host en `DB_URL` (con `?sslmode=require` y el puerto 5433).

## 3. Preparar el servidor (lo hace el usuario por SSH)

> **INTERACCIÓN DE USUARIO 2/6:** abre PowerShell, ejecuta el `ssh` y escribe tú la contraseña del servidor. Avisa cuando estés dentro.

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
| `the container name "yugabyte-eventos" is already in use` | Otra persona ya creó ese contenedor en el mismo servidor | No lo toques. Crea el tuyo con otro nombre, puerto y volumen: `--name yugabyte-eventos-2`, `-p 127.0.0.1:5435:5433`, `-v yugabyte-eventos-2-data:...`, y usa `yugabyte-eventos-2` en los `podman exec`, y 5435 en el túnel y en `DB_URL` |
| `ysqlsh` pide contraseña y falla con la vacía | La autenticación está activa desde el arranque | En `Password for user yugabyte:` escribe la contraseña inicial por defecto, `yugabyte`, y fija la tuya con `ALTER USER` |
| El contenedor sale en `Exited` | Poca memoria o error de arranque | `podman logs yugabyte-eventos`; libera memoria o revisa `free -h` |
| `short-name resolution` al hacer pull | Podman sin registro por defecto | Usa el nombre completo `docker.io/...` (ya incluido) |
| Permisos del volumen | SELinux/rootless | Añade `:Z` al volumen: `-v yugabyte-eventos-data:/home/yugabyte/yb_data:Z` |

## 4. Crear la contraseña y la base de datos

1. Entra a YSQL dentro del contenedor (en la primera conexión el usuario `yugabyte` no pide contraseña o usa la de fábrica):

   ```bash
   podman exec -it yugabyte-eventos bash -c 'bin/ysqlsh -h $(hostname) -U yugabyte'
   ```

> **INTERACCIÓN DE USUARIO 3/6:** en el prompt `yugabyte=#` escribe tú la contraseña dentro del `ALTER USER`. No se la compartas a nadie. Avisa cuando `\l` muestre la base.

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
$o = "$P"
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

> **INTERACCIÓN DE USUARIO 4/6:** en la ventana 1 ejecuta el `ssh -N -L` y escribe tú la contraseña SSH. No mostrará nada y debe quedarse abierta. Avisa cuando esté listo.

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
cd $P\04_Yugabyte\proyecto_apieventos2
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

> **INTERACCIÓN DE USUARIO 5/6:** en la sesión de `ysqlsh` escribe `c gestioneventos` y, cuando pida `Password for user yugabyte:`, escribe tú la contraseña. Cambiar de base obliga a autenticarse de nuevo. Avisa cuando veas `You are now connected to database "gestioneventos"`.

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
$P = "RUTA_DE_ESTA_CARPETA\Manual_Paso_a_Paso"
& "$P\00_herramientas\capturar-ventana.ps1" -Salida "$P\04_Yugabyte\imagenes\02_contenedor_yugabyte.png"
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
$bmp.Save("$P\04_Yugabyte\imagenes\captura.png")
```

Importante al automatizar la terminal con teclado: `SendKeys` pierde los paréntesis y los acentos. Escapa `( ) { } [ ] + ^ % ~` entre llaves (por ejemplo `{(}`) y evita acentos en lo que escribes; si necesitas acentos usa las secuencias `U&'...'` de arriba.

### 8.2 Captura del navegador

Con la API corriendo abre `http://localhost:8080/api/v1/eventos`, verifica que sale el JSON con los tres eventos y captura solo esa pestaña (con `Win + Shift + S`, o con la extensión de Chrome si se usa Claude in Chrome con `save_to_disk` y se copia el archivo a `imagenes\06_api_lista_eventos.jpg`). No captures la ventana completa del navegador: muestra pestañas y marcadores personales.

## 9. Compilar el PDF

```powershell
$P = "RUTA_DE_ESTA_CARPETA\Manual_Paso_a_Paso"
& "$P\00_herramientas\compilar-latex.ps1" -Carpeta "$P\04_Yugabyte" -Nombre Yugabyte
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
3. > **INTERACCIÓN DE USUARIO 6/6:** decide tú, y avisa al dueño del servidor, si la base se borra. Los comandos siguientes destruyen los datos sin remedio.

   Si ya no necesitas la base en el VPS:

   ```bash
   podman stop yugabyte-eventos
   podman rm yugabyte-eventos
   podman volume rm yugabyte-eventos-data
   ```

   `volume rm` borra los datos sin posibilidad de recuperarlos.

## 11. Archivos creados o modificados

- Creados en `practicas\Yugabyte\`: `Yugabyte.tex`, `Yugabyte.pdf`, `referencias.bib`, `imagenes\`, `build\`, `MANUAL.md`.
- Creado fuera del repo: `$P\04_Yugabyte\proyecto_apieventos2\` (copia corregida).
- En el VPS: contenedor `yugabyte-eventos` y volumen `yugabyte-eventos-data`.
- Descartadas: capturas que mostraban contraseñas u otras pestañas.
