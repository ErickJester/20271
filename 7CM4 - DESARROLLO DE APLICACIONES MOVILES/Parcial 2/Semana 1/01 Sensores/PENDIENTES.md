# Pendientes de la actividad Sensores

Estado al 13/10/2026. El reporte `VanesaRodriguezVerdin_Sensores_7CM4` (PDF y DOCX) ya usa capturas del teléfono real (Samsung SM-S948B, Android 17).

## Falta repetir
- **Campo magnético en Java con contraste.** Las dos capturas actuales marcan casi lo mismo (29.37 µT y 29.17 µT) porque el objeto metálico no tenía un campo fuerte. Repetir con un imán más fuerte pegado a la parte trasera del teléfono, cerca de la cámara, para que el módulo suba por encima de 60 µT. Cuando salga, reemplazar las capturas 9 y 10 del reporte y ajustar el párrafo «Campo magnético».
- **Acelerómetro en vertical.** La primera captura salió con el teléfono inclinado (Z = 8.43), no vertical (Y cerca de 9.8). Es opcional repetirla.
- **Acelerómetro y campo magnético en Kotlin con movimiento.** Solo hay capturas en reposo. Es opcional.

## Cosas del teléfono que hay que revisar
- «No molestar» quedó activado en **silencio total** (también silencia alarmas). Hay que apagarlo a mano desde el panel rápido o en Ajustes > Notificaciones > No molestar.
- La app `Sensores` quedó instalada. Se puede desinstalar cuando ya no se use.

## Cómo repetir
Conectar el teléfono (depuración por USB activada), y tomar las capturas con los scripts de `scratchpad/senreal` (acel.py, mag.py, kt.py).
