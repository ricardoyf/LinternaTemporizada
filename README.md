# LinternaTemporizada v2

Aplicación Android mínima para encender la linterna con una cuenta atrás y apagarla automáticamente.

## Funciones

- Al abrir la app, enciende la linterna e inicia automáticamente una cuenta atrás de 15 minutos.
- Los botones `−` y `+` cambian y aplican la duración en pasos de 5 minutos.
- Incluye accesos directos para 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55, 60, 90, 120, 180 y 240 minutos.
- Los accesos directos aplican inmediatamente la nueva duración.
- Muestra el tiempo restante en pantalla.
- Permite reiniciar el tiempo seleccionado o apagar manualmente.
- Mantiene la cuenta atrás con la pantalla apagada o la app en segundo plano.
- Muestra una notificación persistente con acción `Apagar`.
- Apaga la linterna al terminar el tiempo.

## Identidad Android

- Paquete: `com.ricardo.linternatemporizada`
- Version code: `2`
- Version name: `2.0`
- Android mínimo: API 26
- Target: API 34

## Compilar

```bash
export ANDROID_SDK_ROOT=/ruta/al/Android/Sdk
./build.sh
```

El APK se genera en `build/LinternaTemporizada-v2.apk`.
