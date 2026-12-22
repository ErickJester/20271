# 20271 · Trabajos del semestre 2027-1

Repositorio con las prácticas, tareas, proyectos, exámenes y material de estudio de las asignaturas
del semestre 20271 de Ingeniería en Sistemas Computacionales (ESCOM, IPN). Cada carpeta de primer
nivel corresponde a una asignatura y sigue la misma lógica: material por parcial, con prácticas,
tareas y proyecto.

## Asignaturas

| Carpeta | Asignatura | Qué contiene |
|---|---|---|
| `7CM2 - DES. DE APLIC(WEB CLIENT AND BACKEND` | Desarrollo de aplicaciones web (cliente y servidor) | Proyectos Angular de clase (`Angular22`), APIs en Spring Boot (`ApiEventos`, `ApiSimple`, `Frases7CM2`), prácticas de acceso a datos con Docker y MySQL, manuales paso a paso del segundo parcial (correos, Yugabyte, SonarQube) y el avance 1 del proyecto (LaTeX, `script.sql` y diccionario de datos). |
| `7CM3 - ADMINISTRACIÓN DE SERVICIOS EN RED` | Administración de servicios en red | Prácticas con topologías de GNS3: DHCP, NAT, VLAN, SNMP, monitorización, QoS, SDN y seguridad. Incluye el material de clase y el primer parcial. |
| `7CM4 - DESARROLLO DE APLICACIONES MOVILES` | Desarrollo de aplicaciones móviles nativas | Prácticas, tareas y proyectos de Android (Java, Kotlin y Compose) de los tres parciales, más el examen. Ver la sección siguiente. |
| `8CM1 - GESTIÓN EMPRESARIAL` | Gestión empresarial | Asignaciones del primer parcial y la exposición de los 14 principios de Fayol. |
| `8CM2 - LIDERAZGO PERSONAL` | Liderazgo personal | Asignaciones (infografías, línea del tiempo, carrera de botargas, organización de equipo) y el proyecto de radio. |
| `agenda/` | Agenda de entregas | Página web sencilla (HTML, CSS y JavaScript) para llevar el control de tareas y fechas de entrega. |

Cada asignatura tiene su propio `CLAUDE.md` con el programa, la rúbrica y las convenciones de entrega.

## Destacado: 7CM4, Parcial 3

El proyecto del tercer parcial es una aplicación Android para unas gafas de estimulación luminosa
con ruido blanco. Está en
`7CM4 - DESARROLLO DE APLICACIONES MOVILES/Parcial 3/proyecto/Proyecto 3`.

- **App** (`app/`): Java con vistas nativas, sin AndroidX. Inicio de sesión, selección de uno de dos
  programas con un Spinner (relajación de 12 a 5 Hz y concentración de 10 a 18 Hz, con duración en
  segundos o minutos), ajuste de la intensidad de los LED, ruido blanco con volumen y tono, música
  propia con su volumen, y una gráfica opcional del progreso.
- **Comunicación**: Bluetooth clásico (SPP). La app envía una línea por segundo con el brillo, la
  frecuencia y el modo de los LED; la placa los hace parpadear.
- **Firmware** (`esp32/` y `arduino/`): el sketch `GafasRelax` para ESP32 (versión vigente) y su
  adaptación para Arduino Uno con un módulo HC-05/HC-06, además de un sketch de prueba para cada uno.
  Los LED van en los pines 25 y 26 del ESP32 (5 y 6 en el Uno).
- En la carpeta `proyecto/` está también el zip de entrega (`..._Parcial3_7CM4.zip`) con el código limpio.

## Cómo abrir los proyectos

- **Android** (7CM4): abrir la carpeta del proyecto con Android Studio y sincronizar Gradle. Los
  proyectos incluyen el wrapper de Gradle.
- **Arduino y ESP32**: abrir el `.ino` en Arduino IDE. Para el ESP32 hace falta el núcleo `esp32` y
  para el Uno el núcleo `arduino:avr`.
- **GNS3** (7CM3): abrir el archivo `.gns3` de cada práctica. Las imágenes de los routers y los
  archivos de estado no se versionan.
- **APIs y Angular** (7CM2): proyectos Spring Boot con Maven y proyectos Angular con `npm install`.
  Las prácticas con base de datos traen un `docker-compose.yml`.
- **Reportes**: los documentos en LaTeX se compilan con MiKTeX o cualquier distribución TeX.

## Qué no está en el repositorio

- Archivos generados: `build/`, `target/`, `.gradle/`, `.class` y auxiliares de LaTeX.
- Imágenes de memoria y discos de GNS3 y VirtualBox, que se regeneran.
- Documentos personales de trámites, excluidos a propósito.

Los archivos `.zip` y `.rar` que se ven en algunas carpetas son respaldos de entregas; el contenido
equivalente también está disponible como código fuente.
