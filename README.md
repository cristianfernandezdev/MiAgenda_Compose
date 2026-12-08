# MiAgenda 2.0

[![CI MiAgenda](https://github.com/cristianfernandezdev/MiAgenda_Compose/actions/workflows/ci.yml/badge.svg)](https://github.com/cristianfernandezdev/MiAgenda_Compose/actions/workflows/ci.yml)

Proyecto de agenda de contactos en Android conectado a una API REST (PHP 8 + Apache + MariaDB), migrado poco a poco de Views (XML) a Jetpack Compose en la rama `feature/compose`.

## Cómo está montada la app (parte de datos)

Para la persistencia elegí la **Pista B (API REST)** con Apache y MariaDB en local, porque se parece más a cómo trabajan las apps reales contra un servidor que a una base de datos metida dentro del móvil.

Las pantallas no saben nada ni de red ni de SQL: todo pasa por la interfaz `AgendaRepository` y su implementación `ApiAgendaRepository` (usando `RepositoryProvider`). Las peticiones HTTP con `HttpURLConnection` van en segundo plano con `Executors.newSingleThreadExecutor()` y vuelven al hilo principal con un `Handler`. La parte de ajustes (orden por defecto y confirmación al borrar) se guarda aparte en local con `SharedPreferences`.

Al principio me dio guerra la conexión desde el emulador porque `10.0.2.2` me fallaba con la red virtual, así que tiré por la IP de la máquina en `ApiConfig.kt` habilitando tráfico HTTP en `network_security_config.xml`. También añadí un contador de generación en las búsquedas para descartar respuestas viejas si buscas varias veces seguidas.

Si la llevara a producción habría que cambiar varias cosas de seguridad que aquí están simplificadas para clase: quitar la `x-api-key` fija del código (y usar login/tokens), pasar de HTTP a HTTPS, usar un usuario de MariaDB con permisos limitados en vez de `root`, y meter caché local con Room o paginación.

---

## Migración a Compose

He ido pasando la interfaz de Views a Jetpack Compose pantalla a pantalla en la rama `feature/compose`, sin tocar `AgendaRepository`, `ApiAgendaRepository` ni el modelo `Contacto`.

### Antes y después

| Pantalla | Antes (Views / XML) | Después (Jetpack Compose) |
| --- | --- | --- |
| Lista de contactos | ![Lista Views](capturas/01_pantalla_principal.png) | ![Lista Compose](capturas/06_lista_compose.png) |
| Detalle de contacto | ![Detalle Views](capturas/03_detalle_contacto.png) | ![Detalle Compose](capturas/07_detalle_compose.png) |

*(Las capturas de Compose están sacadas directamente de `ContactosScreen` y `DetalleContactoScreen` en el emulador `Medium_Phone` con Android 17.)*

### Qué código y archivos he quitado

- `ContactoAdapter.kt` (95 líneas) e `item_contacto.xml` (9 líneas): borrados al sustituir el `RecyclerView` por `LazyColumn` y `ContactoItem`.
- `activity_contacto_detalle.xml` (1 línea minificada, 2621 bytes) y su `ViewBinding`: borrados al pasar `ContactoDetalleActivity` entero a `DetalleContactoScreen`.
- En `activity_main.xml` quité el `RecyclerView`, el `ProgressBar`, el panel de error, el texto vacío, el contador antiguo y el primer `composeHeader` para dejar un único `ComposeView` (`composeList`) con la lista y sus estados.
- Después de pasar `./gradlew lintDebug`, borré también los recursos que quedaron colgados: `res/drawable/card.xml`, `res/menu/contact_menu.xml`, el color `gold`, 24 strings sin uso en `res/values/strings.xml` y la dependencia de `recyclerview`.

### Decisiones que tomé durante la migración

1. **Añadir ViewModels (`ContactosViewModel` y `DetalleContactoViewModel`) con `StateFlow`**  
   Mi proyecto venía de la entrega anterior con las `Activities` llamando directamente a `AgendaRepository` por callbacks. En vez de meter lógica de red en los composables, envolví esas llamadas en dos `ViewModel` sin tocar el repositorio. En `ContactosRoute` recojo el estado con `collectAsStateWithLifecycle()` en lugar de `collectAsState()` para que deje de escuchar cuando la pantalla pasa a segundo plano y no gaste recursos. Así `ContactosScreen` queda totalmente desacoplada y fácil de probar.

2. **Meter la cabecera en la `LazyColumn` con `key` y configurar `ViewCompositionStrategy`**  
   En el paso 3 probé la interoperabilidad poniendo `CabeceraAgenda` con un `ComposeView` encima del `RecyclerView`. Al migrar toda la lista en el paso 5 decidí meter `CabeceraAgenda` como el primer `item` dentro de la `LazyColumn`, así hace scroll con los contactos y no quita sitio en pantallas pequeñas. En `items(...)` puse `key = { it.id }` para que Compose no pierda el scroll ni mezcle filas al filtrar o borrar. Además añadí `ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed` al `ComposeView` para que la composición se destruya junto con la vista (fundamental si se usa en un `Fragment` y buena práctica también en `Activity`).

3. **Detalle editable con `rememberSaveable(contacto.id)` y ajustes para TalkBack**  
   En `DetalleContactoScreen` guardé lo que escribe el usuario con `rememberSaveable(contacto.id)` en vez de `remember` normal para que no se pierda nada si giras el móvil a mitad de una edición (y se reinicie si abres otro contacto distinto). Para accesibilidad, oculté el círculo con la inicial del avatar usando `clearAndSetSemantics {}` porque es solo decorativo, agrupé toda la fila de `ContactoItem` con `semantics(mergeDescendants = true)` para que TalkBack lea nombre, teléfono, categoría y correo de una sola vez, y marqué la cabecera con `heading()`.

### Cómo se pasan los tests de UI en Compose

En `MiAgenda/app/src/androidTest/java/com/example/miagenda/ContactosScreenTest.kt` hay tres pruebas (`conContactos_muestraNombres`, `listaVacia_muestraMensaje` y `clicEnContacto_invocaCallback`). Se pueden lanzar así:

- Desde **Android Studio**: clic derecho en `ContactosScreenTest` y **Run 'ContactosScreenTest'** (con un móvil o emulador conectado).
- Desde la terminal (dentro de `MiAgenda/`):
  ```bash
  ./gradlew connectedDebugAndroidTest
  ```

No se pueden lanzar tal cual en un servidor de CI sin emulador porque están en `androidTest` y usan `createComposeRule()`, que necesita un entorno Android real (ventana, sistema de entrada y renderizado) para dibujar los composables y simular el toque.

---

## Integración continua

Para la segunda práctica monté la integración continua con GitHub Actions. El workflow está en `.github/workflows/ci.yml` y salta con cada push y con cada Pull Request a `main`. Tiene dos trabajos que van en paralelo:

- **App Android:** construye una imagen Docker con el JDK y el SDK de Android (`docker/android/Dockerfile`) y dentro de ella lanza `./gradlew testDebugUnitTest assembleDebug`. Si todo va bien, el APK y el informe de los tests se quedan descargables en la pestaña Actions.
- **API:** levanta MariaDB y la API en PHP con `docker-compose.yml` y les pasa el script `backend/tests/api_test.sh`, que hace peticiones de verdad con curl.

Lo hice con Docker para que el CI no dependa de lo que tenga instalado la máquina de GitHub ni la mía: el mismo `docker compose` que uso en local es el que se ejecuta en Actions. Para que la API funcionara dentro del contenedor tuve que cambiar `config.php` para que lea la conexión de variables de entorno, pero si no las encuentra usa los datos de XAMPP de siempre, así que en clase sigue funcionando igual.

### Tests de crear y eliminar un contacto

Los he hecho en dos sitios, porque cada uno prueba una cosa distinta:

En la app, `CrearContactoTest` y `EliminarContactoTest` (en `app/src/test`) prueban los ViewModels con un repositorio falso en memoria (`AgendaEnMemoria`) que se porta como la API: al crear le pone un id al contacto y si borras uno que no existe da error. Así compruebo que al crear un contacto se manda con el id vacío y luego sale en la lista, que al borrarlo desaparece, que no se borra dos veces si pulsas rápido y que si el servidor falla se enseña el mensaje y no se pierde nada. Estos no necesitan emulador, por eso entran en el CI.

En la API, el script crea un contacto y comprueba que devuelve 201 con un UUID y que luego se puede leer y buscar, que con un teléfono mal puesto da 400 y no guarda nada, y que al borrarlo da 204 y después ya no existe (404). También mira que sin la `x-api-key` responda 401.

### Probarlo en local

Solo hace falta Docker:

```bash
# API + sus tests
docker compose up -d --build --wait db api
docker compose run --rm api-tests
docker compose down -v

# App: tests unitarios y APK
docker build -t miagenda-android docker/android
docker run --rm -v "$PWD/MiAgenda:/proyecto" miagenda-android ./gradlew testDebugUnitTest assembleDebug
```

Mientras está levantado, la API responde en `http://localhost:8080/miagenda-api/index.php`, que es la misma ruta que usa la app.

Los tests de UI de Compose (`ContactosScreenTest`) los he dejado fuera del CI porque necesitan un emulador, como explico más arriba.
