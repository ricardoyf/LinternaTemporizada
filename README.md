# LinternaTemporizada v1

Aplicación Android mínima para encender la linterna durante un número de minutos y apagarla automáticamente al finalizar la cuenta atrás.

## Funciones

- Solicita una duración entre 1 y 1440 minutos.
- Enciende la linterna tras conceder el permiso de cámara.
- Muestra el tiempo restante en pantalla.
- Permite apagar manualmente en cualquier momento.
- Mantiene la cuenta atrás con la pantalla apagada o la app en segundo plano.
- Muestra una notificación persistente con acción `Apagar`.
- Apaga la linterna al terminar el tiempo.

## Identidad Android

- Paquete: `com.ricardo.linternatemporizada`
- Version code: `1`
- Version name: `1.0`
- Android mínimo: API 26
- Target: API 34

## Compilar

```bash
export ANDROID_SDK_ROOT=/ruta/al/Android/Sdk
./build.sh
```

El APK se genera en `build/LinternaTemporizada-v1.apk`.

