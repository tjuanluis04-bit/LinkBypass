# LinkBypass

App Android (Kotlin) que resuelve enlaces con redirecciones intermedias y
te devuelve la **URL final real**, siguiendo la cadena de redirecciones HTTP
(301/302/303/307/308) hasta el destino definitivo.

## Qué hace
- Pegas un enlace (o se lo mandas desde el menú "Compartir" de cualquier app).
- La app hace la petición HTTP y sigue automáticamente todas las
  redirecciones hasta la URL final.
- Te muestra el enlace final, los "saltos" intermedios, y botones para
  abrirlo, copiarlo o compartirlo.

**Limitación importante:** esto resuelve redirecciones HTTP estándar del
servidor. No está pensado para saltar páginas que exigen esperar un
temporizador, resolver un captcha o hacer clic manualmente en el propio
sitio (algunos acortadores "monetizados" usan JavaScript propio para eso,
y ese comportamiento cambia constantemente sitio por sitio).

## Cómo compilar el APK (GitHub Actions)

1. Sube este proyecto a un repositorio de GitHub (puedes descomprimir el
   zip y hacer `git init`, `git add .`, `git commit`, `git push`).
2. Ve a la pestaña **Actions** del repo. El workflow `Build APK` se
   ejecuta automáticamente al hacer push a `main`/`master`, o puedes
   lanzarlo manualmente con el botón **Run workflow**.
3. Cuando termine (unos minutos), entra en el resumen de la ejecución y
   descarga el artefacto **LinkBypass-debug-apk** en la sección
   "Artifacts". Ahí está tu `app-debug.apk`.
4. Instala el APK en tu teléfono (activa "Instalar apps de origen
   desconocido" si Android te lo pide).

## Compilar en local (opcional)

Si tienes Android Studio, simplemente abre la carpeta del proyecto y
pulsa "Run". El proyecto no incluye el Gradle Wrapper binario (`gradlew`),
así que Android Studio generará la configuración de Gradle necesaria al
importarlo, o puedes ejecutar `gradle wrapper` tú mismo si tienes Gradle
instalado.

## Estructura del proyecto

```
LinkBypass/
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/bypasslink/app/
│       │   ├── MainActivity.kt
│       │   └── UrlResolver.kt
│       └── res/...
├── build.gradle
├── settings.gradle
├── gradle.properties
└── .github/workflows/build.yml
```
