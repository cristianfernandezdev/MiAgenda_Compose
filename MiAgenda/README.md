# Memoria de Práctica — MiAgenda 2.0 (Persistencia)

## 1. Pista elegida y justificación
Se ha implementado la **Pista B (Persistencia en red / API REST)**, adaptada a un backend local con servidor **Apache (PHP 8)** y base de datos **MariaDB**, según las pautas establecidas para el entorno de clase.

Se eligió esta pista porque reproduce la arquitectura estándar de la industria móvil (cliente ligero Android comunicándose con una API REST mediante peticiones HTTP y payload JSON), ofreciendo una experiencia formativa más cercana al desarrollo profesional.

---

## 2. Decisiones de diseño y arquitectura
* **Patrón Repository (`AgendaRepository`):** Las actividades desconocen por completo el origen de los datos (no contienen código de red ni SQL). Se comunican exclusivamente con la interfaz a través del singleton `RepositoryProvider`.
* **Organización en capas:** Código estructurado en paquetes limpios:
  * `com.example.miagenda.modelo`: Modelo de datos inmutable (`Contacto`).
  * `com.example.miagenda.datos`: Interfaz `AgendaRepository`, configuración `ApiConfig` e implementación `ApiAgendaRepository`.
  * `com.example.miagenda.ui`: Actividades (`MainActivity`, `ContactoFormActivity`, `ContactoDetalleActivity`, `AjustesActivity`) y el adaptador del `RecyclerView`.
  * `com.example.miagenda.util`: Registro del ciclo de vida (`ActividadConLogs`), preferencias (`Preferencias`) y validaciones (`Validaciones`).
* **Concurrencia limpia:** Las peticiones HTTP (`HttpURLConnection`) se ejecutan en un hilo secundario con `Executors.newSingleThreadExecutor()`. La respuesta vuelve al hilo principal de UI mediante `Handler(Looper.getMainLooper())` utilizando callbacks explícitos (`CallbackLista`, `CallbackContacto`, `CallbackSimple`).
* **Diseño de interfaz:** `ConstraintLayout` en la pantalla principal para fijar el buscador, switch, contador, lista y botón flotante inferior. `ScrollView` en formulario, detalle y ajustes para asegurar usabilidad al desplegar el teclado.
* **Separación de persistencia:** Los contactos residen en MariaDB; las opciones de configuración (orden por defecto y confirmación de borrado) se persisten en local con `SharedPreferences`.

---

## 3. Dificultades encontradas y soluciones
1. **Conectividad Emulador-Host:** En emuladores recientes, `10.0.2.2` presentaba bloqueos por la red virtual `netsim`. Se solucionó asignando la IP directa de la máquina anfitriona (`http://172.18.110.232:8080/miagenda-api/index.php`) y habilitando tráfico HTTP en `network_security_config.xml`.
2. **Ciclo de vida y rotación:** La destrucción de actividades al rotar provocaba la pérdida de filtros. Se implementó `onSaveInstanceState()` para conservar el estado del switch de favoritos y la búsqueda actual, mientras que la lista se recarga de forma natural en `onResume()`.
3. **Sincronización de búsquedas:** Se implementó un contador de generación en las peticiones para descartar respuestas obsoletas si el usuario lanza varias búsquedas consecutivas.

---

## 4. Qué mejoraría en una versión futura
* **Caché offline híbrida:** Añadir persistencia local con SQLite/Room que almacene en caché los contactos y sincronice con MariaDB cuando regrese la conexión.
* **Paginación:** Implementar paginación en el endpoint `/contactos` para no saturar memoria si la agenda crece a miles de registros.
* **Cancelación de peticiones:** Usar `Future.cancel()` para abortar llamadas HTTP activas si el usuario sale de la pantalla antes de recibir respuesta.

---

## 5. Riesgos de seguridad identificados
* **Clave de API compartida (`x-api-key`):** La constante en `ApiConfig` puede extraerse fácilmente descompilando el APK. En producción debe usarse autenticación por usuario con tokens temporales (JWT / OAuth2).
* **Tráfico en texto plano (HTTP):** En local se utiliza HTTP (`cleartextTrafficPermitted`), vulnerable a interceptación Man-In-The-Middle. En producción es imperativo forzar HTTPS con certificado SSL/TLS.
* **Permisos de base de datos:** El backend utiliza el usuario `root`. En un servidor real se debe configurar un usuario específico con permisos estrictos de `SELECT, INSERT, UPDATE, DELETE` exclusivamente sobre la base de datos `miagenda`.

---

## 6. Migración a Compose

Se ha realizado la migración gradual de **Views (XML)** a **Jetpack Compose** siguiendo una estrategia *bottom-up* en la rama `feature/compose`, manteniendo intacta la capa de datos (`AgendaRepository`, `ApiAgendaRepository`, `Contacto`) y la navegación actual basada en `Activities`.

### Capturas antes y después

