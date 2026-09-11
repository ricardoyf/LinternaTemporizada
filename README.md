<!-- app-release:start -->
[**Descargar APK v5.0**](https://github.com/ricardoyf/LinternaTemporizada/releases/download/v5.0/LinternaTemporizada-v5.0.apk) · [SHA-256](https://github.com/ricardoyf/LinternaTemporizada/releases/download/v5.0/LinternaTemporizada-v5.0.apk.sha256)

`e87cf33ed5f2b4d2959651045fd932839853582b20eb13350e60b56947cb14e0`
<!-- app-release:end -->

# LinternaTemporizada v5

Aplicación Android mínima para encender la linterna con una cuenta atrás y apagarla automáticamente.

## Funciones

- Al abrir la app, enciende la linterna e inicia automáticamente una cuenta atrás de 15 minutos.
- Los botones `−` y `+` cambian y aplican la duración en pasos de 1 minuto.
- Incluye accesos directos para 1, 2, 3, 4, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55, 60, 90, 120, 180 y 240 minutos.
- Los accesos directos aplican inmediatamente la nueva duración.
- Deslizador `Encender al terminar`: apaga la linterna, mantiene una cuenta atrás apagada y, al llegar a cero, enciende la linterna durante 15 minutos como en el arranque normal.
- Mientras `Encender al terminar` está activo, cualquier preset o ajuste `+`/`−` reinicia esa cuenta atrás sin encender la luz.
- Muestra el tiempo restante en pantalla.
- Permite reiniciar el tiempo seleccionado o apagar manualmente.
- Mantiene la cuenta atrás con la pantalla apagada o la app en segundo plano.
- Muestra una notificación persistente con acción `Apagar`.
- Apaga la linterna al terminar el tiempo.

## Identidad Android

- Paquete: `com.ricardo.linternatemporizada`
- Version code: `5`
- Version name: `5.0`
- Android mínimo: API 26
- Target: API 34

## Compilar

```bash
export ANDROID_SDK_ROOT=/ruta/al/Android/Sdk
./build.sh
```

El APK se genera en `build/LinternaTemporizada-v5.apk`.
