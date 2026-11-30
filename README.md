# Floating Sidebar

Barra lateral flotante para Android que permite abrir tus apps favoritas desde cualquier pantalla.
Hecha con Kotlin, Jetpack Compose y Material 3.

## Funciones

- Barra flotante sobre otras apps, en el borde izquierdo o derecho
- Arrastrar para moverla; se pega al borde más cercano
- Favoritas, buscador de apps, lista completa y apps recientes
- Ocultación automática y herramientas rápidas
- Tema claro/oscuro/sistema, color de acento, transparencia, tamaño de iconos y esquinas
- Asistente de configuración en el primer arranque
- Servicio en primer plano para mantener la barra activa

## Requisitos

- Android Studio Ladybug (2024.2) o superior
- JDK 17
- Android 8.0 (API 26) o superior

## Clonar y abrir

```bash
git clone https://github.com/TU_USUARIO/FloatingSidebar.git
cd FloatingSidebar
```

Abre la carpeta en Android Studio y espera a que Gradle sincronice.

Si falta el wrapper de Gradle (`gradlew`), genéralo una vez:

```bash
gradle wrapper --gradle-version 8.9
```

## Compilar

```bash
./gradlew assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/`. Para instalarlo en un dispositivo conectado:

```bash
./gradlew installDebug
```

## Versiones

| Componente | Versión |
|---|---|
| Android Gradle Plugin | 8.7.3 |
| Gradle | 8.9 |
| Kotlin | 2.0.21 |
| Compose BOM | 2024.12.01 |
| compileSdk / targetSdk | 35 |
| minSdk | 26 |

La versión de la app se define en `gradle.properties` (`APP_VERSION_NAME`, `APP_VERSION_CODE`).

## Permisos

| Permiso | Para qué | Obligatorio |
|---|---|---|
| Mostrar sobre otras apps | Dibujar la barra | Sí |
| Notificaciones | Aviso del servicio en primer plano | No |
| Acceso de uso | Apps recientes reales del sistema | No |
| Excluir de optimización de batería | Evitar que el sistema cierre la barra | No |

La app solo ve las apps con icono de lanzador y no usa `QUERY_ALL_PACKAGES`.

## Limitaciones conocidas

- El modo "ventana" solo funciona en dispositivos con ventanas libres; en el resto, las apps se abren normalmente.
- Sin "Acceso de uso", los recientes son solo las apps abiertas desde la barra.
- Algunos fabricantes cierran servicios en segundo plano de forma agresiva; excluir la app de la optimización de batería ayuda.
- El efecto glassmorphism es translúcido; Android no permite desenfocar el contenido de otras apps desde un overlay.

## Integración continua

`.github/workflows/build.yml` compila el APK debug en cada push y pull request y lo sube como artefacto.
Al empujar un tag `v*` (por ejemplo `v1.0.0`) crea además un release con el APK.

El APK debug es instalable. Para publicar en Google Play necesitas firmar una build release con tu propio keystore.

## Estructura

```
app/src/main/java/com/floating/sidebar/
├── data/          Ajustes (DataStore), repositorio de apps y recientes
├── launcher/      Lanzamiento de apps
├── service/       Servicio en primer plano y ventana overlay
├── ui/            Tema, componentes, pantallas y UI de la barra
└── utils/         Permisos
```
