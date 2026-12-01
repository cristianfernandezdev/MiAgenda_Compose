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