| Pantalla | Antes (Views / XML) | Después (Jetpack Compose) |
| --- | --- | --- |
| Lista de contactos | ![Lista Views](../capturas/01_pantalla_principal.png) | ![Lista Compose](../capturas/06_lista_compose.png) |
| Detalle de contacto | ![Detalle Views](../capturas/03_detalle_contacto.png) | ![Detalle Compose](../capturas/07_detalle_compose.png) |

*(Las capturas «después» muestran `ContactosScreen` y `DetalleContactoScreen` renderizados con `MiAgendaTheme` en el emulador `Medium_Phone` con Android 17.)*

### Código y recursos eliminados

* `ContactoAdapter.kt`: **95 líneas** eliminadas (archivo suprimido al pasar de `RecyclerView` a `LazyColumn`).
* `item_contacto.xml`: **9 líneas** eliminadas (sustituido por el composable `ContactoItem`).
* `activity_contacto_detalle.xml`: **1 línea minificada (2621 bytes)** y el uso de `ActivityContactoDetalleBinding` eliminados (sustituidos por `DetalleContactoScreen` dentro de `ComposeView`).
* `activity_main.xml`: eliminados `RecyclerView`, `loading`, `error_panel`, `empty_state`, `counter` y `composeHeader` tras consolidarlos en un único `ComposeView` (`composeList`).
* Limpieza final (`lintDebug`): eliminados `res/drawable/card.xml`, `res/menu/contact_menu.xml`, el color `gold`, 24 strings huérfanos en `res/values/strings.xml` y la dependencia `androidx-recyclerview`.

### Tres decisiones técnicas clave

1. **ViewModels + `StateFlow` sobre `AgendaRepository` intacto y `collectAsStateWithLifecycle()`:**  
   La app original ejecutaba las llamadas HTTP con callbacks directamente en `MainActivity` y `ContactoDetalleActivity`. Introducir `ContactosViewModel` (con `ContactosUiState`: `Loading`, `Success`, `Error`) y `DetalleContactoViewModel` permitió mantener sin cambios `AgendaRepository` y aplicar *state hoisting* real (`ContactosRoute` observa el `StateFlow` y pasa estado inmutable + lambdas a `ContactosScreen` stateless). Se usa `collectAsStateWithLifecycle()` en lugar de `collectAsState()` para detener la recogida del flujo cuando la UI pasa a estado `STOPPED`.
2. **Interoperabilidad con `ComposeView`, `DisposeOnViewTreeLifecycleDestroyed` y cabecera en `LazyColumn` con `key = { it.id }`:**  
   La transición empezó incrustando `CabeceraAgenda` encima del `RecyclerView` antes de migrar toda la lista. En la versión final, `CabeceraAgenda` pasa a ser el primer `item(key = "cabecera")` dentro de `LazyColumn` para que haga scroll junto a los contactos y no reste espacio vertical en pantallas pequeñas. El uso de `key = { it.id }` da identidad estable a cada fila ante ordenaciones, filtros y borrados, y `ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed` alinea la vida de la composición con el árbol de vistas (clave especialmente en `Fragments` y segura también en `Activities`).
3. **Estado editable en `DetalleContactoScreen` con `rememberSaveable(contacto.id)` y semántica de accesibilidad:**  
   En detalle, los campos editables (`Nombre`, `Teléfono`, `Email`, `Categoría`, `Favorito`, `Notas`) usan `rememberSaveable(contacto.id)` en lugar de `remember` para sobrevivir a rotaciones de pantalla y reiniciar su estado si cambia el contacto. En accesibilidad, el avatar circular decorativo se oculta con `clearAndSetSemantics {}`, la fila completa se fusiona con `semantics(mergeDescendants = true)` y `onClickLabel = "Abrir contacto"` para que TalkBack lea cada contacto como una única unidad, y `CabeceraAgenda` se marca con `semantics { heading() }`.

### Tests de UI en Compose (`ContactosScreenTest`)

Los tres tests instrumentados de `app/src/androidTest/java/com/example/miagenda/ContactosScreenTest.kt` (`conContactos_muestraNombres`, `listaVacia_muestraMensaje`, `clicEnContacto_invocaCallback`) se ejecutan con:

* **Android Studio:** clic derecho en `ContactosScreenTest` → **Run 'ContactosScreenTest'** (con un emulador o dispositivo conectado).
* **Terminal (dentro de `MiAgenda/`):**
  ```bash
  ./gradlew connectedDebugAndroidTest
  ```

**Por qué no corren en un servidor de CI sin emulador:** al ubicarse en `androidTest` y usar `createComposeRule()`, los tests requieren un entorno Android real (`Instrumentation`, sistema de ventanas y renderizado gráfico en dispositivo/emulador). Un servidor de CI sin emulador (ni configuración previa de Robolectric en `test/`) no dispone de ese runtime para levantar la actividad de pruebas y evaluar la interfaz.

