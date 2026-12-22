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
