# Nelphone

Adaptación local de [Talk to Dot](https://github.com/looizao/talk-to-dot/tree/6fbb5a3), con paquete independiente `local.nelphone`. El README original describe la versión de origen. Sus APK y sus pruebas por ADB usan otro paquete.

## Usar el panel de escritorio

Con Nelphone en primer plano, mantén pulsado **volumen arriba** hasta notar la vibración. Nelphone abre Dots y envía a AutoInput una acción que espera el control «Abrir las opciones del asistente» y pulsa «Llamar». Requiere ChatGPT en español, acceso al micrófono para ChatGPT y el servicio de Accesibilidad de AutoInput. Si cambian las etiquetas o se desactiva AutoInput, toca el teléfono en el chat. La pulsación corta regula el volumen. Tocar la esfera abre el chat sin pedir la llamada.

Gira el teléfono para usarlo en vertical u horizontal. **Fijar** mantiene la pantalla despierta mientras el panel permanece en primer plano. Vuelve a pulsarlo para recuperar el apagado normal. Los gestos del sistema permiten salir.

- **Panel**. Pulsa la esfera para abrir tu Dot en ChatGPT. Para hablar, pulsa el teléfono en el chat. La rueda de ajustes permite cambiar el icono y el apodo local. El acceso directo también está disponible al mantener pulsado el icono de Nelphone.
- **Próxima rutina**. Se calcula en el dispositivo con las tres horas de Madrid configuradas el 20 de diciembre de 2026. Si modificas los horarios en Dots, actualiza también HOURS en MainActivity.java. La tarjeta no confirma entregas. Tócala para consultar el horario.
- **Enfoque**. Toca para empezar o pausar y mantén pulsado para reiniciar con 15, 25, 45 o 60 minutos. Es una cuenta atrás visual, sin alarma. Al volver al panel se recalcula el tiempo restante.
- **Todoist y Calendario**. Abren las aplicaciones instaladas o la web. El navegador puede usar otra cuenta. Los complementos de Dot se gestionan dentro de ChatGPT.
- **Consultas**. Cada tarjeta copia una petición al portapapeles de Android y abre tu Dot. Pega el texto en el chat, revísalo y envíalo.
- **Hoy**. Es la primera pestaña al abrir Nelphone desde su icono o al encender la pantalla si Nelphone estaba delante. Respeta el bloqueo de Android. Muestra los dos widgets que hayas elegido, por ejemplo, la agenda de Google y la lista de Todoist. En vertical aparecen uno debajo del otro y en horizontal, uno al lado del otro. Pulsa una casilla y elige un widget entre los que proporciona Android. Para ver datos de una aplicación debe estar instalada y ofrecer un widget. Puedes sustituirlo o quitarlo del panel.

El botón de Dot solicita a ChatGPT abrir `https://chatgpt.com/dots`. Si la app no reconoce el enlace, selecciona Dots en ChatGPT. El panel no usa Accesibilidad, micrófono ni permisos de red.

## Compilar en este equipo

Desde esta carpeta, con Java 25 y los módulos jdk.compiler y jdk.jartool disponibles, ejecuta

```bash
ANDROID_SDK_ROOT="$(realpath ../sdk)" bash scripts/build.sh
adb install -r --no-incremental dist/nelphone.apk
```

La compilación usa SDK 36 y Build Tools 36.1.0. Conserva la clave de desarrollo local en `build/debug.keystore` para poder actualizar esta instalación. No la publiques. Para volver al escritorio anterior basta con salir del panel. Para quitar la aplicación, desinstala Nelphone desde Ajustes.
