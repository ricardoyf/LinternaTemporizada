# Estado del proyecto

- Objetivo: APK v1 que encienda la linterna, solicite minutos, muestre cuenta atrás y apague automáticamente.
- Estado: APK v1 compilado y auditado estáticamente; no había un móvil conectado para una prueba física del flash.
- Criterios de cierre:
  - paquete y versión correctos;
  - APK firmado y verificable;
  - permiso de cámara solicitado en ejecución;
  - temporizador activo en segundo plano;
  - apagado manual y automático;
  - ZIP de entrega validado.
- Verificación completada:
  - paquete `com.ricardo.linternatemporizada`;
  - `versionCode 1` / `versionName 1.0`;
  - SDK mínimo 26 / objetivo 34;
  - firma APK v2/v3 válida;
  - alineación ZIP correcta;
  - servicio de primer plano tipo cámara, cuenta atrás y bloqueo parcial de CPU incluidos;
  - SHA-256 APK: `c337586215c1e3ebab7fad7b3aef950bd6b72c23e572e0d32ee195b0cd71f15c`.
