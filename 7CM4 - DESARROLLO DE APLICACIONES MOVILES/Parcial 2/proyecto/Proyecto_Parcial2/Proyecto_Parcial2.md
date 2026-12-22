# Sistema de Control Inteligente — Proyecto Parcial 2

**Asignatura:** Desarrollo de Aplicaciones Móviles Nativas
**Tema:** AI Gemma 4 con Android, ESP32, Wi-Fi y 4 sensores
**Proyecto Android:** `Proyecto_Parcial2` (Kotlin + Jetpack Compose)
**Dispositivo de prueba:** Samsung Galaxy Tab S10+

---

## Contenido

1. [Resumen](#1-resumen)
2. [Objetivo y alcance](#2-objetivo-y-alcance)
3. [Arquitectura del sistema](#3-arquitectura-del-sistema)
4. [Hardware](#4-hardware)
5. [Firmware del ESP32](#5-firmware-del-esp32-sensorino)
6. [Aplicación Android](#6-aplicación-android)
7. [Integración con Gemma 4](#7-integración-con-gemma-4)
8. [Instalación y puesta en marcha](#8-instalación-y-puesta-en-marcha)
9. [Pruebas](#9-pruebas)
10. [Parámetros y consideraciones](#10-parámetros-y-consideraciones)
11. [Limitaciones conocidas](#11-limitaciones-conocidas)
12. [Solución de problemas](#12-solución-de-problemas)
13. [Referencias](#13-referencias)
14. [Anexos: código fuente](#anexo-a-firmware-del-esp32)

---

## 1. Resumen

El sistema mide cuatro señales —revoluciones por minuto (RPM) de una hélice, voltaje de la escobilla de un potenciómetro, temperatura de un objeto a distancia y campo magnético— con un **ESP32**. El ESP32 muestra las lecturas en una pantalla **OLED** y las envía cada segundo por **Wi-Fi (WebSocket)** a una aplicación Android.

La aplicación, escrita en **Kotlin con Jetpack Compose**, muestra cada medición con su valor, su porcentaje dentro del rango configurado y una gráfica del último minuto. Además integra el modelo **Gemma 4 E2B-it**, que se ejecuta **dentro de la tablet** (sin internet) con la librería **LiteRT-LM**. Al presionar *Analizar sensores*, Gemma revisa las lecturas, indica si algún sensor está cerca de su límite y recomienda una acción; el usuario decide y puede seguir conversando con el modelo. Gemma no controla el sistema: solo recomienda.

Desde la pantalla **Configurar** se ajustan los rangos de cada medición, el margen de alerta, el prompt de Gemma y los parámetros que usa el ESP32 (factor de voltaje, número de aspas y RPM máximas), que se envían al ESP32 al guardar.

---

## 2. Objetivo y alcance

**Objetivo:** diseñar una aplicación móvil inteligente que permita la medición remota de señales digitales y analógicas (temperatura, voltaje, magnetismo y RPM) y que tome decisiones en forma conjunta con el usuario.

| Requisito del proyecto | Cómo se cumple |
|---|---|
| Temperatura de un objeto a distancia con MLX90614 | Sensor infrarrojo por I2C; temperatura del objeto y del ambiente |
| Voltaje de la escobilla de un potenciómetro | Entrada analógica GPIO34 con factor configurable para usar divisor de voltaje |
| Campo magnético con SS49E (lineal) | Entrada analógica GPIO35; conversión a gauss y militesla con signo |
| RPM de una hélice de 2 o 3 aspas | Sensor IR por interrupción en GPIO16; número de aspas configurable |
| Muestra gráfica de los datos en Android | Una gráfica por sensor con el último minuto de lecturas |
| Integración con Gemma 4 (E2B-IT) | Modelo local con LiteRT-LM, análisis de sensores y chat |
| Configuración de mínimos y máximos | Pantalla *Configurar*, escala equivalente 0–100 % |
| Decisión conjunta con el usuario | Gemma recomienda; el usuario decide con el campo de decisión |

---

## 3. Arquitectura del sistema

![Arquitectura del sistema](diagramas/01_arquitectura.png)

| Bloque | Función |
|---|---|
| Sensores | Tacómetro IR, potenciómetro, MLX90614 y SS49E |
| ESP32 | Lee los sensores, actualiza la OLED, crea la red Wi-Fi y sirve un WebSocket en el puerto 81 |
| OLED SSD1306 | Muestra clientes Wi-Fi conectados y las lecturas actuales |
| Tablet (app) | Recibe los datos, los grafica, guarda la configuración y la envía al ESP32 |
| Gemma 4 E2B-it | Modelo de lenguaje que corre en la tablet (GPU o CPU) con LiteRT-LM |

El ESP32 funciona como **punto de acceso** (red `ESP32 Tacometro WiFi`, IP `192.168.4.1`). La tablet se conecta a esa red; no se necesita internet porque Gemma se ejecuta en el propio dispositivo.

---

## 4. Hardware

### 4.1 Materiales

| Componente | Uso | Alimentación |
|---|---|---|
| ESP32 DevKit | Microcontrolador con Wi-Fi | USB 5 V |
| Módulo tacómetro IR (LED IR + fototransistor, comparador LM393) | Detecta el paso de cada aspa | 3.3 V |
| Hélice de 2 o 3 aspas con motor | Objeto en rotación | Fuente externa |
| Potenciómetro 10 kΩ | Señal de voltaje variable | 3.3 V |
| Sensor de efecto Hall SS49E | Campo magnético lineal | 3.3 V |
| Sensor infrarrojo MLX90614 (GY-906) | Temperatura sin contacto | 3.3 V |
| Pantalla OLED SSD1306 128×64 I2C | Lecturas locales | 3.3 V |
| Samsung Galaxy Tab S10+ | Aplicación y Gemma 4 | — |

### 4.2 Conexiones

![Conexiones del ESP32](diagramas/02_conexiones_esp32.png)

| Señal | Pin del ESP32 | Tipo | Notas |
|---|---|---|---|
| Tacómetro IR (salida digital) | GPIO16 | Entrada digital, interrupción `FALLING` | `INPUT_PULLUP` |
| Escobilla del potenciómetro | GPIO34 | ADC1 | Solo entrada, sin pull-up interno |
| Salida del SS49E | GPIO35 | ADC1 | Solo entrada, sin pull-up interno |
| SDA (MLX90614 y OLED) | GPIO21 | I2C | Bus compartido a 100 kHz |
| SCL (MLX90614 y OLED) | GPIO22 | I2C | Bus compartido a 100 kHz |
| Alimentación de sensores | 3V3 y GND | — | Ningún pin analógico debe recibir más de 3.3 V |

Las entradas analógicas usan **ADC1** porque los pines de ADC2 no se pueden leer mientras el Wi-Fi está encendido.

### 4.3 Sensores

**Tacómetro IR.** El LED infrarrojo ilumina la hélice y el fototransistor detecta el reflejo (o la interrupción) cada vez que pasa una aspa. El comparador LM393 entrega un pulso digital. El ESP32 cuenta los pulsos con una interrupción y calcula:

```
RPM = pulsos × 60 000 / (número de aspas × tiempo en ms)
```

**Voltímetro (potenciómetro).** La escobilla entrega entre 0 y 3.3 V. El ESP32 la lee con `analogReadMilliVolts()`, que ya aplica la calibración de fábrica del ADC. Para medir voltajes mayores se usa un divisor resistivo y un **factor de voltaje**:

```
factor = (R1 + R2) / R2        Ejemplo: R1 = 47 kΩ, R2 = 10 kΩ → factor = 5.7 (hasta ≈ 18.8 V)
V medido = V en el pin × factor
```

**Sensor de efecto Hall SS49E.** Su salida es lineal y ratiométrica (proporcional al voltaje de alimentación). Valores de la hoja de datos de Honeywell:

| Parámetro (Vs = 5 V) | Valor |
|---|---|
| Alimentación | 2.7 a 6.5 V |
| Sensibilidad | 1.0 / **1.4** / 1.75 mV/G (mín. / típ. / máx.) |
| Salida sin campo | ≈ Vs / 2 |
| Excursión de salida | 0.95 V a (Vs − 0.95 V) |
| Rango magnético típico | ±1000 G |

Alimentado a 3.3 V:

```
Sensibilidad ≈ 1.4 mV/G × 3.3 / 5 ≈ 0.92 mV/G
Cero ≈ 3.3 / 2 = 1.65 V (se calibra al encender)
Rango útil ≈ ±(1.65 − 0.95) V / 0.92 mV/G ≈ ±760 G ≈ ±76 mT
B [G] = (V_salida − V_cero) / 0.92 mV/G        B [mT] = B [G] / 10
```

El signo de B indica el polo del imán.

**Sensor infrarrojo MLX90614.** Mide por I2C (dirección `0x5A`) la temperatura del **objeto** al que apunta y la temperatura **ambiente** del propio sensor. El módulo GY-906 común tiene un campo de visión amplio, por lo que conviene colocarlo a 1–2 cm del objeto. La emisividad de fábrica es 1.0; la piel humana es ≈ 0.98, y las superficies metálicas brillantes dan lecturas bajas.

---

## 5. Firmware del ESP32 (`Sensor.ino`)

### 5.1 Librerías

| Librería | Uso |
|---|---|
| `WiFi.h` (núcleo ESP32) | Punto de acceso Wi-Fi |
| `Wire.h` (núcleo ESP32) | Bus I2C |
| `Preferences.h` (núcleo ESP32) | Guardar configuración en la flash |
| Adafruit GFX + Adafruit SSD1306 | Pantalla OLED |
| Adafruit MLX90614 | Sensor de temperatura |
| WebSockets (Markus Sattler) → `WebSocketsServer.h` | Servidor WebSocket |

### 5.2 Ciclo de trabajo

![Ciclo de trabajo del ESP32](diagramas/06_ciclo_esp32.png)

| Tarea | Frecuencia | Detalle |
|---|---|---|
| `calcularPulso()` | En cada aspa (interrupción) | Cuenta un pulso si pasó el tiempo de antirrebote |
| `actualizarPot()` | Cada 50 ms | Promedio de 16 lecturas + filtro exponencial (α = 0.3) |
| Lectura y envío | Cada 1 s | Calcula RPM, lee voltaje, campo y temperatura, actualiza OLED y envía JSON |
| `webSocket.loop()` | Siempre | Atiende conexiones y mensajes de la app |

`setup()` carga la configuración guardada, configura el ADC (12 bits, atenuación 11 dB), crea la red Wi-Fi, inicia el WebSocket, la OLED y el MLX90614, calibra el cero del SS49E con 500 muestras y activa la interrupción del tacómetro.

### 5.3 Tacómetro y antirrebote

![Antirrebote del tacómetro](diagramas/08_antirrebote.png)

El antirrebote evita contar dos veces la misma aspa por ruido. Se calcula a partir de las RPM máximas y el número de aspas que envía la app:

```
Tiempo entre aspas a RPM máx. = 60 000 000 µs / (RPM máx. × aspas)
Antirrebote = tiempo entre aspas / 2          (mínimo 100 µs)
```

Con 7,000 RPM y 3 aspas: 60 000 000 / 21 000 = **2,857 µs** entre aspas → **1,428 µs** de antirrebote. Como el antirrebote es la mitad del periodo, el sistema puede leer hasta el doble del máximo configurado (**14,000 RPM**).

### 5.4 Voltaje

`leerVolts()` devuelve `mV filtrados / 1000 × factorVolt`. El factor llega desde la app y se guarda en la flash.

### 5.5 Campo magnético

`leerGauss()` promedia 32 lecturas en milivolts, resta el cero calibrado y divide entre 0.92 mV/G. El valor se envía en gauss y en militesla.

### 5.6 Temperatura

Si el MLX90614 no responde o una lectura sale como `NAN`, se envía `-999` (que la app interpreta como “sin lectura”), porque `NAN` no es JSON válido.

### 5.7 Pantalla OLED

```
WiFi clientes: 1
RPM:   6500
Volts: 1.85 V
Temp:  36.4 C
T.amb: 24.6 C
Magn:  -12.0 mT
```

### 5.8 Protocolo WebSocket

![Flujo de datos](diagramas/03_flujo_datos.png)

Dirección: `ws://192.168.4.1:81`. Todos los mensajes son JSON de texto.

**ESP32 → app (cada segundo, a todos los clientes):**

```json
{"tipo":"datos","rpm":6500,"volts":1.85,"temp":36.4,"tempAmb":24.6,"gauss":-120.0,"mT":-12.00}
```

| Campo | Unidad | Descripción |
|---|---|---|
| `rpm` | rpm | Revoluciones por minuto |
| `volts` | V | Voltaje medido (ya multiplicado por el factor) |
| `temp` | °C | Temperatura del objeto (`-999` = sin lectura) |
| `tempAmb` | °C | Temperatura ambiente (`-999` = sin lectura) |
| `gauss` | G | Campo magnético con signo |
| `mT` | mT | Campo magnético con signo |

**App → ESP32 (al conectar y al presionar Guardar en Configurar):**

```json
{"tipo":"config","factorVolt":1.000,"aspas":3,"rpmMax":7000}
```

**ESP32 → app (confirmación):**

```json
{"tipo":"ack","factorVolt":1.000,"aspas":3}
```

Al recibir la confirmación, la app muestra el aviso *Configuración aplicada en el ESP32*.

### 5.9 Configuración guardada en el ESP32

Espacio de `Preferences`: `config`.

| Clave | Valor por defecto | Uso |
|---|---|---|
| `factor` | 1.0 | Factor de voltaje |
| `aspas` | 3 | Pulsos por vuelta |
| `rpmMax` | 7000 | Cálculo del antirrebote |

---

## 6. Aplicación Android

### 6.1 Tecnologías y versiones

| Elemento | Versión |
|---|---|
| Lenguaje | Kotlin 2.4.0 |
| Interfaz | Jetpack Compose (BOM 2026.02.01), Material 3 |
| Android Gradle Plugin | 9.4.1 (Gradle 9.6.0) |
| compileSdk / targetSdk / minSdk | 37 / 37 / 24 |
| Modelo de IA | LiteRT-LM `litertlm-android` 0.18.0 |
| WebSocket | Java-WebSocket 1.5.3 |
| Estado | ViewModel + StateFlow (lifecycle 2.11.0) |

Kotlin se sube a 2.4.0 en el `build.gradle.kts` raíz porque LiteRT-LM 0.18.0 está compilado con Kotlin 2.4.

### 6.2 Estructura del proyecto

```
app/src/main/
├── AndroidManifest.xml
└── java/com/example/proyecto_parcial2/
    ├── MainActivity.kt              Punto de entrada; pantalla siempre encendida
    ├── ControlViewModel.kt          Estado de la app y lógica principal
    ├── datos/
    │   ├── Modelos.kt               Sensores, rangos, configuración, lecturas y evaluación
    │   ├── RepositorioConfiguracion.kt  Guarda la configuración (SharedPreferences)
    │   └── ConexionEsp32.kt         Cliente WebSocket con reconexión
    ├── ia/
    │   ├── MotorGemma.kt            Carga y uso de Gemma 4 con LiteRT-LM
    │   └── Prompts.kt               Textos que se envían a Gemma
    └── ui/
        ├── PantallaControl.kt       Pantalla principal
        ├── TarjetaSensor.kt         Tarjeta y gráfica de cada sensor
        ├── PanelGemma.kt            Chat con Gemma
        ├── DialogoConfiguracion.kt  Ventana Configurar
        └── theme/ (Color.kt, Theme.kt)
```

### 6.3 Arquitectura

![Arquitectura de la app](diagramas/04_arquitectura_app.png)

La app sigue una arquitectura **MVVM**: las pantallas de Compose observan los `StateFlow` del `ControlViewModel`, y el ViewModel coordina tres componentes.

| Clase | Responsabilidad |
|---|---|
| `MainActivity` | Crea la pantalla con el tema y mantiene la pantalla encendida |
| `ControlViewModel` | Recibe lecturas, guarda el historial de 60 puntos por sensor, detecta si los datos dejaron de llegar (3.5 s), maneja el chat con Gemma y guarda/envía la configuración |
| `ConexionEsp32` | Abre el WebSocket, interpreta los JSON, se reconecta cada 3 s si se pierde la conexión y envía la configuración al ESP32 |
| `MotorGemma` | Copia el modelo a la memoria de la app, lo carga (GPU y, si falla, CPU), mantiene la conversación y entrega las respuestas en tiempo real |
| `RepositorioConfiguracion` | Guarda y carga la configuración; al actualizar la app aplica los nuevos valores por defecto sin perder IP, factor ni modelo |
| `Prompts` | Construye el prompt de sistema, el mensaje de análisis y los mensajes del chat |

**Datos que expone el ViewModel:**

| StateFlow | Contenido |
|---|---|
| `config` | Configuración actual |
| `estadoConexion` | `DESCONECTADO`, `CONECTANDO` o `CONECTADO` |
| `telemetria` | Última lectura, historial por sensor y si los datos están vigentes |
| `estadoGemma` | `SinModelo`, `Cargando`, `Listo(backend)` o `Error` |
| `chat` | Mensajes y si Gemma está generando |
| `progresoCopia` | Avance al copiar el modelo |
| `avisos` | Mensajes cortos para el Snackbar |

### 6.4 Interfaz

![Interfaz en la tablet](diagramas/07_interfaz.png)

- **Barra superior:** título, estado de la conexión (al tocarlo conecta o desconecta), botones *Configurar* y *Salir*.
- **Sensores (izquierda):** cuatro tarjetas con nombre, rango, valor, porcentaje del rango, barra y gráfica del último minuto. La hora de la última lectura aparece arriba; si el ESP32 deja de enviar datos se indica *Sin datos desde…*.
- **AI Gemma 4 (derecha):** estado del modelo, botón para reiniciar la conversación, historial del chat, botón *Analizar sensores*, botón *Detener* mientras Gemma responde y el campo *Digite o Ingrese su decisión…* con el botón rojo de aceptar.
- **Tablet en vertical:** los sensores quedan arriba y Gemma abajo.

### 6.5 Configuración

| Sección | Parámetro | Por defecto | Validación | Se envía al ESP32 |
|---|---|---|---|---|
| ESP32 | IP | 192.168.4.1 | No vacía | — |
| ESP32 | Puerto | 81 | 1–65535 | — |
| Mediciones | RPM mín. / máx. | 0 / 7,000 | máx. > mín. | `rpmMax` |
| Mediciones | Aspas | 3 | 1–20 | `aspas` |
| Mediciones | Voltaje mín. / máx. | 0 / 3.3 V | máx. > mín. | — |
| Mediciones | Factor de voltaje | 1 | > 0 | `factorVolt` |
| Mediciones | Temperatura mín. / máx. | 15 / 42 °C | máx. > mín. | — |
| Mediciones | Campo magnético mín. / máx. | −90 / 90 mT | dentro de ±90 mT | — |
| Mediciones | Margen de alerta | 10 % | 1–49 % | — |
| Prompt | Instrucciones de Gemma | Ver sección 7.3 | No vacío | — |
| Modelo | Archivo `.litertlm` y uso de GPU | GPU activada | — | — |

Al cambiar el prompt se reinicia la conversación; al cambiar GPU/CPU se recarga el modelo.

### 6.6 Escala equivalente y evaluación de sensores

Cada valor se expresa como porcentaje de su rango configurado:

```
% = (valor − mínimo) / (máximo − mínimo) × 100
margen = (máximo − mínimo) × margen de alerta / 100
```

Esta evaluación se le entrega a Gemma al analizar; en las tarjetas solo se muestra la medición y su porcentaje.

| Estado | Condición |
|---|---|
| FUERA DE RANGO | valor > máximo o valor < mínimo |
| CERCA DEL LÍMITE | valor ≥ máximo − margen (o ≤ mínimo + margen en voltaje, temperatura y campo magnético) |
| NORMAL | cualquier otro caso |

Las RPM solo se evalúan contra el máximo; si también se revisara el mínimo, la hélice detenida aparecería como alerta.

### 6.7 Conexión con el ESP32

- Al abrir la app se conecta automáticamente a `ws://IP:puerto`.
- Si la conexión se pierde (sin respuesta al *ping* en 5 s), reintenta cada 3 s.
- La red del ESP32 no tiene internet, así que la app se vincula a la red Wi-Fi (`bindProcessToNetwork`) para que Android no mande el tráfico por otra red.
- Al conectarse envía la configuración al ESP32.

### 6.8 Gráficas

Es una versión en Compose de la `GraficaView` de la app Tacometro: se dibuja con `Canvas` una línea con relleno degradado y los últimos 60 puntos (un minuto). El eje vertical usa el rango configurado y se amplía si una lectura sale de él, para que la línea siga visible. Las lecturas faltantes (por ejemplo, temperatura sin sensor) dejan un hueco en la gráfica.

---

## 7. Integración con Gemma 4

![Decisión conjunta con Gemma](diagramas/05_flujo_gemma.png)

### 7.1 Forma de integración

El documento del proyecto muestra Gemma 4 E2B-it en la app **Google AI Edge Gallery** y menciona el *AICore Developer Preview*. AICore solo está disponible en ciertos teléfonos, y la Galaxy Tab S10+ no aparece en la lista de dispositivos compatibles. Por eso se usa **LiteRT-LM**, el mismo motor que usa AI Edge Gallery, integrado directamente en la app.

| Concepto | Valor |
|---|---|
| Modelo | `gemma-4-E2B-it.litertlm` (≈ 2.6 GB) |
| Origen | Hugging Face, `litert-community/gemma-4-E2B-it-litert-lm` |
| Ubicación en la tablet | Memoria interna de la app (`files/modelos/`) |
| Acelerador | GPU (OpenCL); si falla, CPU |
| Muestreo | topK = 40, topP = 0.95, temperatura = 0.4 |

### 7.2 Carga del modelo

1. En *Configurar → Modelo* se elige el archivo `.litertlm` (por ejemplo, desde Descargas).
2. La app lo copia a su memoria interna, mostrando el avance, porque LiteRT-LM necesita una ruta de archivo real.
3. Se crea el `Engine` con GPU; si falla, se intenta con CPU. La carga tarda hasta un minuto.
4. Se crea una `Conversation` con el prompt de sistema. La conversación conserva el historial, así que el chat continúa después del análisis.

Todas las llamadas al motor se hacen en un solo hilo, como recomienda la guía de LiteRT-LM. El Manifest declara `libOpenCL.so` y `libvndksupport.so` para poder usar la GPU.

### 7.3 Prompts

**Prompt de sistema (editable en Configurar):**

```
Eres el asistente de un sistema de monitoreo con ESP32. Sensores: RPM de una hélice (tacómetro IR), voltaje de un potenciómetro (V), temperatura con MLX90614 (°C) y campo magnético con SS49E (mT).
No puedes controlar el sistema ni realizar acciones: no puedes encender, apagar, mover ni ajustar nada. Solo recomiendas; el usuario decide y lo hace él mismo.
Responde en español y de forma breve.

Si el mensaje empieza con "ANÁLISIS DE SENSORES":
1. Da el estado general: NORMAL, PRECAUCIÓN o CRÍTICO.
2. Si un sensor está CERCA DEL LÍMITE o FUERA DE RANGO, nómbralo primero con su valor, el límite y la distancia al límite.
3. Si ninguno lo está, dilo en una frase.
4. Recomienda una acción concreta para que el usuario la realice y pregunta si está de acuerdo.
Usa solo los datos recibidos.

Si el mensaje empieza con "MENSAJE DEL USUARIO":
- Responde directamente lo que el usuario escribió.
- No repitas el análisis de sensores; usa las lecturas solo si la pregunta las necesita.
- Si te pide hacer algo en el sistema, aclara que no puedes hacerlo y explícale cómo puede hacerlo él.
```

**Mensaje que se envía al presionar *Analizar sensores*** (ejemplo real generado por la app):

```
ANÁLISIS DE SENSORES
Margen de alerta: 10 % del rango.
- RPM: 6,500 rpm | rango 0 a 7,000 rpm | 92.9 % | estado: CERCA DEL LÍMITE | límite más cercano: máximo 7,000 rpm, a 500 rpm
- Voltaje: 1.85 V | rango 0.00 a 3.30 V | 56.1 % | estado: NORMAL | límite más cercano: máximo 3.30 V, a 1.45 V
- Temperatura: 36.4 °C | rango 15.0 a 42.0 °C | 79.3 % | estado: NORMAL | límite más cercano: máximo 42.0 °C, a 5.6 °C
- Campo magnético: -12.0 mT | rango -90.0 a 90.0 mT | 43.3 % | estado: NORMAL | límite más cercano: mínimo -90.0 mT, a 78.0 mT
- Temperatura ambiente: 24.6 °C

Sensores cerca del límite: RPM.
```

**Mensaje que se envía cuando el usuario escribe en el chat:**

```
MENSAJE DEL USUARIO:
¿Qué pasa si subo la velocidad?

(Lecturas actuales, solo como referencia: RPM 6,500 rpm (CERCA DEL LÍMITE); Voltaje 1.85 V (NORMAL); Temperatura 36.4 °C (NORMAL); Campo magnético -12.0 mT (NORMAL))
```

La app calcula los porcentajes y los estados antes de enviarlos, porque un modelo de 2B no es confiable haciendo aritmética. Gemma solo interpreta los datos y redacta la recomendación.

### 7.4 Decisión conjunta

1. El usuario presiona **Analizar sensores**.
2. La app calcula el porcentaje y el estado de cada sensor y arma el mensaje.
3. Gemma responde con el estado general, el sensor cerca del límite (si lo hay) y una recomendación.
4. El usuario decide: escribe su decisión o una pregunta en el campo de texto y la envía con el botón rojo.
5. Gemma responde a ese mensaje y la conversación continúa. La acción la realiza siempre el usuario.

---

## 8. Instalación y puesta en marcha

### 8.1 ESP32

1. En Arduino IDE, instalar el núcleo **ESP32 de Espressif** (versión 3.x).
2. Instalar las librerías: *Adafruit GFX*, *Adafruit SSD1306*, *Adafruit MLX90614* y *WebSockets* (Markus Sattler).
3. Abrir `Sensor.ino`, elegir la placa *ESP32 Dev Module* y cargar.
4. Encender **sin imanes cerca** del SS49E (calibración del cero).
5. En el Monitor Serie (115200) se ve la IP `192.168.4.1`, el cero del SS49E y una línea de lecturas por segundo.

### 8.2 Aplicación

1. En Android Studio crear un proyecto *Empty Activity* llamado `Proyecto_Parcial2` (paquete `com.example.proyecto_parcial2`, minSdk 24).
2. En `gradle/wrapper/gradle-wrapper.properties` usar Gradle **9.6.0** (lo pide AGP 9.4.1).
3. Copiar los archivos del Anexo B y Anexo C respetando las rutas.
4. *File → Sync Project with Gradle Files* y ejecutar en la tablet.

### 8.3 Modelo Gemma

1. Descargar `gemma-4-E2B-it.litertlm` (≈ 2.6 GB) a la carpeta Descargas de la tablet.
2. En la app: *Configurar → Modelo → Seleccionar .litertlm*. La copia se hace una sola vez; después se puede borrar el archivo de Descargas.

### 8.4 Uso

1. Conectar la tablet a la red **ESP32 Tacometro WiFi** (contraseña `123456789_wifi`).
2. Abrir la app; el chip superior cambia a **Conectado** y empiezan a llegar las lecturas.
3. Ajustar rangos y parámetros en **Configurar** y presionar **Guardar** (aparece *Configuración aplicada en el ESP32*).
4. Presionar **Analizar sensores** y conversar con Gemma.

---

## 9. Pruebas

| Prueba | Procedimiento | Resultado esperado |
|---|---|---|
| Conexión | Conectar la tablet a la red del ESP32 y abrir la app | Chip *Conectado*, la OLED muestra 1 cliente |
| Reconexión | Reiniciar el ESP32 con la app abierta | *Conectando…* y luego *Conectado* sin intervención |
| RPM | Girar la hélice | RPM coinciden con un tacómetro de referencia |
| Antirrebote | Cambiar aspas o RPM máx. y guardar | El Monitor Serie muestra el nuevo antirrebote |
| Voltaje | Girar el potenciómetro de un extremo al otro | 0 a ≈ 3.2 V con factor 1 |
| Factor | Poner factor 2 y guardar | El voltaje mostrado se duplica |
| Campo magnético | Acercar un imán por cada cara | Valor positivo con un polo y negativo con el otro |
| Temperatura | Apuntar a la mano a 1–2 cm | ≈ 32–36 °C en la tarjeta y en la OLED |
| Sin sensor | Desconectar el MLX90614 | *Sin sensor* en la OLED y *--* en la tarjeta |
| Gráficas | Variar cada señal | La gráfica se actualiza cada segundo |
| Análisis | Llevar RPM cerca de 7,000 y presionar *Analizar sensores* | Gemma menciona las RPM cerca del límite |
| Chat | Escribir una pregunta | Gemma responde la pregunta, no repite el análisis |
| Acciones | Pedir a Gemma que apague el motor | Gemma aclara que no puede hacerlo y explica cómo hacerlo |

---

## 10. Parámetros y consideraciones

### ESP32 y red

| Parámetro | Valor | Nota |
|---|---|---|
| SSID / contraseña | `ESP32 Tacometro WiFi` / `123456789_wifi` | La contraseña necesita mínimo 8 caracteres |
| IP / puerto | 192.168.4.1 : 81 | Deben coincidir con Configurar |
| Clientes Wi-Fi | 4 máx. (modo AP por defecto) | |
| Envío | Cada 1000 ms | Ventana de cálculo de RPM |
| ADC | 12 bits, 11 dB | Rango útil ≈ 0.15–3.1 V |
| I2C | SDA 21, SCL 22, 100 kHz | OLED 0x3C, MLX90614 0x5A |

### Sensores

- **Tacómetro:** el número de aspas debe coincidir con las marcas reales. La luz del sol y los focos fuertes generan pulsos falsos. Hay que ajustar el potenciómetro del LM393 hasta que el LED del módulo cambie con cada aspa.
- **Voltímetro:** nunca más de 3.3 V en GPIO34. El ADC no lee voltajes negativos.
- **SS49E:** se satura cerca de ±76 mT a 3.3 V. Para mayor exactitud, ajustar `HALL_MV_POR_GAUSS` con un imán de valor conocido.
- **MLX90614:** medir a 1–2 cm; la emisividad afecta la lectura.
- **Bus I2C:** si la temperatura falla de forma intermitente, acortar cables o agregar resistencias pull-up de 4.7 kΩ en SDA y SCL.

---

## 11. Limitaciones conocidas

- El voltaje negativo no se puede medir con el ADC del ESP32 sin un circuito de desplazamiento de nivel.
- El rango de ±90 mT supera la saturación del SS49E a 3.3 V (≈ ±76 mT).
- El modelo ocupa ≈ 2.6 GB en la memoria de la app y tarda hasta un minuto en cargar.
- Gemma E2B puede equivocarse al redactar; por eso la app le entrega los cálculos ya hechos y la decisión final es del usuario.
- La comunicación es por Wi-Fi; no se implementó Bluetooth.

---

## 12. Solución de problemas

| Problema | Causa probable | Solución |
|---|---|---|
| *Minimum supported Gradle version is 9.6.0* | Wrapper con Gradle 9.5.0 | Usar `gradle-9.6.0-bin.zip` con su `distributionSha256Sum` |
| Error de metadatos de Kotlin 2.4 | Falta subir Kotlin | Revisar el bloque `buildscript` del `build.gradle.kts` raíz |
| *Can not find OpenCL library* | Faltan las librerías nativas en el Manifest | Agregar `uses-native-library` de `libOpenCL.so` y `libvndksupport.so` |
| Chip en *Conectando…* | La tablet no está en la red del ESP32 | Conectar a `ESP32 Tacometro WiFi` |
| *Sin datos desde…* | El ESP32 se reinició o se alejó | Esperar la reconexión automática |
| Temperatura *Sin lectura* | MLX90614 desconectado o bus I2C con ruido | Revisar cables y pull-ups |
| RPM en cero o al doble | Aspas mal configuradas o reflejos | Ajustar aspas en Configurar y el potenciómetro del LM393 |
| Campo magnético desplazado | Había un imán al encender | Reiniciar el ESP32 sin imanes cerca |
| Gemma no carga | Archivo incompleto o falta memoria | Volver a descargar el modelo; probar con GPU desactivada |

---

## 13. Referencias

- Documento del proyecto: *DAMN Proyecto 2 2027-1-2*.
- Honeywell, *SS39ET/SS49E/SS59ET Series Linear Hall-effect Sensor ICs*, hoja de datos.
- Melexis, *MLX90614 Infrared Thermometer*, hoja de datos.
- Google AI Edge, *Get Started with LiteRT-LM on Android*: https://ai.google.dev/edge/litert-lm/android
- Google, *Gemma 4 E2B-it (LiteRT-LM)*: https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm
- Android Developers Blog, *AICore Developer Preview*: https://android-developers.googleblog.com/2026/04/AI-Core-Developer-Preview.html
- Efecto Hall: https://www.youtube.com/watch?v=uOuyPqPKYJU
- Voltímetro: https://www.youtube.com/watch?v=UxNUi0cmtCk
- Temperatura: https://www.youtube.com/watch?v=eBgpzuaAnx8

---

## Anexo A. Firmware del ESP32

### `Sensor.ino`

```cpp
#include <WiFi.h>
#include <Wire.h>
#include <Preferences.h>
#include <Adafruit_GFX.h>
#include <Adafruit_SSD1306.h>
#include <Adafruit_MLX90614.h>
#include <WebSocketsServer.h>

// ---------- Wi-Fi, WebSocket y OLED ----------
const char* ssid = "ESP32 Tacometro WiFi";
const char* password = "123456789_wifi";
WebSocketsServer webSocket(81);
// I2C a 100 kHz para que el MLX90614 (SMBus) y la OLED convivan en el mismo bus
Adafruit_SSD1306 display(128, 64, &Wire, -1, 100000UL, 100000UL);
Adafruit_MLX90614 mlx = Adafruit_MLX90614();
bool mlxOk = false;

// ---------- Tacómetro: GPIO16 (RX2) ----------
const int SENSOR_PIN = 16;
float numAspas = 3;          // Pulsos por vuelta (se configura desde la app)
float rpmMax = 7000;         // RPM máximas (se configura desde la app)
// Antirrebote = mitad del tiempo entre aspas a rpmMax -> se pueden leer hasta 2 × rpmMax.
// Con 7000 RPM y 3 aspas: 60e6 / (7000 * 3) = 2857 us entre pulsos -> 1428 us de antirrebote.
volatile unsigned long debounceUs = 1428;
volatile unsigned long conteoPulsos = 0;
volatile unsigned long ultimoPulso = 0;

// ---------- Voltímetro: GPIO34 ----------
// Con divisor R1/R2: factor = (R1 + R2) / R2  (ej. 47k/10k -> 5.7). Se configura desde la app.
const int POT_PIN = 34;
float potMvFiltrado = 0;
float factorVolt = 1.0;
Preferences prefs;

// ---------- SS49E a 3.3 V: GPIO35 ----------
// 1.4 mV/G a 5 V, salida ratiométrica -> 1.4 * 3.3 / 5 ≈ 0.92 mV/G
const int HALL_PIN = 35;
const float HALL_VS = 3.3;
const float HALL_MV_POR_GAUSS = 1.4 * HALL_VS / 5.0;
float hallCeroMv = 1650;

unsigned long tPot = 0, tEnvio = 0;


void IRAM_ATTR calcularPulso() {
    unsigned long t = micros();
    if (t - ultimoPulso > debounceUs) {
        conteoPulsos++;
        ultimoPulso = t;
    }
}

void actualizarPot() {
    long sumaMv = 0;
    for (int i = 0; i < 16; i++) {
        sumaMv += analogReadMilliVolts(POT_PIN);
    }
    potMvFiltrado += 0.3 * (sumaMv / 16.0 - potMvFiltrado);
}

float leerVolts() {
    return potMvFiltrado / 1000.0 * factorVolt;
}

float leerHallMv(int muestras) {
    long suma = 0;
    for (int i = 0; i < muestras; i++) {
        suma += analogReadMilliVolts(HALL_PIN);
        delayMicroseconds(200);
    }
    return suma / (float)muestras;
}

float leerGauss() {
    return (leerHallMv(32) - hallCeroMv) / HALL_MV_POR_GAUSS;
}

void calcularDebounce() {
    unsigned long periodoUs = 60000000.0 / (rpmMax * numAspas);
    debounceUs = max(100UL, periodoUs / 2);
}

// Lee "clave":numero de un JSON plano; si no existe, deja el valor actual
float leerNumero(const String& json, const char* clave, float actual) {
    String patron = String("\"") + clave + "\":";
    int i = json.indexOf(patron);
    if (i < 0) return actual;
    return json.substring(i + patron.length()).toFloat();
}

// La app manda {"tipo":"config","factorVolt":5.7,"aspas":3,"rpmMax":7000}; se guarda en la flash
void eventoWebSocket(uint8_t num, WStype_t tipo, uint8_t* datos, size_t largo) {
    if (tipo != WStype_TEXT) return;
    String json;
    json.reserve(largo);
    for (size_t i = 0; i < largo; i++) json += (char)datos[i];
    if (json.indexOf("\"tipo\":\"config\"") < 0) return;

    float factor = leerNumero(json, "factorVolt", factorVolt);
    if (factor > 0) factorVolt = factor;
    float aspas = leerNumero(json, "aspas", numAspas);
    if (aspas >= 1) numAspas = (int)aspas;
    float maximo = leerNumero(json, "rpmMax", rpmMax);
    if (maximo > 0) rpmMax = maximo;
    calcularDebounce();

    prefs.begin("config", false);
    prefs.putFloat("factor", factorVolt);
    prefs.putFloat("aspas", numAspas);
    prefs.putFloat("rpmMax", rpmMax);
    prefs.end();
    Serial.printf("Config: factor %.3f, aspas %.0f, RPM max %.0f, antirrebote %lu us\n",
                  factorVolt, numAspas, rpmMax, debounceUs);

    char ack[80];
    snprintf(ack, sizeof(ack), "{\"tipo\":\"ack\",\"factorVolt\":%.3f,\"aspas\":%.0f}", factorVolt, numAspas);
    webSocket.sendTXT(num, ack);
}

void mostrarOled(int rpm, float volts, bool tempOk, float tempObj, float tempAmb, float mT) {
    display.clearDisplay();
    display.setTextSize(1);
    display.setCursor(0, 0);
    display.printf("WiFi clientes: %d", WiFi.softAPgetStationNum());
    display.setCursor(0, 14);
    display.printf("RPM:   %d", rpm);
    display.setCursor(0, 24);
    display.printf("Volts: %.2f V", volts);
    display.setCursor(0, 34);
    if (tempOk) display.printf("Temp:  %.1f C", tempObj);
    else        display.print("Temp:  sin sensor");
    display.setCursor(0, 44);
    if (tempOk) display.printf("T.amb: %.1f C", tempAmb);
    else        display.print("T.amb: --");
    display.setCursor(0, 54);
    display.printf("Magn:  %.1f mT", mT);
    display.display();
}

void setup() {
    Serial.begin(115200);

    prefs.begin("config", true);
    factorVolt = prefs.getFloat("factor", 1.0);
    numAspas = prefs.getFloat("aspas", 3);
    rpmMax = prefs.getFloat("rpmMax", 7000);
    prefs.end();
    calcularDebounce();

    analogReadResolution(12);
    analogSetPinAttenuation(POT_PIN, ADC_11db);
    analogSetPinAttenuation(HALL_PIN, ADC_11db);
    potMvFiltrado = analogReadMilliVolts(POT_PIN);

    WiFi.softAP(ssid, password);
    Serial.print("IP del servidor: ");
    Serial.println(WiFi.softAPIP());  // 192.168.4.1
    webSocket.begin();
    webSocket.onEvent(eventoWebSocket);

    Wire.begin(21, 22);
    Wire.setClock(100000);
    if (!display.begin(SSD1306_SWITCHCAPVCC, 0x3C)) {
        Serial.println("Error al iniciar la OLED");
        for (;;);
    }
    display.setTextColor(WHITE);

    mlxOk = mlx.begin();
    if (!mlxOk) Serial.println("No se encontró el MLX90614");

    // Cero del SS49E: sin imán cerca al encender
    hallCeroMv = leerHallMv(500);
    Serial.printf("Cero del SS49E: %.0f mV\n", hallCeroMv);

    pinMode(SENSOR_PIN, INPUT_PULLUP);
    attachInterrupt(digitalPinToInterrupt(SENSOR_PIN), calcularPulso, FALLING);

    conteoPulsos = 0;
    tEnvio = millis();
}

void loop() {
    webSocket.loop();
    unsigned long ahora = millis();

    if (ahora - tPot >= 50) {
        tPot = ahora;
        actualizarPot();
    }

    if (ahora - tEnvio >= 1000) {
        unsigned long dt = ahora - tEnvio;
        tEnvio = ahora;

        noInterrupts();
        unsigned long pulsos = conteoPulsos;
        conteoPulsos = 0;
        interrupts();

        int rpm = (int)(pulsos * 60000.0 / (numAspas * dt));
        float volts = leerVolts();
        float gauss = leerGauss();
        float mT = gauss / 10.0;

        float tempObj = NAN, tempAmb = NAN;
        if (mlxOk) {
            tempObj = mlx.readObjectTempC();
            tempAmb = mlx.readAmbientTempC();
        }
        bool tempOk = !isnan(tempObj) && !isnan(tempAmb);

        Serial.printf("RPM: %d | V: %.2f | T: %.1f C | B: %.2f mT\n", rpm, volts, tempObj, mT);
        mostrarOled(rpm, volts, tempOk, tempObj, tempAmb, mT);

        char mensaje[160];
        snprintf(mensaje, sizeof(mensaje),
                 "{\"tipo\":\"datos\",\"rpm\":%d,\"volts\":%.2f,\"temp\":%.1f,\"tempAmb\":%.1f,\"gauss\":%.1f,\"mT\":%.2f}",
                 rpm, volts,
                 tempOk ? tempObj : -999.0, tempOk ? tempAmb : -999.0,
                 gauss, mT);
        webSocket.broadcastTXT(mensaje);
    }
}
```

---

## Anexo B. Código Kotlin

### `MainActivity.kt`

```kotlin
package com.example.proyecto_parcial2

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.proyecto_parcial2.ui.PantallaControl
import com.example.proyecto_parcial2.ui.theme.ProyectoParcial2Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // La pantalla no se apaga mientras se monitorean los sensores
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            ProyectoParcial2Theme {
                PantallaControl(onSalir = { finish() })
            }
        }
    }
}
```

### `ControlViewModel.kt`

```kotlin
package com.example.proyecto_parcial2

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyecto_parcial2.datos.ConexionEsp32
import com.example.proyecto_parcial2.datos.Configuracion
import com.example.proyecto_parcial2.datos.Lectura
import com.example.proyecto_parcial2.datos.RepositorioConfiguracion
import com.example.proyecto_parcial2.datos.TipoSensor
import com.example.proyecto_parcial2.datos.evaluarSensores
import com.example.proyecto_parcial2.ia.MotorGemma
import com.example.proyecto_parcial2.ia.Prompts
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Puntos por sensor en la gráfica (1 lectura/s = último minuto). */
const val PUNTOS_GRAFICA = 60

data class Telemetria(
    val ultima: Lectura? = null,
    /** Historial por sensor; Float.NaN = sin dato en ese segundo. */
    val historial: Map<TipoSensor, List<Float>> = TipoSensor.entries.associateWith { emptyList() },
    /** false si el ESP32 dejó de mandar datos hace más de 3.5 s. */
    val vigente: Boolean = false
)

enum class Autor { USUARIO, GEMMA, SISTEMA }

data class MensajeChat(
    val id: Long,
    val autor: Autor,
    val texto: String,
    val esAnalisis: Boolean = false,
    val enCurso: Boolean = false
)

data class ChatUi(
    val mensajes: List<MensajeChat> = emptyList(),
    val generando: Boolean = false
)

class ControlViewModel(app: Application) : AndroidViewModel(app) {

    private val repositorio = RepositorioConfiguracion(app)
    private val _config = MutableStateFlow(repositorio.cargar())
    val config: StateFlow<Configuracion> = _config.asStateFlow()

    private val conexion = ConexionEsp32(app, viewModelScope)
    val estadoConexion: StateFlow<ConexionEsp32.Estado> = conexion.estado

    private val _telemetria = MutableStateFlow(Telemetria())
    val telemetria: StateFlow<Telemetria> = _telemetria.asStateFlow()

    private val motor = MotorGemma(app)
    val estadoGemma: StateFlow<MotorGemma.Estado> = motor.estado

    private val _chat = MutableStateFlow(ChatUi())
    val chat: StateFlow<ChatUi> = _chat.asStateFlow()

    /** Avance (0..1) al copiar el modelo; null si no se está copiando. */
    private val _progresoCopia = MutableStateFlow<Float?>(null)
    val progresoCopia: StateFlow<Float?> = _progresoCopia.asStateFlow()

    /** Mensajes cortos para el Snackbar. */
    private val _avisos = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val avisos: SharedFlow<String> = _avisos.asSharedFlow()

    private var generacion: Job? = null
    private var siguienteId = 0L

    init {
        viewModelScope.launch { conexion.lecturas.collect { agregarLectura(it) } }
        viewModelScope.launch {
            conexion.confirmaciones.collect { _avisos.emit("Configuración aplicada en el ESP32") }
        }
        // Cada vez que se conecta, el ESP32 recibe la configuración actual
        conexion.alConectar = { conexion.enviarConfiguracion(_config.value) }
        viewModelScope.launch {
            while (isActive) {
                delay(1000)
                revisarVigencia()
            }
        }
        val cfg = _config.value
        cfg.rutaModelo?.let { motor.cargar(it, cfg.usarGpu, cfg.prompt) }
        conectar()
    }

    // ---------------- ESP32 ----------------

    fun conectar() {
        val cfg = _config.value
        conexion.conectar(cfg.ip, cfg.puerto)
    }

    fun desconectar() {
        conexion.desconectar()
        _telemetria.update { it.copy(vigente = false) }
    }

    private fun agregarLectura(lectura: Lectura) {
        _telemetria.update { actual ->
            Telemetria(
                ultima = lectura,
                historial = TipoSensor.entries.associateWith { tipo ->
                    val anterior = actual.historial[tipo].orEmpty()
                    (anterior + (lectura.valor(tipo) ?: Float.NaN)).takeLast(PUNTOS_GRAFICA)
                },
                vigente = true
            )
        }
    }

    private fun revisarVigencia() {
        val actual = _telemetria.value
        val ultima = actual.ultima ?: return
        if (actual.vigente && System.currentTimeMillis() - ultima.instante > 3500) {
            _telemetria.update { it.copy(vigente = false) }
        }
    }

    // ---------------- Gemma ----------------

    private fun evaluacionesActuales() =
        evaluarSensores(_telemetria.value.ultima, _config.value)

    fun analizar() {
        val evaluaciones = evaluacionesActuales()
        if (_telemetria.value.ultima == null) {
            agregarMensajeSistema("Sin lecturas del ESP32.")
            return
        }
        preguntar(
            visible = "Analizar sensores",
            prompt = Prompts.analisis(evaluaciones, _config.value.margenAlerta, _telemetria.value.ultima),
            esAnalisis = true
        )
    }

    fun enviarMensaje(texto: String) {
        val limpio = texto.trim()
        if (limpio.isEmpty()) return
        preguntar(
            visible = limpio,
            prompt = Prompts.conContexto(limpio, evaluacionesActuales()),
            esAnalisis = false
        )
    }

    fun detener() {
        motor.cancelar()
        // Si el motor no se detiene solo, se corta la recolección
        viewModelScope.launch {
            delay(2000)
            if (_chat.value.generando) generacion?.cancel()
        }
    }

    fun nuevaConversacion() {
        if (_chat.value.generando) return
        motor.reiniciarConversacion(_config.value.prompt)
        _chat.value = ChatUi()
    }

    private fun preguntar(visible: String, prompt: String, esAnalisis: Boolean) {
        if (_chat.value.generando) return
        if (motor.estado.value !is MotorGemma.Estado.Listo) {
            agregarMensajeSistema("El modelo no está cargado.")
            return
        }
        val idPregunta = siguienteId++
        val idRespuesta = siguienteId++
        _chat.update {
            it.copy(
                mensajes = it.mensajes +
                    MensajeChat(idPregunta, Autor.USUARIO, visible, esAnalisis = esAnalisis) +
                    MensajeChat(idRespuesta, Autor.GEMMA, "", enCurso = true),
                generando = true
            )
        }
        generacion = viewModelScope.launch {
            try {
                motor.enviar(prompt).collect { trozo ->
                    actualizarMensaje(idRespuesta) { it.copy(texto = it.texto + trozo) }
                }
            } catch (e: CancellationException) {
                actualizarMensaje(idRespuesta) { it.copy(texto = it.texto + "\n\n(detenido)") }
            } catch (e: Throwable) {
                actualizarMensaje(idRespuesta) { it.copy(texto = it.texto + "\n\n[Error: ${e.message}]") }
            } finally {
                actualizarMensaje(idRespuesta) {
                    it.copy(enCurso = false, texto = it.texto.ifBlank { "(sin respuesta)" })
                }
                _chat.update { it.copy(generando = false) }
            }
        }
    }

    private fun actualizarMensaje(id: Long, cambio: (MensajeChat) -> MensajeChat) {
        _chat.update { chat ->
            chat.copy(mensajes = chat.mensajes.map { if (it.id == id) cambio(it) else it })
        }
    }

    private fun agregarMensajeSistema(texto: String) {
        _chat.update { it.copy(mensajes = it.mensajes + MensajeChat(siguienteId++, Autor.SISTEMA, texto)) }
    }

    // ---------------- Configuración ----------------

    fun guardarConfiguracion(nueva: Configuracion) {
        val anterior = _config.value
        _config.value = nueva
        repositorio.guardar(nueva)

        if (anterior.ip != nueva.ip || anterior.puerto != nueva.puerto) {
            conexion.desconectar()
            conectar()  // Al reconectar se envía la configuración
        } else if (!conexion.enviarConfiguracion(nueva)) {
            viewModelScope.launch { _avisos.emit("Se enviará al ESP32 al conectar") }
        }
        val ruta = nueva.rutaModelo
        if (ruta != null && anterior.usarGpu != nueva.usarGpu) {
            motor.cargar(ruta, nueva.usarGpu, nueva.prompt)  // Recarga con el otro backend
            _chat.value = ChatUi()
        } else if (anterior.prompt != nueva.prompt) {
            nuevaConversacion()
        }
    }

    /** Copia el .litertlm elegido y lo carga. */
    fun seleccionarModelo(uri: Uri) {
        if (_progresoCopia.value != null) return
        viewModelScope.launch {
            _progresoCopia.value = 0f
            try {
                motor.descargar()
                val ruta = motor.copiarModelo(uri) { _progresoCopia.value = it }
                val cfg = _config.value.copy(rutaModelo = ruta)
                _config.value = cfg
                repositorio.guardar(cfg)
                _chat.value = ChatUi()
                motor.cargar(ruta, cfg.usarGpu, cfg.prompt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                agregarMensajeSistema("No se pudo copiar el modelo: ${e.message}")
            } finally {
                _progresoCopia.value = null
            }
        }
    }

    override fun onCleared() {
        conexion.desconectar()
        motor.cerrar()
        super.onCleared()
    }
}
```

### `datos/Modelos.kt`

```kotlin
package com.example.proyecto_parcial2.datos

import com.example.proyecto_parcial2.ia.Prompts
import java.util.Locale
import kotlin.math.abs

/**
 * Sensores del proyecto y su rango por defecto.
 * alertaEnMinimo: también avisa cuando el valor se acerca al mínimo.
 * limiteInferior/limiteSuperior: tope permitido al configurar el rango.
 */
enum class TipoSensor(
    val nombre: String,
    val unidad: String,
    val minimoDefecto: Float,
    val maximoDefecto: Float,
    private val decimales: Int,
    val alertaEnMinimo: Boolean,
    val limiteInferior: Float? = null,
    val limiteSuperior: Float? = null
) {
    RPM("RPM", "rpm", 0f, 7000f, 0, alertaEnMinimo = false),
    VOLTAJE("Voltaje", "V", 0f, 3.3f, 2, alertaEnMinimo = true),
    TEMPERATURA("Temperatura", "°C", 15f, 42f, 1, alertaEnMinimo = true),
    MAGNETICO("Campo magnético", "mT", -90f, 90f, 1, alertaEnMinimo = true, limiteInferior = -90f, limiteSuperior = 90f);

    fun formatear(valor: Float): String =
        String.format(Locale.US, "%,.${decimales}f", valor)
}

data class RangoSensor(val minimo: Float, val maximo: Float) {
    val amplitud: Float get() = (maximo - minimo).takeIf { it > 0f } ?: 1f
}

data class Configuracion(
    val ip: String = "192.168.4.1",
    val puerto: Int = 81,
    val factorVoltaje: Float = 1f,
    val numAspas: Int = 3,
    val rangos: Map<TipoSensor, RangoSensor> =
        TipoSensor.entries.associateWith { RangoSensor(it.minimoDefecto, it.maximoDefecto) },
    val margenAlerta: Float = 10f,
    val prompt: String = Prompts.SISTEMA_PREDETERMINADO,
    val rutaModelo: String? = null,
    val usarGpu: Boolean = true
) {
    fun rango(tipo: TipoSensor): RangoSensor =
        rangos[tipo] ?: RangoSensor(tipo.minimoDefecto, tipo.maximoDefecto)
}

/** Mensaje del ESP32: {"tipo":"datos","rpm":..,"volts":..,"temp":..,"tempAmb":..,"gauss":..,"mT":..} */
data class Lectura(
    val rpm: Float,
    val volts: Float,
    val temperatura: Float?,
    val temperaturaAmbiente: Float?,
    val gauss: Float,
    val instante: Long = System.currentTimeMillis()
) {
    val militesla: Float get() = gauss / 10f

    fun valor(tipo: TipoSensor): Float? = when (tipo) {
        TipoSensor.RPM -> rpm
        TipoSensor.VOLTAJE -> volts
        TipoSensor.TEMPERATURA -> temperatura
        TipoSensor.MAGNETICO -> militesla
    }
}

enum class Nivel(val etiquetaUi: String, val etiquetaIa: String) {
    SIN_DATO("Sin lectura", "SIN LECTURA"),
    NORMAL("Normal", "NORMAL"),
    PRECAUCION("Elevado", "NORMAL (cerca del margen)"),
    CERCA_LIMITE("Cerca del límite", "CERCA DEL LÍMITE"),
    FUERA_RANGO("Fuera de rango", "FUERA DE RANGO")
}

data class EvaluacionSensor(
    val tipo: TipoSensor,
    val valor: Float?,
    val rango: RangoSensor,
    /** Posición del valor dentro de [mínimo, máximo], en %. */
    val porcentaje: Float,
    val umbralMaximo: Float,
    /** null si el sensor no avisa en el mínimo. */
    val umbralMinimo: Float?,
    val nivel: Nivel
) {
    val enAlerta: Boolean get() = nivel == Nivel.CERCA_LIMITE || nivel == Nivel.FUERA_RANGO

    /** Límite al que está más cerca el valor (el máximo si el sensor no avisa en el mínimo). */
    val limiteCercano: Float
        get() {
            val v = valor ?: return rango.maximo
            if (!tipo.alertaEnMinimo) return rango.maximo
            return if (v >= (rango.minimo + rango.maximo) / 2f) rango.maximo else rango.minimo
        }

    val esLimiteMaximo: Boolean get() = limiteCercano == rango.maximo

    val distanciaAlLimite: Float get() = abs(limiteCercano - (valor ?: 0f))
}

fun evaluarSensores(lectura: Lectura?, config: Configuracion): List<EvaluacionSensor> =
    TipoSensor.entries.map { tipo ->
        val rango = config.rango(tipo)
        val margen = rango.amplitud * config.margenAlerta / 100f
        val umbralMaximo = rango.maximo - margen
        val umbralMinimo = if (tipo.alertaEnMinimo) rango.minimo + margen else null
        val valor = lectura?.valor(tipo)
        if (valor == null) {
            EvaluacionSensor(tipo, null, rango, 0f, umbralMaximo, umbralMinimo, Nivel.SIN_DATO)
        } else {
            val porcentaje = (valor - rango.minimo) / rango.amplitud * 100f
            val cercaMinimo = umbralMinimo != null && valor <= umbralMinimo
            val elevadoMinimo = umbralMinimo != null && valor <= umbralMinimo + margen
            val nivel = when {
                valor > rango.maximo || valor < rango.minimo -> Nivel.FUERA_RANGO
                valor >= umbralMaximo || cercaMinimo -> Nivel.CERCA_LIMITE
                valor >= umbralMaximo - margen || elevadoMinimo -> Nivel.PRECAUCION
                else -> Nivel.NORMAL
            }
            EvaluacionSensor(tipo, valor, rango, porcentaje, umbralMaximo, umbralMinimo, nivel)
        }
    }

fun formatoPorcentaje(valor: Float): String = String.format(Locale.US, "%.1f %%", valor)
```

### `datos/RepositorioConfiguracion.kt`

```kotlin
package com.example.proyecto_parcial2.datos

import android.content.Context
import androidx.core.content.edit

class RepositorioConfiguracion(context: Context) {

    private val prefs = context.getSharedPreferences("configuracion_v2", Context.MODE_PRIVATE)

    // Al subir este número, la app vuelve a los rangos por defecto (conserva IP, factor y modelo)
    private val version = 5

    fun cargar(): Configuracion {
        val defecto = Configuracion()
        val rangos = TipoSensor.entries.associateWith { tipo ->
            RangoSensor(
                minimo = prefs.getFloat("min_${tipo.name}", tipo.minimoDefecto),
                maximo = prefs.getFloat("max_${tipo.name}", tipo.maximoDefecto)
            )
        }
        val guardada = Configuracion(
            ip = prefs.getString("ip", null) ?: defecto.ip,
            puerto = prefs.getInt("puerto", defecto.puerto),
            factorVoltaje = prefs.getFloat("factorVoltaje", defecto.factorVoltaje),
            numAspas = prefs.getInt("numAspas", defecto.numAspas),
            rangos = rangos,
            margenAlerta = prefs.getFloat("margen", defecto.margenAlerta),
            prompt = prefs.getString("prompt", null) ?: defecto.prompt,
            rutaModelo = prefs.getString("rutaModelo", null),
            usarGpu = prefs.getBoolean("usarGpu", defecto.usarGpu)
        )
        val versionGuardada = prefs.getInt("version", 0)
        if (versionGuardada >= version) return guardada
        var actualizada = if (versionGuardada < 4) {
            guardada.copy(rangos = defecto.rangos)
        } else {
            // v5: solo cambia el máximo de RPM por defecto (7000)
            guardada.copy(rangos = guardada.rangos + (TipoSensor.RPM to defecto.rango(TipoSensor.RPM)))
        }
        if (versionGuardada < 3) {
            actualizada = actualizada.copy(margenAlerta = defecto.margenAlerta, prompt = defecto.prompt)
        }
        guardar(actualizada)
        return actualizada
    }

    fun guardar(config: Configuracion) {
        prefs.edit {
            putString("ip", config.ip)
            putInt("puerto", config.puerto)
            putFloat("factorVoltaje", config.factorVoltaje)
            putInt("numAspas", config.numAspas)
            TipoSensor.entries.forEach { tipo ->
                val rango = config.rango(tipo)
                putFloat("min_${tipo.name}", rango.minimo)
                putFloat("max_${tipo.name}", rango.maximo)
            }
            putFloat("margen", config.margenAlerta)
            putString("prompt", config.prompt)
            putString("rutaModelo", config.rutaModelo)
            putBoolean("usarGpu", config.usarGpu)
            putInt("version", version)
        }
    }
}
```

### `datos/ConexionEsp32.kt`

```kotlin
package com.example.proyecto_parcial2.datos

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import org.json.JSONException
import org.json.JSONObject
import java.net.URI
import java.util.Locale

/** Cliente WebSocket del ESP32 (ws://192.168.4.1:81) con reconexión automática. */
class ConexionEsp32(context: Context, private val scope: CoroutineScope) {

    enum class Estado { DESCONECTADO, CONECTANDO, CONECTADO }

    private val _estado = MutableStateFlow(Estado.DESCONECTADO)
    val estado: StateFlow<Estado> = _estado.asStateFlow()

    private val _lecturas = MutableSharedFlow<Lectura>(extraBufferCapacity = 16)
    val lecturas: SharedFlow<Lectura> = _lecturas.asSharedFlow()

    /** Factor de voltaje que el ESP32 confirma después de recibir la configuración. */
    private val _confirmaciones = MutableSharedFlow<Float>(extraBufferCapacity = 4)
    val confirmaciones: SharedFlow<Float> = _confirmaciones.asSharedFlow()

    /** Se llama cada vez que se abre la conexión (para mandar la configuración). */
    var alConectar: (() -> Unit)? = null

    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private var callbackRed: ConnectivityManager.NetworkCallback? = null

    @Volatile private var cliente: WebSocketClient? = null
    @Volatile private var deseaConectado = false
    private var uri: URI? = null
    private var reconexion: Job? = null

    fun conectar(ip: String, puerto: Int) {
        deseaConectado = true
        uri = URI("ws://$ip:$puerto")
        vincularWifi()
        abrir()
    }

    fun desconectar() {
        deseaConectado = false
        reconexion?.cancel()
        val anterior = cliente
        cliente = null
        runCatching { anterior?.close() }
        desvincularWifi()
        _estado.value = Estado.DESCONECTADO
    }

    /** Envía al ESP32 los valores que usa: factor de voltaje, aspas y RPM máximas (los guarda en su flash). */
    fun enviarConfiguracion(config: Configuracion): Boolean {
        val c = cliente ?: return false
        if (!c.isOpen) return false
        val factor = String.format(Locale.US, "%.3f", config.factorVoltaje)
        val rpmMax = config.rango(TipoSensor.RPM).maximo.toInt()
        val json = "{\"tipo\":\"config\",\"factorVolt\":$factor,\"aspas\":${config.numAspas},\"rpmMax\":$rpmMax}"
        return runCatching { c.send(json) }.isSuccess
    }

    private fun abrir() {
        val destino = uri ?: return
        val anterior = cliente
        cliente = null
        runCatching { anterior?.close() }
        _estado.value = Estado.CONECTANDO

        val nuevo = object : WebSocketClient(destino) {
            override fun onOpen(handshakedata: ServerHandshake?) {
                if (this !== cliente) return
                _estado.value = Estado.CONECTADO
                alConectar?.invoke()
            }

            override fun onMessage(message: String?) {
                if (this !== cliente || message == null) return
                procesar(message)
            }

            override fun onClose(code: Int, reason: String?, remote: Boolean) {
                if (this === cliente) alPerderConexion()
            }

            override fun onError(ex: Exception?) {
                ex?.printStackTrace()
                if (this === cliente) alPerderConexion()
            }
        }
        nuevo.connectionLostTimeout = 5
        cliente = nuevo
        nuevo.connect()
    }

    private fun alPerderConexion() {
        if (!deseaConectado) {
            _estado.value = Estado.DESCONECTADO
            return
        }
        _estado.value = Estado.CONECTANDO
        if (reconexion?.isActive == true) return
        reconexion = scope.launch {
            delay(3000)
            if (deseaConectado) abrir()
        }
    }

    private fun procesar(texto: String) {
        try {
            val json = JSONObject(texto)
            when {
                json.optString("tipo") == "ack" ->
                    _confirmaciones.tryEmit(json.optDouble("factorVolt", 1.0).toFloat())

                json.has("rpm") -> {
                    // El ESP32 manda -999 cuando el MLX90614 no responde
                    fun temperatura(clave: String): Float? =
                        json.optDouble(clave, -999.0).takeIf { !it.isNaN() && it > -900.0 }?.toFloat()
                    _lecturas.tryEmit(
                        Lectura(
                            rpm = json.optDouble("rpm", 0.0).toFloat(),
                            volts = json.optDouble("volts", 0.0).toFloat(),
                            temperatura = temperatura("temp"),
                            temperaturaAmbiente = temperatura("tempAmb"),
                            gauss = json.optDouble("gauss", 0.0).toFloat()
                        )
                    )
                }
            }
        } catch (e: JSONException) {
            // Mensaje inválido: se ignora
        }
    }

    // La red del ESP32 no tiene internet; se amarra la app al Wi-Fi para que el WebSocket salga por ahí.
    private fun vincularWifi() {
        val connectivity = connectivity ?: return
        if (callbackRed != null) return
        val solicitud = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                connectivity.bindProcessToNetwork(network)
            }

            override fun onLost(network: Network) {
                connectivity.bindProcessToNetwork(null)
            }
        }
        runCatching {
            connectivity.registerNetworkCallback(solicitud, callback)
            callbackRed = callback
        }
    }

    private fun desvincularWifi() {
        val callback = callbackRed ?: return
        callbackRed = null
        runCatching { connectivity?.unregisterNetworkCallback(callback) }
        runCatching { connectivity?.bindProcessToNetwork(null) }
    }
}
```

### `ia/MotorGemma.kt`

```kotlin
package com.example.proyecto_parcial2.ia

import android.content.Context
import android.net.Uri
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors

/**
 * Gemma 4 E2B-it ejecutándose dentro de la tablet con LiteRT-LM
 * (el mismo motor que usa la app Google AI Edge Gallery de las figuras 3 a 14).
 *
 * Todas las llamadas al motor van por un solo hilo, como recomienda la guía de LiteRT-LM.
 */
class MotorGemma(private val context: Context) {

    sealed interface Estado {
        data object SinModelo : Estado
        data class Cargando(val detalle: String) : Estado
        data class Listo(val backend: String) : Estado
        data class Error(val mensaje: String) : Estado
    }

    private val hilo = Executors.newSingleThreadExecutor()
    private val despachador = hilo.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + despachador)
    private val candado = Mutex()

    private var engine: Engine? = null
    private var conversacion: Conversation? = null
    private var instruccionSistema: String = Prompts.SISTEMA_PREDETERMINADO

    private val _estado = MutableStateFlow<Estado>(Estado.SinModelo)
    val estado: StateFlow<Estado> = _estado.asStateFlow()

    /** Carga el modelo (.litertlm). Intenta GPU y, si falla, usa CPU. Tarda hasta ~1 min. */
    fun cargar(ruta: String, usarGpu: Boolean, instruccion: String) {
        scope.launch {
            candado.withLock {
                liberar()
                instruccionSistema = instruccion
                if (!File(ruta).exists()) {
                    _estado.value = Estado.SinModelo
                    return@withLock
                }
                val opciones = buildList<Pair<String, Backend>> {
                    if (usarGpu) add("GPU" to Backend.GPU())
                    add("CPU" to Backend.CPU())
                }
                var ultimoError: Throwable? = null
                for ((nombre, backend) in opciones) {
                    _estado.value = Estado.Cargando("Cargando modelo ($nombre)…")
                    try {
                        val nuevo = Engine(
                            EngineConfig(
                                modelPath = ruta,
                                backend = backend,
                                cacheDir = context.cacheDir.path
                            )
                        )
                        nuevo.initialize()
                        engine = nuevo  // Solo se guarda si initialize() terminó bien
                        conversacion = nuevo.createConversation(configuracionConversacion())
                        _estado.value = Estado.Listo(nombre)
                        return@withLock
                    } catch (e: Throwable) {
                        ultimoError = e
                        liberar()
                    }
                }
                _estado.value = Estado.Error(ultimoError?.message ?: "No se pudo cargar el modelo")
            }
        }
    }

    /** Envía un mensaje a Gemma y devuelve la respuesta en trozos (streaming). */
    fun enviar(mensaje: String): Flow<String> = flow {
        val conv = conversacion ?: throw IllegalStateException("El modelo Gemma no está cargado")
        conv.sendMessageAsync(mensaje).collect { trozo -> emit(trozo.toString()) }
    }.flowOn(despachador)

    /** Detiene la respuesta que se está generando. */
    fun cancelar() {
        scope.launch { runCatching { conversacion?.cancelProcess() } }
    }

    /** Borra el historial del chat (y aplica un prompt de sistema nuevo si se cambió). */
    fun reiniciarConversacion(instruccion: String) {
        scope.launch {
            candado.withLock {
                instruccionSistema = instruccion
                val motor = engine ?: return@withLock
                runCatching { conversacion?.close() }
                conversacion = null
                try {
                    conversacion = motor.createConversation(configuracionConversacion())
                } catch (e: Throwable) {
                    _estado.value = Estado.Error(e.message ?: "No se pudo crear la conversación")
                }
            }
        }
    }

    /**
     * Copia el archivo elegido (p. ej. desde Descargas) a la memoria interna de la app.
     * LiteRT-LM necesita una ruta de archivo real, no un content://.
     */
    suspend fun copiarModelo(uri: Uri, progreso: (Float) -> Unit): String = withContext(Dispatchers.IO) {
        val carpeta = File(context.filesDir, "modelos").apply { mkdirs() }
        val destino = File(carpeta, "gemma-4-E2B-it.litertlm")
        val temporal = File(carpeta, "gemma-4-E2B-it.litertlm.tmp")
        val resolver = context.contentResolver
        val total = runCatching {
            resolver.openAssetFileDescriptor(uri, "r")?.use { it.length }
        }.getOrNull() ?: -1L

        val entrada = resolver.openInputStream(uri) ?: throw IOException("No se pudo abrir el archivo")
        entrada.use { input ->
            temporal.outputStream().use { output ->
                val buffer = ByteArray(1 shl 20)  // 1 MB
                var copiados = 0L
                while (true) {
                    ensureActive()
                    val leidos = input.read(buffer)
                    if (leidos < 0) break
                    output.write(buffer, 0, leidos)
                    copiados += leidos
                    if (total > 0) progreso((copiados.toFloat() / total).coerceIn(0f, 1f))
                }
            }
        }
        if (destino.exists()) destino.delete()
        if (!temporal.renameTo(destino)) throw IOException("No se pudo guardar el modelo")
        destino.absolutePath
    }

    /** Libera el modelo de la memoria (antes de reemplazarlo). */
    suspend fun descargar() {
        withContext(despachador) {
            candado.withLock {
                liberar()
                _estado.value = Estado.SinModelo
            }
        }
    }

    fun cerrar() {
        scope.launch {
            candado.withLock { liberar() }
        }.invokeOnCompletion {
            scope.cancel()
            hilo.shutdown()
        }
    }

    private fun configuracionConversacion() = ConversationConfig(
        systemInstruction = Contents.of(instruccionSistema),
        samplerConfig = SamplerConfig(topK = 40, topP = 0.95, temperature = 0.4)
    )

    private fun liberar() {
        runCatching { conversacion?.close() }
        conversacion = null
        runCatching { engine?.close() }
        engine = null
    }
}
```

### `ia/Prompts.kt`

```kotlin
package com.example.proyecto_parcial2.ia

import com.example.proyecto_parcial2.datos.EvaluacionSensor
import com.example.proyecto_parcial2.datos.Lectura
import com.example.proyecto_parcial2.datos.TipoSensor
import com.example.proyecto_parcial2.datos.formatoPorcentaje
import java.util.Locale

/**
 * Textos para Gemma. La app calcula qué sensor está cerca del límite y se lo entrega
 * ya resuelto, porque un modelo de 2B no es confiable con la aritmética.
 */
object Prompts {

    val SISTEMA_PREDETERMINADO = """
        Eres el asistente de un sistema de monitoreo con ESP32. Sensores: RPM de una hélice (tacómetro IR), voltaje de un potenciómetro (V), temperatura con MLX90614 (°C) y campo magnético con SS49E (mT).
        No puedes controlar el sistema ni realizar acciones: no puedes encender, apagar, mover ni ajustar nada. Solo recomiendas; el usuario decide y lo hace él mismo.
        Responde en español y de forma breve.

        Si el mensaje empieza con "ANÁLISIS DE SENSORES":
        1. Da el estado general: NORMAL, PRECAUCIÓN o CRÍTICO.
        2. Si un sensor está CERCA DEL LÍMITE o FUERA DE RANGO, nómbralo primero con su valor, el límite y la distancia al límite.
        3. Si ninguno lo está, dilo en una frase.
        4. Recomienda una acción concreta para que el usuario la realice y pregunta si está de acuerdo.
        Usa solo los datos recibidos.

        Si el mensaje empieza con "MENSAJE DEL USUARIO":
        - Responde directamente lo que el usuario escribió.
        - No repitas el análisis de sensores; usa las lecturas solo si la pregunta las necesita.
        - Si te pide hacer algo en el sistema, aclara que no puedes hacerlo y explícale cómo puede hacerlo él.
    """.trimIndent()

    fun analisis(evaluaciones: List<EvaluacionSensor>, margen: Float, lectura: Lectura?): String =
        buildString {
            appendLine("ANÁLISIS DE SENSORES")
            appendLine("Margen de alerta: ${String.format(Locale.US, "%.0f", margen)} % del rango.")
            evaluaciones.forEach { appendLine("- " + describir(it)) }
            lectura?.temperaturaAmbiente?.let {
                appendLine("- Temperatura ambiente: ${TipoSensor.TEMPERATURA.formatear(it)} °C")
            }
            val alertas = evaluaciones.filter { it.enAlerta }
            appendLine()
            appendLine(
                "Sensores cerca del límite: " +
                    if (alertas.isEmpty()) "ninguno." else alertas.joinToString { it.tipo.nombre } + "."
            )
        }

    fun conContexto(textoUsuario: String, evaluaciones: List<EvaluacionSensor>): String =
        buildString {
            appendLine("MENSAJE DEL USUARIO:")
            appendLine(textoUsuario)
            appendLine()
            append("(Lecturas actuales, solo como referencia: ")
            append(
                evaluaciones.joinToString("; ") { e ->
                    val valor = e.valor
                    if (valor == null) "${e.tipo.nombre}: sin lectura"
                    else "${e.tipo.nombre} ${e.tipo.formatear(valor)} ${e.tipo.unidad} (${e.nivel.etiquetaIa})"
                }
            )
            append(")")
        }

    private fun describir(e: EvaluacionSensor): String {
        val t = e.tipo
        val valor = e.valor ?: return "${t.nombre}: sin lectura"
        val limite = if (e.esLimiteMaximo) "máximo" else "mínimo"
        return "${t.nombre}: ${t.formatear(valor)} ${t.unidad} | " +
            "rango ${t.formatear(e.rango.minimo)} a ${t.formatear(e.rango.maximo)} ${t.unidad} | " +
            "${formatoPorcentaje(e.porcentaje)} | estado: ${e.nivel.etiquetaIa} | " +
            "límite más cercano: $limite ${t.formatear(e.limiteCercano)} ${t.unidad}, " +
            "a ${t.formatear(e.distanciaAlLimite)} ${t.unidad}"
    }
}
```

### `ui/PantallaControl.kt`

```kotlin
package com.example.proyecto_parcial2.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proyecto_parcial2.ControlViewModel
import com.example.proyecto_parcial2.Telemetria
import com.example.proyecto_parcial2.datos.ConexionEsp32
import com.example.proyecto_parcial2.datos.EvaluacionSensor
import com.example.proyecto_parcial2.datos.evaluarSensores
import com.example.proyecto_parcial2.ui.theme.VerdeEstado
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Horizontal: sensores a la izquierda y Gemma a la derecha. Vertical: apilados. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaControl(
    onSalir: () -> Unit,
    vm: ControlViewModel = viewModel()
) {
    val config by vm.config.collectAsStateWithLifecycle()
    val conexion by vm.estadoConexion.collectAsStateWithLifecycle()
    val telemetria by vm.telemetria.collectAsStateWithLifecycle()
    val estadoGemma by vm.estadoGemma.collectAsStateWithLifecycle()
    val chat by vm.chat.collectAsStateWithLifecycle()
    val progresoCopia by vm.progresoCopia.collectAsStateWithLifecycle()
    var mostrarConfiguracion by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.avisos.collect { snackbar.showSnackbar(it) } }

    val evaluaciones = remember(telemetria.ultima, config) { evaluarSensores(telemetria.ultima, config) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    Icon(
                        Icons.Filled.Insights,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(start = 16.dp, end = 8.dp)
                            .size(32.dp)
                    )
                },
                title = { Text("Sistema de Control Inteligente", fontWeight = FontWeight.Bold) },
                actions = {
                    ChipConexion(
                        estado = conexion,
                        onClick = {
                            if (conexion == ConexionEsp32.Estado.DESCONECTADO) vm.conectar() else vm.desconectar()
                        }
                    )
                    Spacer(Modifier.width(12.dp))
                    FilledTonalButton(onClick = { mostrarConfiguracion = true }) {
                        Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Configurar")
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = onSalir) {
                        Icon(Icons.Filled.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Salir")
                    }
                    Spacer(Modifier.width(16.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { relleno ->
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(relleno)
                .consumeWindowInsets(relleno)
                .imePadding()
        ) {
            val horizontal = maxWidth >= 840.dp
            val panelGemma = @Composable { modificador: Modifier ->
                PanelGemma(
                    estadoModelo = estadoGemma,
                    chat = chat,
                    onAnalizar = vm::analizar,
                    onEnviar = vm::enviarMensaje,
                    onDetener = vm::detener,
                    onNuevaConversacion = vm::nuevaConversacion,
                    onAbrirConfiguracion = { mostrarConfiguracion = true },
                    modifier = modificador
                )
            }
            if (horizontal) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    PanelSensores(
                        evaluaciones = evaluaciones,
                        telemetria = telemetria,
                        compacto = false,
                        modifier = Modifier
                            .weight(1.35f)
                            .fillMaxHeight()
                    )
                    panelGemma(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PanelSensores(
                        evaluaciones = evaluaciones,
                        telemetria = telemetria,
                        compacto = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    panelGemma(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        }
    }

    if (mostrarConfiguracion) {
        DialogoConfiguracion(
            config = config,
            estadoModelo = estadoGemma,
            progresoCopia = progresoCopia,
            onSeleccionarModelo = vm::seleccionarModelo,
            onGuardar = {
                vm.guardarConfiguracion(it)
                mostrarConfiguracion = false
            },
            onCerrar = { mostrarConfiguracion = false }
        )
    }
}

@Composable
private fun PanelSensores(
    evaluaciones: List<EvaluacionSensor>,
    telemetria: Telemetria,
    compacto: Boolean,
    modifier: Modifier = Modifier
) {
    val formatoHora = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Sensores",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            val ultima = telemetria.ultima
            Text(
                text = when {
                    ultima == null -> "Sin datos"
                    telemetria.vigente -> formatoHora.format(Date(ultima.instante))
                    else -> "Sin datos desde ${formatoHora.format(Date(ultima.instante))}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (ultima != null && !telemetria.vigente) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        evaluaciones.chunked(2).forEach { fila ->
            Row(
                modifier = if (compacto) {
                    Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                },
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                fila.forEach { evaluacion ->
                    TarjetaSensor(
                        evaluacion = evaluacion,
                        historial = telemetria.historial[evaluacion.tipo].orEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun ChipConexion(estado: ConexionEsp32.Estado, onClick: () -> Unit) {
    val (icono, texto, color) = when (estado) {
        ConexionEsp32.Estado.CONECTADO -> Triple(Icons.Filled.Wifi, "Conectado", VerdeEstado)
        ConexionEsp32.Estado.CONECTANDO -> Triple(Icons.Filled.Wifi, "Conectando…", MaterialTheme.colorScheme.tertiary)
        ConexionEsp32.Estado.DESCONECTADO -> Triple(Icons.Filled.WifiOff, "Desconectado", MaterialTheme.colorScheme.error)
    }
    AssistChip(
        onClick = onClick,
        label = { Text(texto) },
        leadingIcon = {
            Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(AssistChipDefaults.IconSize))
        }
    )
}
```

### `ui/TarjetaSensor.kt`

```kotlin
package com.example.proyecto_parcial2.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.proyecto_parcial2.PUNTOS_GRAFICA
import com.example.proyecto_parcial2.datos.Configuracion
import com.example.proyecto_parcial2.datos.EvaluacionSensor
import com.example.proyecto_parcial2.datos.Lectura
import com.example.proyecto_parcial2.datos.RangoSensor
import com.example.proyecto_parcial2.datos.TipoSensor
import com.example.proyecto_parcial2.datos.evaluarSensores
import com.example.proyecto_parcial2.datos.formatoPorcentaje
import com.example.proyecto_parcial2.ui.theme.ColorMagnetico
import com.example.proyecto_parcial2.ui.theme.ColorRpm
import com.example.proyecto_parcial2.ui.theme.ColorTemperatura
import com.example.proyecto_parcial2.ui.theme.ColorVoltaje
import com.example.proyecto_parcial2.ui.theme.ProyectoParcial2Theme
import kotlin.math.sin

// ---------- Estilo de cada sensor ----------

fun TipoSensor.icono(): ImageVector = when (this) {
    TipoSensor.RPM -> Icons.Filled.Speed
    TipoSensor.VOLTAJE -> Icons.Filled.Bolt
    TipoSensor.TEMPERATURA -> Icons.Filled.Thermostat
    TipoSensor.MAGNETICO -> Icons.Filled.Explore
}

fun TipoSensor.colorAcento(): Color = when (this) {
    TipoSensor.RPM -> ColorRpm
    TipoSensor.VOLTAJE -> ColorVoltaje
    TipoSensor.TEMPERATURA -> ColorTemperatura
    TipoSensor.MAGNETICO -> ColorMagnetico
}

// ---------- Tarjeta ----------

@Composable
fun TarjetaSensor(
    evaluacion: EvaluacionSensor,
    historial: List<Float>,
    modifier: Modifier = Modifier
) {
    val tipo = evaluacion.tipo
    val acento = tipo.colorAcento()
    val valor = evaluacion.valor

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(acento.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(tipo.icono(), contentDescription = null, tint = acento)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = tipo.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${tipo.formatear(evaluacion.rango.minimo)} a " +
                            "${tipo.formatear(evaluacion.rango.maximo)} ${tipo.unidad}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = if (valor != null) tipo.formatear(valor) else "--",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = tipo.unidad,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Spacer(Modifier.weight(1f))
                if (valor != null) {
                    Text(
                        text = formatoPorcentaje(evaluacion.porcentaje),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (evaluacion.porcentaje / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = acento,
                trackColor = acento.copy(alpha = 0.15f),
                strokeCap = StrokeCap.Round
            )

            GraficaSensor(
                puntos = historial,
                rango = evaluacion.rango,
                color = acento,
                tipo = tipo,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

// ---------- Gráfica (GraficaView de la app Tacometro, en Compose) ----------

/** Último minuto. Eje Y = rango configurado; si una lectura sale del rango, el eje se amplía. */
@Composable
fun GraficaSensor(
    puntos: List<Float>,
    rango: RangoSensor,
    color: Color,
    tipo: TipoSensor,
    modifier: Modifier = Modifier
) {
    val colorRejilla = MaterialTheme.colorScheme.outlineVariant
    val colorEtiqueta = MaterialTheme.colorScheme.onSurfaceVariant
    val validos = puntos.filter { !it.isNaN() }
    val ejeMin = minOf(rango.minimo, validos.minOrNull() ?: rango.minimo)
    val ejeMax = maxOf(rango.maximo, validos.maxOrNull() ?: rango.maximo)
    val amplitudEje = (ejeMax - ejeMin).takeIf { it > 0f } ?: 1f

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 8.dp)
        ) {
            val ancho = size.width
            val alto = size.height
            val grosorRejilla = 1.dp.toPx()

            for (i in 0..4) {
                val y = alto * i / 4f
                drawLine(colorRejilla, Offset(0f, y), Offset(ancho, y), grosorRejilla)
            }

            fun yDe(valor: Float): Float =
                alto - ((valor - ejeMin) / amplitudEje).coerceIn(0f, 1f) * alto

            if (validos.size < 2) return@Canvas

            val pasoX = ancho / (PUNTOS_GRAFICA - 1)
            val desplazamiento = (PUNTOS_GRAFICA - puntos.size) * pasoX
            val linea = Path()
            val relleno = Path()
            var tramoAbierto = false
            var ultimoX = 0f
            var ultimoY = 0f

            fun cerrarRelleno() {
                relleno.lineTo(ultimoX, alto)
                relleno.close()
            }

            puntos.forEachIndexed { i, valor ->
                if (valor.isNaN()) {
                    if (tramoAbierto) cerrarRelleno()
                    tramoAbierto = false
                    return@forEachIndexed
                }
                val x = desplazamiento + i * pasoX
                val y = yDe(valor)
                if (!tramoAbierto) {
                    linea.moveTo(x, y)
                    relleno.moveTo(x, alto)
                    relleno.lineTo(x, y)
                    tramoAbierto = true
                } else {
                    linea.lineTo(x, y)
                    relleno.lineTo(x, y)
                }
                ultimoX = x
                ultimoY = y
            }
            if (tramoAbierto) cerrarRelleno()

            drawPath(
                path = relleno,
                brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.35f), Color.Transparent))
            )
            drawPath(
                path = linea,
                color = color,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            if (!puntos.last().isNaN()) {
                drawCircle(color, radius = 4.dp.toPx(), center = Offset(ultimoX, ultimoY))
            }
        }

        Text(
            text = "${tipo.formatear(ejeMax)} ${tipo.unidad}",
            style = MaterialTheme.typography.labelSmall,
            color = colorEtiqueta,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(horizontal = 8.dp, vertical = 2.dp)
        )
        Text(
            text = tipo.formatear(ejeMin),
            style = MaterialTheme.typography.labelSmall,
            color = colorEtiqueta,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 360)
@Composable
private fun VistaPreviaTarjeta() {
    val lectura = Lectura(rpm = 18450f, volts = 2.41f, temperatura = 35.2f, temperaturaAmbiente = 24f, gauss = 31f)
    val evaluacion = evaluarSensores(lectura, Configuracion()).first()
    val historial = List(PUNTOS_GRAFICA) { i -> 15000f + 3500f * sin(i / 8f) }
    ProyectoParcial2Theme {
        TarjetaSensor(
            evaluacion = evaluacion,
            historial = historial,
            modifier = Modifier.fillMaxSize().padding(12.dp)
        )
    }
}
```

### `ui/PanelGemma.kt`

```kotlin
package com.example.proyecto_parcial2.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.proyecto_parcial2.Autor
import com.example.proyecto_parcial2.ChatUi
import com.example.proyecto_parcial2.MensajeChat
import com.example.proyecto_parcial2.ia.MotorGemma
import com.example.proyecto_parcial2.ui.theme.RojoAceptar

@Composable
fun PanelGemma(
    estadoModelo: MotorGemma.Estado,
    chat: ChatUi,
    onAnalizar: () -> Unit,
    onEnviar: (String) -> Unit,
    onDetener: () -> Unit,
    onNuevaConversacion: () -> Unit,
    onAbrirConfiguracion: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listo = estadoModelo is MotorGemma.Estado.Listo
    var decision by rememberSaveable { mutableStateOf("") }

    fun enviar() {
        if (decision.isBlank() || !listo || chat.generando) return
        onEnviar(decision)
        decision = ""
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "AI Gemma 4",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = textoEstado(estadoModelo),
                        style = MaterialTheme.typography.bodySmall,
                        color = when (estadoModelo) {
                            is MotorGemma.Estado.Error -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 2
                    )
                }
                IconButton(onClick = onNuevaConversacion, enabled = listo && !chat.generando) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = "Nueva conversación")
                }
            }
            if (estadoModelo is MotorGemma.Estado.Cargando) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (chat.mensajes.isEmpty()) {
                    EstadoVacio(estadoModelo, onAbrirConfiguracion, Modifier.align(Alignment.Center))
                } else {
                    ListaMensajes(chat.mensajes)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onAnalizar,
                    enabled = listo && !chat.generando,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.Insights, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Analizar sensores")
                }
                if (chat.generando) {
                    OutlinedButton(onClick = onDetener, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Detener")
                    }
                }
            }

            OutlinedTextField(
                value = decision,
                onValueChange = { decision = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Digite o Ingrese su decisión...") },
                enabled = listo,
                maxLines = 4,
                shape = MaterialTheme.shapes.extraLarge,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { enviar() }),
                trailingIcon = {
                    FilledIconButton(
                        onClick = { enviar() },
                        enabled = listo && !chat.generando && decision.isNotBlank(),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = RojoAceptar,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = "Aceptar decisión")
                    }
                }
            )
        }
    }
}

@Composable
private fun ListaMensajes(mensajes: List<MensajeChat>) {
    val estadoLista = rememberLazyListState()
    // reverseLayout: lo más nuevo queda abajo y la lista sigue el texto mientras Gemma escribe
    LaunchedEffect(mensajes.size) { estadoLista.animateScrollToItem(0) }
    LazyColumn(
        state = estadoLista,
        reverseLayout = true,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(mensajes.asReversed(), key = { it.id }) { BurbujaMensaje(it) }
    }
}

@Composable
private fun BurbujaMensaje(mensaje: MensajeChat) {
    val esUsuario = mensaje.autor == Autor.USUARIO
    val esquema = MaterialTheme.colorScheme
    val (fondo, texto) = when (mensaje.autor) {
        Autor.USUARIO -> esquema.primaryContainer to esquema.onPrimaryContainer
        Autor.GEMMA -> esquema.surfaceContainerHighest to esquema.onSurface
        Autor.SISTEMA -> esquema.tertiaryContainer to esquema.onTertiaryContainer
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (esUsuario) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = fondo,
            contentColor = texto,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (esUsuario) 18.dp else 4.dp,
                bottomEnd = if (esUsuario) 4.dp else 18.dp
            ),
            modifier = Modifier.widthIn(max = 560.dp)
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (mensaje.enCurso && mensaje.texto.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Pensando…", style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    SelectionContainer {
                        Text(markdownSimple(mensaje.texto), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun EstadoVacio(
    estado: MotorGemma.Estado,
    onAbrirConfiguracion: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sinModelo = estado is MotorGemma.Estado.SinModelo || estado is MotorGemma.Estado.Error
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = if (estado is MotorGemma.Estado.Error) Icons.Filled.ErrorOutline else Icons.Filled.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(40.dp)
        )
        if (sinModelo) {
            FilledTonalButton(onClick = onAbrirConfiguracion) { Text("Cargar modelo") }
        }
    }
}

private fun textoEstado(estado: MotorGemma.Estado): String = when (estado) {
    MotorGemma.Estado.SinModelo -> "Sin modelo"
    is MotorGemma.Estado.Cargando -> estado.detalle
    is MotorGemma.Estado.Listo -> "Gemma 4 E2B · ${estado.backend}"
    is MotorGemma.Estado.Error -> "Error: ${estado.mensaje}"
}

/** Markdown mínimo: **negritas**, # títulos y viñetas. */
fun markdownSimple(texto: String): AnnotatedString = buildAnnotatedString {
    val lineas = texto.lines()
    lineas.forEachIndexed { indice, cruda ->
        val sinSangria = cruda.trimStart()
        when {
            sinSangria.startsWith("#") -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                agregarConNegritas(sinSangria.trimStart('#').trim())
            }
            sinSangria.startsWith("* ") || sinSangria.startsWith("- ") -> {
                append(" ".repeat(cruda.length - sinSangria.length))
                append("• ")
                agregarConNegritas(sinSangria.substring(2))
            }
            else -> agregarConNegritas(cruda)
        }
        if (indice < lineas.lastIndex) append('\n')
    }
}

private fun AnnotatedString.Builder.agregarConNegritas(linea: String) {
    linea.split("**").forEachIndexed { i, parte ->
        if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(parte) }
        else append(parte)
    }
}
```

### `ui/DialogoConfiguracion.kt`

```kotlin
package com.example.proyecto_parcial2.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.proyecto_parcial2.datos.Configuracion
import com.example.proyecto_parcial2.datos.RangoSensor
import com.example.proyecto_parcial2.datos.TipoSensor
import com.example.proyecto_parcial2.ia.MotorGemma
import com.example.proyecto_parcial2.ia.Prompts
import java.io.File
import java.util.Locale

@Composable
fun DialogoConfiguracion(
    config: Configuracion,
    estadoModelo: MotorGemma.Estado,
    progresoCopia: Float?,
    onSeleccionarModelo: (Uri) -> Unit,
    onGuardar: (Configuracion) -> Unit,
    onCerrar: () -> Unit
) {
    var ip by remember { mutableStateOf(config.ip) }
    var puerto by remember { mutableStateOf(config.puerto.toString()) }
    var factor by remember { mutableStateOf(numeroATexto(config.factorVoltaje)) }
    var aspas by remember { mutableStateOf(config.numAspas.toString()) }
    val minimos = remember {
        mutableStateMapOf<TipoSensor, String>().apply {
            TipoSensor.entries.forEach { put(it, numeroATexto(config.rango(it).minimo)) }
        }
    }
    val maximos = remember {
        mutableStateMapOf<TipoSensor, String>().apply {
            TipoSensor.entries.forEach { put(it, numeroATexto(config.rango(it).maximo)) }
        }
    }
    var margen by remember { mutableStateOf(numeroATexto(config.margenAlerta)) }
    var prompt by remember { mutableStateOf(config.prompt) }
    var usarGpu by remember { mutableStateOf(config.usarGpu) }
    var error by remember { mutableStateOf<String?>(null) }

    val selector = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onSeleccionarModelo(uri)
    }

    fun construir(): Configuracion? {
        val numeroPuerto = puerto.trim().toIntOrNull()
        if (ip.isBlank() || numeroPuerto == null || numeroPuerto !in 1..65535) {
            error = "IP o puerto inválido"
            return null
        }
        val numeroFactor = textoANumero(factor)
        if (numeroFactor == null || numeroFactor <= 0f) {
            error = "Factor de voltaje inválido"
            return null
        }
        val numeroAspas = aspas.trim().toIntOrNull()
        if (numeroAspas == null || numeroAspas !in 1..20) {
            error = "Número de aspas inválido (1 a 20)"
            return null
        }
        val rangos = mutableMapOf<TipoSensor, RangoSensor>()
        for (tipo in TipoSensor.entries) {
            val minimo = textoANumero(minimos[tipo])
            val maximo = textoANumero(maximos[tipo])
            if (minimo == null || maximo == null || maximo <= minimo) {
                error = "Rango inválido: ${tipo.nombre}"
                return null
            }
            val inferior = tipo.limiteInferior
            val superior = tipo.limiteSuperior
            if ((inferior != null && minimo < inferior) || (superior != null && maximo > superior)) {
                error = "${tipo.nombre}: de ${numeroATexto(inferior ?: minimo)} a ${numeroATexto(superior ?: maximo)} ${tipo.unidad}"
                return null
            }
            rangos[tipo] = RangoSensor(minimo, maximo)
        }
        val margenNumero = textoANumero(margen)
        if (margenNumero == null || margenNumero <= 0f || margenNumero >= 50f) {
            error = "Margen inválido (1 a 49 %)"
            return null
        }
        if (prompt.isBlank()) {
            error = "Prompt vacío"
            return null
        }
        return config.copy(
            ip = ip.trim(),
            puerto = numeroPuerto,
            factorVoltaje = numeroFactor,
            numAspas = numeroAspas,
            rangos = rangos,
            margenAlerta = margenNumero,
            prompt = prompt.trim(),
            usarGpu = usarGpu
        )
    }

    Dialog(onDismissRequest = onCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 860.dp)
                .fillMaxHeight(0.92f)
        ) {
            Column {
                Text(
                    "Configuración",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 12.dp)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    Seccion("ESP32", Icons.Filled.Wifi) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = ip,
                                onValueChange = { ip = it; error = null },
                                label = { Text("IP") },
                                singleLine = true,
                                modifier = Modifier.weight(2f)
                            )
                            OutlinedTextField(
                                value = puerto,
                                onValueChange = { puerto = it; error = null },
                                label = { Text("Puerto") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Seccion("Mediciones", Icons.Filled.Tune) {
                        TipoSensor.entries.forEach { tipo ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(tipo.icono(), contentDescription = null, tint = tipo.colorAcento())
                                Text(
                                    "${tipo.nombre} (${tipo.unidad})",
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1.3f)
                                )
                                CampoNumero("Mínimo", minimos[tipo].orEmpty(), Modifier.weight(1f)) {
                                    minimos[tipo] = it; error = null
                                }
                                CampoNumero("Máximo", maximos[tipo].orEmpty(), Modifier.weight(1f)) {
                                    maximos[tipo] = it; error = null
                                }
                                // Parámetro que usa el ESP32 para esta medición
                                when (tipo) {
                                    TipoSensor.VOLTAJE -> CampoNumero("Factor", factor, Modifier.weight(1f)) {
                                        factor = it; error = null
                                    }
                                    TipoSensor.RPM -> CampoNumero("Aspas", aspas, Modifier.weight(1f)) {
                                        aspas = it; error = null
                                    }
                                    else -> Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CampoNumero("Margen de alerta (%)", margen, Modifier.weight(1f)) {
                                margen = it; error = null
                            }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = {
                                TipoSensor.entries.forEach {
                                    minimos[it] = numeroATexto(it.minimoDefecto)
                                    maximos[it] = numeroATexto(it.maximoDefecto)
                                }
                                margen = "10"
                                factor = "1"
                                aspas = "3"
                            }) { Text("Restaurar") }
                        }
                    }

                    Seccion("Prompt", Icons.Filled.AutoAwesome) {
                        OutlinedTextField(
                            value = prompt,
                            onValueChange = { prompt = it; error = null },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = MaterialTheme.typography.bodyMedium,
                            minLines = 8,
                            maxLines = 16
                        )
                        TextButton(onClick = { prompt = Prompts.SISTEMA_PREDETERMINADO }) {
                            Text("Restaurar")
                        }
                    }

                    Seccion("Modelo", Icons.Filled.Memory) {
                        Text(
                            text = (config.rutaModelo?.let { File(it).name } ?: "Sin modelo") +
                                when (estadoModelo) {
                                    is MotorGemma.Estado.Listo -> " · ${estadoModelo.backend}"
                                    is MotorGemma.Estado.Cargando -> " · cargando…"
                                    is MotorGemma.Estado.Error -> " · error"
                                    MotorGemma.Estado.SinModelo -> ""
                                },
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (estadoModelo is MotorGemma.Estado.Error) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurface
                        )
                        if (progresoCopia != null) {
                            LinearProgressIndicator(
                                progress = { progresoCopia },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                "Copiando… ${(progresoCopia * 100).toInt()} %",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { selector.launch(arrayOf("*/*")) },
                                enabled = progresoCopia == null
                            ) {
                                Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Seleccionar .litertlm")
                            }
                            Spacer(Modifier.weight(1f))
                            Text("GPU", style = MaterialTheme.typography.bodyLarge)
                            Spacer(Modifier.width(12.dp))
                            Switch(checked = usarGpu, onCheckedChange = { usarGpu = it })
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = error.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onCerrar) { Text("Cancelar") }
                    Button(onClick = { construir()?.let(onGuardar) }) { Text("Guardar") }
                }
            }
        }
    }
}

@Composable
private fun Seccion(titulo: String, icono: ImageVector, contenido: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        contenido()
    }
}

// Teclado Ascii: el teclado decimal de Samsung no siempre tiene el signo "-"
@Composable
private fun CampoNumero(etiqueta: String, valor: String, modifier: Modifier, onCambio: (String) -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
        modifier = modifier
    )
}

private fun numeroATexto(valor: Float): String =
    if (valor % 1f == 0f) valor.toLong().toString() else String.format(Locale.US, "%s", valor)

private fun textoANumero(texto: String?): Float? =
    texto?.trim()?.replace(",", "")?.toFloatOrNull()
```

### `ui/theme/Color.kt`

```kotlin
package com.example.proyecto_parcial2.ui.theme

import androidx.compose.ui.graphics.Color

// Marca (turquesa del Tacómetro original, un poco más sobrio)
val Turquesa = Color(0xFF14B8A6)
val TurquesaClaro = Color(0xFF2DD4BF)
val TurquesaOscuro = Color(0xFF0F766E)

// Botón rojo de "Aceptar decisión" de la figura 2
val RojoAceptar = Color(0xFFD32F2F)

// Estado de cada sensor
val VerdeEstado = Color(0xFF22C55E)
val AmbarEstado = Color(0xFFF59E0B)
val RojoEstado = Color(0xFFEF4444)
val RojoIntenso = Color(0xFFB91C1C)

// Color propio de cada sensor (iconos y gráficas)
val ColorRpm = Color(0xFF38BDF8)
val ColorVoltaje = Color(0xFFEAB308)
val ColorTemperatura = Color(0xFFF97316)
val ColorMagnetico = Color(0xFFA78BFA)
```

### `ui/theme/Theme.kt`

```kotlin
package com.example.proyecto_parcial2.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val EsquemaOscuro = darkColorScheme(
    primary = TurquesaClaro,
    onPrimary = Color(0xFF00201C),
    primaryContainer = Color(0xFF134E4A),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF334155),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFFFBBF24),
    tertiaryContainer = Color(0xFF453309),
    onTertiaryContainer = Color(0xFFFDE68A),
    background = Color(0xFF0B1120),
    onBackground = Color(0xFFE2E8F0),
    surface = Color(0xFF0B1120),
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF070C18),
    surfaceContainerLow = Color(0xFF0F172A),
    surfaceContainer = Color(0xFF131C2E),
    surfaceContainerHigh = Color(0xFF1A2438),
    surfaceContainerHighest = Color(0xFF223047),
    outline = Color(0xFF475569),
    outlineVariant = Color(0xFF263244),
    error = Color(0xFFF87171),
    errorContainer = Color(0xFF5B1A1A),
    onErrorContainer = Color(0xFFFECACA)
)

private val EsquemaClaro = lightColorScheme(
    primary = TurquesaOscuro,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF042F2E),
    secondary = Color(0xFF475569),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = Color(0xFF0F172A),
    tertiary = Color(0xFFB45309),
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF451A03),
    background = Color(0xFFF1F5F9),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFF1F5F9),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF1F5F9),
    surfaceContainerHighest = Color(0xFFE2E8F0),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFFCBD5E1),
    error = Color(0xFFDC2626),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

@Composable
fun ProyectoParcial2Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) EsquemaOscuro else EsquemaClaro,
        content = content
    )
}
```

---

## Anexo C. Configuración de Gradle y Manifest

### `gradle/libs.versions.toml`

```toml
[versions]
agp = "9.4.1"
coreKtx = "1.19.1"
junit = "4.13.2"
junitVersion = "1.3.0"
espressoCore = "3.7.0"
lifecycle = "2.11.0"
activityCompose = "1.13.0"
# LiteRT-LM 0.18.0 está compilado con Kotlin 2.4 -> el proyecto necesita Kotlin 2.4.x
kotlin = "2.4.0"
composeBom = "2026.02.01"
materialIconsExtended = "1.7.8"
litertlm = "0.18.0"
javaWebsocket = "1.5.3"

[libraries]
androidx-core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "coreKtx" }
junit = { group = "junit", name = "junit", version.ref = "junit" }
androidx-junit = { group = "androidx.test.ext", name = "junit", version.ref = "junitVersion" }
androidx-espresso-core = { group = "androidx.test.espresso", name = "espresso-core", version.ref = "espressoCore" }
androidx-lifecycle-runtime-ktx = { group = "androidx.lifecycle", name = "lifecycle-runtime-ktx", version.ref = "lifecycle" }
androidx-lifecycle-runtime-compose = { group = "androidx.lifecycle", name = "lifecycle-runtime-compose", version.ref = "lifecycle" }
androidx-lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycle" }
androidx-activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }
androidx-compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
androidx-compose-ui = { group = "androidx.compose.ui", name = "ui" }
androidx-compose-ui-graphics = { group = "androidx.compose.ui", name = "ui-graphics" }
androidx-compose-ui-tooling = { group = "androidx.compose.ui", name = "ui-tooling" }
androidx-compose-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
androidx-compose-ui-test-manifest = { group = "androidx.compose.ui", name = "ui-test-manifest" }
androidx-compose-ui-test-junit4 = { group = "androidx.compose.ui", name = "ui-test-junit4" }
androidx-compose-material3 = { group = "androidx.compose.material3", name = "material3" }
androidx-compose-material-icons-extended = { group = "androidx.compose.material", name = "material-icons-extended", version.ref = "materialIconsExtended" }
litertlm-android = { group = "com.google.ai.edge.litertlm", name = "litertlm-android", version.ref = "litertlm" }
java-websocket = { group = "org.java-websocket", name = "Java-WebSocket", version.ref = "javaWebsocket" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
```

### `build.gradle.kts`

```kotlin
// Top-level build file where you can add configuration options common to all sub-projects/modules.

// AGP 9 trae Kotlin integrado (KGP 2.2.10). LiteRT-LM necesita Kotlin 2.4,
// así que se sube el Kotlin Gradle Plugin aquí. Debe coincidir con "kotlin" en libs.versions.toml.
buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.0")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
```

### `app/build.gradle.kts`

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.proyecto_parcial2"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.proyecto_parcial2"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)

    // ViewModel + StateFlow en Compose
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Gemma 4 en el dispositivo (LiteRT-LM)
    implementation(libs.litertlm.android)

    // WebSocket con el ESP32 (el mismo cliente de la app Tacometro)
    implementation(libs.java.websocket)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
```

### `app/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <!-- WebSocket con el ESP32 -->
    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <uses-permission android:name="android.permission.ACCESS_WIFI_STATE" />

    <application
        android:allowBackup="true"
        android:dataExtractionRules="@xml/data_extraction_rules"
        android:fullBackupContent="@xml/backup_rules"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:usesCleartextTraffic="true"
        android:theme="@style/Theme.Proyecto_Parcial2"
        tools:targetApi="31">

        <!-- Necesarias para que LiteRT-LM use la GPU (OpenCL) -->
        <uses-native-library
            android:name="libvndksupport.so"
            android:required="false" />
        <uses-native-library
            android:name="libOpenCL.so"
            android:required="false" />

        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:label="@string/app_name"
            android:theme="@style/Theme.Proyecto_Parcial2"
            android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />

                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>

</manifest>
```

### `app/src/main/res/values/strings.xml`

```xml
<resources>
    <string name="app_name">Proyecto_Parcial2</string>
</resources>
```

### `app/src/main/res/values/themes.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.Proyecto_Parcial2" parent="android:Theme.Material.Light.NoActionBar" />
</resources>
```
