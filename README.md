# Homiboard

Teclado para Android pensado para HyperOS 4: aspecto de cristal como el del sistema, ligero y sin conexión.

> En desarrollo. Todavía no hay versiones para descargar.

## Objetivos

- Panel de cristal inspirado en HyperOS 4: desenfoque del sistema con tinte, brillo y borde de luz. Color sólido cuando el sistema desactiva el desenfoque.
- Español e inglés a la vez, con autocorrección y aprendizaje en el dispositivo.
- Escritura por deslizamiento con un motor abierto, sin bibliotecas propietarias.
- Dictado con el reconocedor del sistema.
- Sin permiso de Internet, sin icono en el cajón de apps y sin servicios en segundo plano.

## Compilar

Requiere JDK 21, Android SDK 37 y NDK 28.0.13004108.

```
./gradlew :app:assembleDebugNoMinify
```

## Origen y licencia

Homiboard es un fork de [HeliBoard](https://github.com/HeliBorg/HeliBoard), basado a su vez en OpenBoard y en el teclado de AOSP. No está afiliado a esos proyectos ni a Xiaomi: los problemas de Homiboard deben comunicarse aquí, no a HeliBoard.

Se distribuye bajo [GPL-3.0](LICENSE). Las partes procedentes de AOSP conservan [Apache-2.0](LICENSE-Apache-2.0), y los iconos indicados por HeliBoard, [CC BY-SA 4.0](LICENSE-CC-BY-SA-4.0).

Icono provisional de HeliBoard, obra de [Fabian OvrWrt](https://github.com/FabianOvrWrt) con contribuciones de [The Eclectic Dyslexic](https://github.com/the-eclectic-dyslexic).
