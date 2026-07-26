# Estado del proyecto

- Objetivo: APK v2 que arranque automáticamente con 15 minutos, permita ajustar de 5 en 5 y ofrezca 16 tiempos prefijados.
- Estado: V2 compilada, empaquetada y verificada estáticamente; no había un móvil conectado para probar físicamente el flash.
- Criterios de cierre:
  - `versionCode 2` / `versionName 2.0`;
  - inicio automático de 15 minutos si no existe un temporizador activo;
  - controles `−/+` de 5 minutos;
  - botones 5–60, 90, 120, 180 y 240;
  - aplicación inmediata de cualquier duración;
  - APK firmado, alineado y verificable;
  - ZIP de entrega con un único APK.
- Verificación completada:
  - paquete `com.ricardo.linternatemporizada`;
  - `versionCode 2` / `versionName 2.0`;
  - SDK mínimo 26 / objetivo 34;
  - firma APK v2/v3 válida;
  - alineación ZIP correcta;
  - APK y ZIP de entrega recompilados;
  - SHA-256 APK: `a02225ab0494c99a52b64db603482e9070db9770e62d57be3e9b39eb9a6d8f73`.
