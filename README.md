# Tu Cosecha

*Cada semana, de la huerta a tu mesa*

Aplicación móvil Android que conecta a un huerto de Talavera de la Reina con sus suscriptores. Cada usuario elige un plan (Básico, Familiar o Premium) y, cada semana, crea su cesta eligiendo entre los productos que el huerto tiene listos para cosechar. La cesta se entrega a domicilio o se recoge en el huerto, y el usuario puede seguir el estado de su pedido. El hortelano gestiona todo desde un panel dentro de la propia aplicación.

Proyecto Intermodular (PIMD) de 2.º de Desarrollo de Aplicaciones Multiplataforma · IES Ribera del Tajo · Curso 2026-2027.

<!-- Añadir aquí 3 o 4 capturas: Mi Cesta, Productos, Mis pedidos y panel del hortelano -->

## Funcionalidades

**Para el suscriptor**

- Registro, inicio de sesión y recuperación de contraseña.
- Modo invitado para conocer la aplicación sin cuenta.
- Catálogo de 22 cultivos con fase y progreso en tiempo real, filtros y ordenación.
- Noticias del huerto con fotografías reales.
- Tres planes de suscripción con pago simulado.
- Cesta semanal: elige productos según su plan, revisa su lista y confirma el pedido con entrega a domicilio o recogida en el huerto (con indicaciones en Google Maps).
- Mis pedidos con seguimiento por estados, solicitud de cancelación e historial guardado en local con Room (consultable sin conexión).
- Chat en tiempo real con el hortelano.
- Recetas con inteligencia artificial (Gemini) a partir de los productos de un pedido.
- Notificaciones locales de novedades y cambios de estado del pedido.

**Para el hortelano (rol administrador)**

- Publicar y eliminar noticias con foto de cámara o galería.
- Editar fase, progreso y fecha estimada de los cultivos.
- Publicar la cosecha semanal indicando cantidades por plan y productos escasos.
- Gestionar los pedidos de la semana: total a preparar, cambios de estado y respuesta a las solicitudes de cancelación.
- Atender los chats de los suscriptores.
- Consultar las suscripciones activas y los ingresos mensuales.

## Tecnologías

| Tecnología | Uso |
|---|---|
| Java 11 y Android Studio | Desarrollo de la aplicación |
| Android (minSdk 26, compileSdk 37) | Plataforma |
| Firebase Authentication | Registro e inicio de sesión |
| Cloud Firestore | Datos compartidos en tiempo real |
| Room (sobre SQLite) | Historial local de pedidos |
| WorkManager | Tareas periódicas y notificaciones locales |
| Firebase AI Logic (Gemini) y App Check | Recetas con inteligencia artificial |
| Material Components 3 y Poppins | Interfaz |
| JUnit 4 | Pruebas unitarias |

## Estructura del proyecto

```
app/src/main/java/com/danielcarpio/tucosecha/
├── (Activities)     Login, Registro, Main, Chat, pedidos, panel del hortelano...
├── adapter/         Adaptadores de los RecyclerView
├── db/              Room: base de datos, entidades y DAO del historial local
├── model/           Usuario, Plan, Cultivo, Noticia, Cosecha, Pedido, Mensaje...
├── ui/fragments/    Mi Cesta, Productos, Noticias, Mi Zona y hojas inferiores
└── util/            EstadoPedido, Formato, Mensajes, caché de imágenes, workers...
```

La aplicación sigue el patrón Modelo-Vista-Controlador.

## Instalar la aplicación (APK)

1. Descarga el archivo `app-debug.apk` [indicar dónde: sección Releases de GitHub o carpeta del proyecto].
2. Cópialo a un móvil con Android 8.0 o superior.
3. Ábrelo y, si el móvil lo pide, permite la instalación desde esta fuente.
4. Abre Tu Cosecha. Puedes entrar con «Entra para conocernos» sin crear cuenta.

## Ejecutar el proyecto desde el código

1. Clona el repositorio y ábrelo con Android Studio.
2. Comprueba que `app/google-services.json` pertenece a tu proyecto de Firebase (ver más abajo).
3. Sincroniza Gradle y ejecuta la aplicación en un emulador o en un móvil.

Desde la línea de comandos:

```
./gradlew assembleDebug          # genera el APK de depuración
./gradlew testDebugUnitTest      # ejecuta las pruebas unitarias
```

En Windows, usa `gradlew.bat` en lugar de `./gradlew`.

## Configurar Firebase

1. Crea un proyecto en la [consola de Firebase](https://console.firebase.google.com) y añade una app Android con el paquete `com.danielcarpio.tucosecha`.
2. Descarga `google-services.json` y colócalo en la carpeta `app/`.
3. **Authentication:** activa el método *Correo electrónico y contraseña*.
4. **Cloud Firestore:** crea la base de datos y publica las reglas del archivo [`firestore.rules`](firestore.rules).
5. **Rol de administrador:** registra un usuario desde la aplicación y, en la consola de Firestore, cambia el campo `rol` de su documento en `usuarios` de `suscriptor` a `administrador`.
6. **Recetas con IA:** en *AI Logic*, habilita la API de Gemini para desarrolladores. En compilaciones de depuración se usa el proveedor de depuración de App Check; para probar en otros dispositivos hay que registrar su token de depuración o desactivar la exigencia de App Check para AI Logic en la consola.

## Datos de ejemplo

El proyecto incluye datos de ejemplo (22 cultivos con imagen, tres planes, noticias y una cosecha) en la clase `util/DatosEjemplo.java`. [Indicar cómo cargarlos: por ejemplo, desde qué pantalla o desde la consola de Firebase.]

## Pruebas

- **Unitarias:** `FormatoTest` y `EstadoPedidoTest` (14 pruebas con JUnit 4).
- **Funcionales:** tabla de casos de prueba en la memoria del proyecto (apartado 9).

## Limitaciones conocidas

- El pago de las suscripciones es simulado.
- Las notificaciones son locales y se comprueban en segundo plano cada 15 minutos aproximadamente; no son notificaciones push en tiempo real.
- No se envía correo automático al hortelano (requeriría un servicio de envío en la nube).
- Reparto limitado a Talavera de la Reina.

## Autor

Daniel Carpio Uzquiano · Proyecto Intermodular, 2.º DAM · IES Ribera del Tajo.
Docentes: Iván Jiménez y Sara Galvez.
