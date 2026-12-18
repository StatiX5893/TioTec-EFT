# TíoTec Preventivo

Aplicación académica Android de evaluación y orientación preventiva en seguridad digital. Proyecto de entrega final de DSY1105, Desarrollo de Aplicaciones Móviles.

## Entrega final y código fuente

**Integrante documentado:** Leonardo Bastidas ([StatiX5893](https://github.com/StatiX5893)).

| Componente | Código |
| --- | --- |
| App Android y pruebas Kotlin | [app](app/) |
| Microservicio de evaluaciones | [evaluation-service](backend/evaluation-service/) |
| Microservicio del plan preventivo | [plan-service](backend/plan-service/) |
| Configuración y datos ficticios para MySQL | [backend/mysql](backend/mysql/) |

## Inicio de sesión, cuentas y roles

Al abrir TíoTec, inicia sesión, regístrate o recupera el acceso con tu código de respaldo. Tras iniciar sesión se abre el menú principal. En **Mi cuenta** puedes editar tu nombre, generar un código de recuperación y cerrar sesión. El código de respaldo es de un solo uso. Al restablecer la contraseña se revocan las sesiones anteriores.

| Rol | Funciones |
| --- | --- |
| Usuario | Editar su perfil, leer el aviso y gestionar su código de respaldo. |
| Supervisor | Consultar el total de cuentas y evaluaciones. |
| Editor | Publicar y actualizar el aviso preventivo. |
| Administrador | Consultar el resumen, publicar avisos y asignar roles a las cuentas. |

El registro crea cuentas con rol **Usuario**. Spring Boot comprueba los permisos en las rutas protegidas. El historial y el plan de demostración todavía son compartidos entre las cuentas. Las cuentas se guardan en `tiotec_evaluaciones.tiotec_cuenta`.

### Preparar las cuentas en un equipo local

El mismo servicio de Evaluaciones escucha en el puerto `8081`. Si sigue en ejecución una versión anterior, detén esa instancia antes de iniciar la configuración nueva. Puedes registrar una cuenta desde Android sin configurar usuarios de demostración.

Para probar los cuatro roles en el entorno local, desde PowerShell inicia el backend con una clave de demostración elegida por ti:

```powershell
$claveDemo = Read-Host 'Clave local de demostración' -AsSecureString
try {
    $env:TIOTEC_DEMO_PASSWORD = [pscredential]::new('tiotec-demo', $claveDemo).GetNetworkCredential().Password
    .\gradlew.bat iniciarBackendLocal
} finally {
    Remove-Item Env:TIOTEC_DEMO_PASSWORD -ErrorAction SilentlyContinue
    $claveDemo.Dispose()
}
```

En un arranque local, el servicio puede crear `admin@tiotec.cl`, `supervisor@tiotec.cl`, `editor@tiotec.cl` y `usuario@tiotec.cl`. El arranque conserva las cuentas que ya existan. La clave se introduce en cada equipo y se guarda en MySQL como hash. Para crear únicamente un administrador con clave propia, configura `TIOTEC_ADMIN_EMAIL` y `TIOTEC_ADMIN_PASSWORD` antes del primer inicio del servicio.

### Probar cuentas desde Postman o PowerShell

| Método y ruta en `http://127.0.0.1:8081` | Acción |
| --- | --- |
| `GET /api/cuentas/estado` | Comprueba que la versión del backend con cuentas está disponible. |
| `POST /api/cuentas/registro` | Crea una cuenta con `correo`, `nombre` y `clave`. |
| `POST /api/cuentas/sesiones` | Inicia sesión con `correo` y `clave`. Devuelve el token. |
| `POST /api/cuentas/recuperacion` | Restablece la contraseña con `correo`, `codigo` y `clave`. |
| `PUT /api/cuentas/mi-perfil` | Cambia el `nombre` de la cuenta actual. Requiere Bearer Token. |
| `GET /api/cuentas` | Lista cuentas e IDs. Requiere token de administrador. |
| `PUT /api/cuentas/{id}/rol` | Asigna un rol. Envía, por ejemplo, `{"rol":"SUPERVISOR"}` con el token de administrador. |
| `DELETE /api/cuentas/sesiones/actual` | Cierra la sesión del token enviado. |

En MySQL Workbench puedes comprobar el resultado con:

```sql
SELECT id, nombre, correo, rol
FROM tiotec_evaluaciones.tiotec_cuenta
ORDER BY rol, correo;
```

Las pruebas de cuentas están en `backend/evaluation-service/src/test/java/cl/tiotec/evaluations/cuentas/ServicioCuentasTest.java`. El APK de demostración anterior enlazado en Releases no incluye esta actualización.

## Endpoints usados por TíoTec

Desde el emulador, las API propias se alcanzan en `http://10.0.2.2:8081/` y `http://10.0.2.2:8082/`. Spring Boot se conecta a MySQL por el puerto local `3306`.

| Servicio | Petición | Uso desde Android |
| --- | --- | --- |
| Evaluaciones · 8081 | `GET /api/evaluations/mobile` | Consulta y sincroniza el historial. |
| Evaluaciones · 8081 | `PUT /api/evaluations/mobile/{id}` | Guarda una evaluación o actualiza el alias y el dispositivo del registro existente. |
| Evaluaciones · 8081 | `DELETE /api/evaluations/mobile/{id}` | Borra la evaluación de prueba o el registro elegido. |
| Plan · 8082 | `PUT /api/plans/mobile/{id}` | Envía las acciones y el progreso del plan. |
| Plan · 8082 | `DELETE /api/plans/mobile/{id}` | Borra el plan asociado cuando se elimina su evaluación. |
| MockAPI · externa HTTPS | [GET /consejos](https://6b12d077346a7b14ea7568f6.mockapi.io/consejos) | Carga los consejos de la interfaz mediante Retrofit. La URL se configura en `gradle.properties`. |


## Pruebas rápidas desde la terminal

Ejecuta los comandos de PowerShell desde la raíz del proyecto, donde está `gradlew.bat`.

### Ejecutar las pruebas unitarias

```powershell
# Ejecuta todas las pruebas unitarias de la app Android.
.\gradlew.bat :app:testDebugUnitTest

# Ejecuta solo las pruebas de los formularios.
.\gradlew.bat :app:testDebugUnitTest --tests "com.example.tiotecpreventivo.ValidacionFormulariosTest"

# Ejecuta las pruebas y genera el informe de cobertura de JaCoCo.
.\gradlew.bat :app:testDebugUnitTest :app:createDebugUnitTestCoverageReport

# Ejecuta las pruebas de Spring Boot con H2. Requiere Maven en PATH.
mvn -f backend/evaluation-service/pom.xml test
mvn -f backend/plan-service/pom.xml test
```

Abre `app/build/reports/tests/testDebugUnitTest/index.html` para ver el resultado de JUnit. Si ejecutaste solo la clase de formularios, vuelve a ejecutar todas las pruebas para ver el informe completo.

### Hacer un GET a las API desde Windows

Con MySQL configurado, arranca los servicios. Desde el PC se usa `127.0.0.1`. Desde el emulador Android, la app usa `10.0.2.2`.

```powershell
.\gradlew.bat iniciarBackendLocal

# Historial de evaluaciones que consume la app.
curl.exe -fsS "http://127.0.0.1:8081/api/evaluations/mobile"

# Lista general del servicio de planes. También sirve para comprobar el puerto 8082.
curl.exe -fsS "http://127.0.0.1:8082/api/plans"

# Consejos de la API externa.
curl.exe -fsS "https://6b12d077346a7b14ea7568f6.mockapi.io/consejos"
```

Para consultar el plan de una evaluación en particular, copia su campo `id` desde el GET del historial. Esa evaluación debe tener un plan sincronizado.

```powershell
$idEvaluacion = Read-Host "Pega el UUID de la evaluación"
curl.exe -fsS "http://127.0.0.1:8082/api/plans/mobile/$idEvaluacion"
```

### Consultar MySQL desde la terminal

`GET` es una petición HTTP que recibe Spring Boot. En MySQL se usa `SELECT` para leer los registros directamente. Conéctate con el cliente de MySQL y escribe la contraseña de `tiotec_app` cuando te la pida.

```powershell
mysql -h localhost -P 3306 -u tiotec_app -p
```

Si PowerShell indica que `mysql` no está en el PATH y usas la instalación habitual de MySQL Server 8.4 en Windows:

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe" -h localhost -P 3306 -u tiotec_app -p
```

Cuando aparezca `mysql>`, ejecuta estas consultas. También puedes pegar solo este bloque SQL en MySQL Workbench. Las vistas se preparan al arrancar los servicios.

```sql
SELECT * FROM tiotec_evaluaciones.vista_evaluaciones LIMIT 10;
SELECT * FROM tiotec_plan.vista_plan_preventivo LIMIT 10;
```

Para comprobar la integración, guarda y sincroniza una evaluación ficticia en TíoTec. Consulta el historial con el GET de `8081` y después vuelve a ejecutar el primer `SELECT` para comprobar el registro en MySQL. Para salir del cliente de MySQL, escribe `exit;`.

## Guía rápida para encontrar el código

Los paquetes Android están bajo `app/src/main/java/com/example/tiotecpreventivo/`. En Android Studio puedes usar la vista **Android** para estudiar la app y **Proyecto** para ver también los microservicios.

| Si quieres entender… | Abre primero |
| --- | --- |
| Qué se ejecuta al abrir TíoTec | `ActividadPrincipal.kt` y `navegacion/NavegacionApp.kt`. |
| Qué ve el usuario al escribir su alias | `interfaz/pantallas/PantallaPerfil.kt`. Sigue el cambio hacia `viewmodel/PerfilViewModel.kt`. |
| Qué ocurre al responder No | `modelo/PlanPreventivo.kt`. La prueba `PlanPreventivoTest.kt` comprueba las acciones que se generan. |
| Qué dibuja una tarjeta del plan | `TarjetaAccionPreventiva` en `interfaz/pantallas/PantallaPlan.kt`. La tarjeta recibe el estado y avisa a la pantalla cuando el usuario pulsa. |
| Cómo llega una evaluación a MySQL | `RepositorioHistorial.kt` y `EvaluacionesApi.kt` en `repositorio/`. Luego `EvaluationController.java` y `ServicioEvaluaciones.java` en `backend/evaluation-service`. |
| Cómo se guardan las acciones del plan | `RepositorioPlan.kt` y `PlanApi.kt` en Android. `PlanMovilController.java` y `PlanMovilService.java` en `backend/plan-service`. |
| Cómo se cargan los consejos | `repositorio/ConsejosApi.kt` declara el GET y `viewmodel/ConsejosViewModel.kt` entrega el resultado a la pantalla. |
| Dónde están las pruebas | `app/src/test` para las reglas de Android y `src/test` dentro de cada microservicio. |

### Orden para la defensa

Usa la vista **Android** para enseñar la app. En **Proyecto** puedes ver las rutas reales y los microservicios.

| Pregunta | Qué mostrar |
| --- | --- |
| ¿Qué se ejecuta al abrir TíoTec? | Abre ActividadPrincipal.kt y NavegacionApp.kt en app/src/main. |
| ¿Dónde se usa Retrofit? | Abre ConsejosApi.kt, EvaluacionesApi.kt o PlanApi.kt en el paquete repositorio. |
| ¿Cómo llega el historial a MySQL? | Sigue la petición desde EvaluacionesApi hasta EvaluationController, ServicioEvaluaciones y EvaluationRepository. |
| ¿Dónde se guarda el avance? | Sigue PlanApi, PlanMovilController y PlanMovilService. |
| ¿Dónde se configura MySQL? | Abre backend/mysql y el application.properties de cada servicio. Evaluaciones usa 8081, Plan usa 8082 y MySQL usa 3306 en el entorno local. |
| ¿Cómo se inicia todo? | La configuración en .run llama a iniciarBackendLocal del build.gradle.kts raíz. |
| ¿Dónde están las pruebas? | Abre app/src/test para Android y src/test de cada servicio para Spring Boot con H2. |

Para presentar, pliega .gradle, .idea, .kotlin, build y target. Abre los informes si necesitas mostrar el resultado de las pruebas.


## Autor y evidencia de aportes

- Nombre y apellido: Leonardo Bastidas.
- GitHub: StatiX5893.
- Historial en este repositorio: [commits de main](https://github.com/StatiX5893/TioTec-EFT/commits/main/).
- Ejemplos verificables: [sincronización de plan y MySQL](https://github.com/StatiX5893/TioTec-EFT/commit/f43967a3) y [arranque del backend desde Android Studio](https://github.com/StatiX5893/TioTec-EFT/commit/e73fa5d8).

## Objetivo

Ayudar a personas no especialistas a revisar hábitos de respaldo, actualizaciones, autenticación de dos factores y recuperación de cuentas, mediante perfiles y dispositivos ficticios.

La orientación se basa en respuestas del usuario. No se analiza automáticamente el dispositivo ni se realiza un diagnóstico de seguridad. No ingresar contraseñas, códigos, información personal ni incidentes reales.

## Funcionalidades implementadas

- Inicio con acceso a la evaluación, el plan, el historial y los consejos preventivos.
- Perfil ficticio con alias y nivel de experiencia.
- Registro de un celular de prueba con nombre y sistema operativo.
- Validaciones gestionadas desde ViewModels y mensajes visuales.
- Cuestionario de cuatro preguntas Sí/No con validación de respuestas completas.
- Resultados con cantidad de medidas activas y recomendaciones para respuestas No.
- Checklist preventivo con acciones pendientes/completadas y contador.
- Persistencia del plan y sus marcas mediante DataStore Preferences.
- Historial persistente con alias ficticio, dispositivo, fecha y resultado.
- Edición de alias y celular desde el historial y eliminación de evaluaciones con su plan asociado.
- Sincronización de evaluaciones y planes con dos servicios Spring Boot y una vista de avance en MySQL.
- Consejos de MockAPI consultados con Retrofit.
- Navegación mediante Navigation Compose y botones de regreso.
- AnimatedVisibility para mostrar y ocultar el error del cuestionario.
- Recordatorio preventivo programable desde el plan y solicitud de permiso en Android 13 o superior.
- Captura opcional de foto con la cámara del sistema y visualización dentro del formulario mediante FileProvider.

## Regla de orientación

Cada respuesta Sí suma una medida activa, de un total de cuatro:

| Medidas activas | Orientación |
| --- | --- |
| 4 | Mantén tus hábitos preventivos |
| 2 o 3 | Hay medidas por mejorar |
| 0 o 1 | Prioriza las medidas pendientes |

Cada respuesta No genera una recomendación. Es una regla simplificada del prototipo académico, no una escala de riesgo validada.

## Tecnologías y arquitectura

Android usa Kotlin, Jetpack Compose, Material 3, MVVM, StateFlow, DataStore Preferences y Retrofit. Spring Boot expone las API de evaluaciones y planes. Ambos servicios guardan sus datos en MySQL, en las bases `tiotec_evaluaciones` y `tiotec_plan`. MockAPI entrega el contenido de la pantalla de consejos.

- Android mínimo configurado: API 24.
- SDK de compilación y destino: API 37.
- Pruebas de desarrollo en emulador API 37.

Paquetes bajo `app/src/main/java/com/example/tiotecpreventivo/`:

```text
modelo/          Datos de formularios, errores, acciones y evaluaciones
viewmodel/      Estado, validaciones y coordinación con repositorios
repositorio/     Persistencia del plan y del historial
interfaz/pantallas/     Pantallas Compose
interfaz/tema/       Tema, colores y tipografía
navegacion/     Destinos y navegación
notificaciones/  Canal y recordatorios de Android
camara/         Preparación del archivo y Uri de la foto
ActividadPrincipal.kt Punto de entrada y creación de ViewModels
```

En el código de TíoTec, interfaz corresponde a la vista de MVVM, modelo agrupa los datos, y viewmodel conserva el nombre que usa Android. Los nombres de clases de las bibliotecas, como ViewModel, StateFlow y Retrofit, son los mismos que en clases. El paquete notificaciones contiene el código actual. El paquete notifications conserva la entrada de los recordatorios que ya estaban programados.

La pantalla observa el estado y envía acciones al ViewModel. Los repositorios gestionan el almacenamiento local y la comunicación con las API.

### Los dos microservicios de TíoTec

| Servicio propio | Carpeta | Puerto HTTP | Base de datos | Responsabilidad |
| --- | --- | --- | --- | --- |
| Evaluaciones | `backend/evaluation-service/` | `8081` | `tiotec_evaluaciones` | Registra las respuestas y mantiene el historial de evaluaciones. |
| Plan preventivo | `backend/plan-service/` | `8082` | `tiotec_plan` | Guarda las acciones del plan y su estado por ID de evaluación. |

Cada servicio tiene su punto de entrada Spring Boot (`EvaluationApplication.java` o `PlanApplication.java`) y su propio `src/main/resources/application.properties`. En ese archivo, `server.port` define el puerto HTTP y `spring.datasource.url` indica la base de datos. Ambos se conectan al servidor MySQL local en el puerto `3306`.

### De la pantalla al microservicio

Las rutas de Android parten de `app/src/main/java/com/example/tiotecpreventivo/`. El botón **Sincronizar plan** sigue este recorrido:

| Paso | Archivo | Qué hace |
| --- | --- | --- |
| Navegación | `navegacion/NavegacionApp.kt` | Abre la ruta `plan` y muestra `PantallaPlan`. |
| Interfaz | `interfaz/pantallas/PantallaPlan.kt` | Llama a `viewModel.sincronizarPlan()` al pulsar **Sincronizar plan**. |
| Estado y coordinación | `viewmodel/PlanViewModel.kt` | Inicia la sincronización y actualiza el mensaje de la pantalla. |
| Datos y HTTP | `repositorio/RepositorioPlan.kt` y `repositorio/PlanApi.kt` | Prepara el JSON pendiente y lo envía con Retrofit mediante `PUT /api/plans/mobile/{id}`. |
| Backend | `PlanMovilController.java` y `PlanMovilService.java` dentro de `backend/plan-service/` | Reciben el plan y guardan sus acciones en MySQL. |

La app consulta el historial con `GET /api/evaluations/mobile`, guarda o actualiza una evaluación con `PUT /api/evaluations/mobile/{id}` y la elimina con `DELETE /api/evaluations/mobile/{id}`. Para los consejos, `ConsejosApi.kt` hace un `GET` a **MockAPI**, el servicio externo configurado con `tiotecConsejosUrl` en `gradle.properties`. Retrofit hace la petición y Gson convierte el JSON en objetos `Consejo`.

## Cómo ejecutar

1. Clonar o descargar el repositorio y abrir en Android Studio la carpeta que contiene `settings.gradle.kts` y `gradlew`.
2. Instalar los componentes del SDK solicitados y sincronizar Gradle. La descarga inicial de dependencias requiere internet.
3. Seleccionar un emulador o un dispositivo compatible. Para probar la app con almacenamiento local, elegir la configuración `app` y pulsar **Run**.

### Configurar MySQL una vez en Windows

Para sincronizar desde el emulador se necesitan MySQL Community Server 8.4, MySQL Workbench, Java 17 o superior y Maven.

#### Crear la conexión en MySQL Workbench

1. Instalar **MySQL Community Server 8.4** y **MySQL Workbench**. En **MySQL Configurator**, configurar el servidor local en el puerto `3306`, definir la contraseña de la cuenta administradora y dejar activado el inicio automático del servicio de Windows. [Instalación de MySQL en Windows](https://dev.mysql.com/doc/refman/8.4/en/windows-installation.html)
2. Abrir Workbench y pulsar **+** junto a **MySQL Connections**. Completar estos campos. [Crear una conexión en Workbench](https://dev.mysql.com/doc/workbench/en/wb-mysql-connections-new.html)

   | Campo | Valor |
   | --- | --- |
   | Connection Name | `TioTec local` |
   | Connection Method | `Standard (TCP/IP)` |
   | Hostname | `127.0.0.1` |
   | Port | `3306` |
   | Username | `root` u otra cuenta administradora de esa instalación |

3. Pulsar **Test Connection** e introducir la contraseña de la cuenta administradora. Si la prueba funciona, pulsar **OK** y abrir **TioTec local** desde la pantalla de inicio de Workbench. [Parámetros de conexión TCP/IP](https://dev.mysql.com/doc/workbench/en/wb-mysql-connections-methods-standard.html)

#### Preparar las bases de datos de TíoTec

1. En la conexión **TioTec local** de Workbench, abrir el archivo [`backend/mysql/setup-mysql.sql`](backend/mysql/setup-mysql.sql) desde la carpeta del proyecto y ejecutar el script completo con la cuenta administradora. En una instalación nueva, el script crea el usuario `tiotec_app` y MySQL muestra la contraseña que generó para esa computadora. Si el usuario ya existe, usar su contraseña actual.
2. En la terminal PowerShell de Android Studio, desde la raíz del proyecto, ejecutar una vez el bloque siguiente e introducir la contraseña de `tiotec_app` cuando se solicite. Repetir este paso si se cambia la contraseña o se configura el proyecto en otra computadora.

```powershell
New-Item -ItemType Directory -Force -Path '.\backend\.local' | Out-Null
Read-Host 'Contraseña MySQL de tiotec_app' -AsSecureString |
    ConvertFrom-SecureString |
    Set-Content -LiteralPath '.\backend\.local\mysql.credential' -Encoding ascii
```

La credencial se cifra para el usuario de Windows que la guardó. Git excluye `backend/.local/`, donde también quedan los registros del arranque.

#### Si `tiotec_app` ya existe y no se conoce su contraseña

Un administrador del MySQL local puede generar una contraseña nueva desde Workbench:

```sql
ALTER USER 'tiotec_app'@'localhost' IDENTIFIED BY RANDOM PASSWORD;
```

MySQL muestra la contraseña nueva en el resultado. Volver al paso 2 y guardarla en esa computadora. Cada instalación usa su propia credencial.

### Ejecutar y sincronizar desde Android Studio

1. Seleccionar **TioTec con MySQL** en el desplegable junto a **Run** y pulsar **Run**. Si la configuración todavía no aparece después de clonar, sincronizar Gradle y volver a abrir el proyecto.
2. La tarea `iniciarBackendLocal` comprueba MySQL e inicia el servicio del plan en `8082` y el de evaluaciones en `8081`. Si ya están activos, los reutiliza. Cuando ambos responden, Android Studio continúa con el arranque de la app.
3. Completar una evaluación y marcar una acción del plan. En Android 17, permitir el acceso a la red local cuando se solicite. Si había cambios pendientes, pulsar **Sincronizar historial** o **Sincronizar plan**.
4. Abrir Workbench y ejecutar la consulta de abajo. Opcionalmente, ejecutar [`backend/mysql/datos-demo.sql`](backend/mysql/datos-demo.sql) con ambos servicios activos para cargar dos evaluaciones ficticias. La consulta final del script muestra **Demo Ana** con **3 de 4** y **Demo Luis** con **2 de 4**.

Después de reiniciar el equipo, volver a elegir **TioTec con MySQL** y pulsar **Run**. Si el servicio de MySQL está configurado para iniciar automáticamente y la credencial sigue vigente, no hace falta abrir terminales ni volver a introducir la contraseña. Si falla el arranque, revisar la salida de `iniciarBackendLocal` y los registros en `backend/.local/`.

Las variantes `debug` y `release` de demostración en el emulador se conectan al servicio de evaluaciones en `10.0.2.2:8081` y al servicio del plan en `10.0.2.2:8082`. Esta consulta muestra las medidas activas y el progreso:

```sql
SELECT * FROM tiotec_evaluaciones.vista_evaluaciones;
```

Para compilar desde PowerShell en la raíz del proyecto:

```powershell
.\gradlew.bat assembleDebug
```

El APK de depuración se genera normalmente en `app/build/outputs/apk/debug/app-debug.apk`.

### APK firmado de demostración

| Variante | Uso en TíoTec | Firma |
| --- | --- | --- |
| `debug` | Desarrollo y pruebas desde **Run** en Android Studio. | Clave de depuración aplicada por Gradle. |
| `release` | APK de demostración para la entrega. | Firma creada en Android Studio con el almacén de claves `.jks`. |

En Android Studio, usar **Build → Generate Signed Bundle / APK → APK** y seleccionar la variante `release`. Elegir o crear el almacén de claves en una carpeta personal. Guardar la clave y sus contraseñas fuera del repositorio. Para usar el APK de la entrega, instalar `app-release.apk` en el emulador. Descarga el [APK firmado de demostración del 4 de diciembre de 2026](https://github.com/StatiX5893/TioTec-EFT/releases/tag/apk-demostracion-2026-12-04). Se verificó con `apksigner` y su firma APK v2 es válida. El binario corresponde a una compilación anterior al código actualizado en `main`. Para obtener un APK del código actual, compila y firma la variante `release` con el almacén original. Ubicación local del almacén de firma: `Documentos/TioTecFirma.jks` en el equipo del autor. El almacén y su contraseña se conservan fuera del repositorio público.

El APK firmado tiene el identificador `com.example.tiotecpreventivo.entrega`, por lo que puede instalarse junto a la app de depuración y parte con su propio almacenamiento. Para demostrar el historial sincronizado con MySQL, instalarlo en el emulador de la misma computadora que ejecuta los dos servicios. La evaluación y el plan locales también están disponibles en un dispositivo físico, y los consejos de MockAPI requieren Internet.

## Consultas de MySQL para la defensa

Ejecutar cada ejemplo en Workbench después de iniciar los dos servicios. Los ejemplos con **Demo Ana** y **Demo Luis** usan los registros del script [datos-demo.sql](backend/mysql/datos-demo.sql).

### Ver todas las evaluaciones

```sql
SELECT *
FROM tiotec_evaluaciones.vista_evaluaciones;
```

### Filtrar la vista por perfil

Cambiar `Pablo` por un alias que aparezca en la consulta anterior.

```sql
SELECT *
FROM tiotec_evaluaciones.vista_evaluaciones
WHERE `Perfil` = 'Pablo';
```

### Ver el detalle de las acciones de un plan

```sql
SELECT e.alias AS perfil,
       e.device AS celular,
       a.descripcion AS accion,
       CASE
           WHEN a.accion_id IS NULL THEN 'Sin acciones registradas'
           WHEN a.completada = 1 THEN 'Completada'
           ELSE 'Pendiente'
       END AS estado
FROM tiotec_evaluaciones.evaluation AS e
LEFT JOIN tiotec_plan.acciones_plan AS a
    ON BIN_TO_UUID(e.identificador_movil) = a.evaluacion_id
WHERE e.alias = 'Demo Ana'
ORDER BY e.created_at DESC, a.posicion;
```

### Practicar una actualización con Demo Luis

Ejecutar el bloque completo. El resultado del `SELECT` muestra el cambio antes de que `ROLLBACK` restaure los datos originales.

```sql
START TRANSACTION;

UPDATE tiotec_evaluaciones.evaluation
SET device = 'iPhone actualizado'
WHERE identificador_movil =
    UUID_TO_BIN('f1939590-e74a-496e-a1ef-d53ee4757551');

SELECT *
FROM tiotec_evaluaciones.vista_evaluaciones
WHERE `Perfil` = 'Demo Luis';

ROLLBACK;
```

### Practicar una eliminación con Demo Luis

Ejecutar el bloque completo. Primero se eliminan las acciones, luego el plan y al final la evaluación. El `SELECT` muestra la vista antes de que `ROLLBACK` recupere los registros de demostración.

```sql
START TRANSACTION;

SET @id_demo_luis = 'f1939590-e74a-496e-a1ef-d53ee4757551';

DELETE FROM tiotec_plan.acciones_plan
WHERE evaluacion_id = @id_demo_luis;

DELETE FROM tiotec_plan.planes_evaluacion
WHERE evaluacion_id = @id_demo_luis;

DELETE FROM tiotec_evaluaciones.evaluation
WHERE identificador_movil = UUID_TO_BIN(@id_demo_luis);

SELECT *
FROM tiotec_evaluaciones.vista_evaluaciones;

ROLLBACK;
```

## Consejos preventivos

La pantalla **Consejos preventivos** consulta un recurso público de MockAPI con Retrofit. Desde el inicio de la app, abre la pantalla con conexión a Internet. Deberían aparecer consejos sobre respaldos, actualizaciones, autenticación y recuperación.

La URL del recurso se configura con `tiotecConsejosUrl` en `gradle.properties`. La API devuelve una lista JSON con `titulo`, `descripcion` y `categoria`. La app muestra solo las categorías respaldos, actualizaciones, autenticación y recuperación.

## Recorrido de prueba

1. Pulsar Comenzar evaluación.
2. Ingresar un alias ficticio como `UsuarioDemo` y seleccionar un nivel de experiencia.
3. Registrar `EquipoDemo` y seleccionar el sistema operativo. La foto es opcional.
4. Responder el cuestionario y abrir el resultado.
5. Regresar al inicio y abrir el plan. Marcar acciones y observar el contador.
6. Consultar el historial. Usar **Editar** para cambiar el alias o el equipo de una evaluación de prueba y **Eliminar** para quitarla junto con su plan. Volver a consultar la vista en MySQL para observar el cambio.
7. Detener y volver a ejecutar la aplicación sin desinstalarla. Comprobar que el plan y el historial permanecen.
8. Desde el plan, probar el aviso preventivo y revisar el panel de notificaciones.
9. En el dispositivo, tomar y aceptar una foto de prueba; comprobar su visualización.

Cada pulsación válida de Ver resultado añade un registro al historial, incluso con respuestas repetidas.

## Pruebas unitarias

Las **12 pruebas unitarias de Android** usan **JUnit 4** y están en `app/src/test/java/com/example/tiotecpreventivo/`. En Android Studio se pueden ejecutar con el triángulo verde junto a la clase o al método anotado con `@Test`.

| Prueba | Qué verifica |
| --- | --- |
| `ValidacionFormulariosTest.kt` | Validaciones del perfil y del dispositivo. |
| `EvaluacionPreventivaTest.kt` | Respuestas obligatorias, medidas activas, orientación y recomendaciones. |
| `PlanPreventivoTest.kt` | Generación de acciones y cambio de estado de la acción elegida. |

Las pruebas unitarias de Android trabajan directamente con la lógica del proyecto. MockK no está incluido. En el backend, `EvaluationServiceTest.java` y `PlanServiceTest.java` usan **JUnit 5**, **Spring Boot Test** y el perfil **H2**. Están en `src/test` dentro de cada microservicio y pueden ejecutarse con `mvn test` desde la carpeta de su `pom.xml`.

Desde la raíz del proyecto, ejecutar:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:createDebugUnitTestCoverageReport
```

Las 12 pruebas cubren la validación de perfil y dispositivo, las respuestas obligatorias, el recuento de medidas, la orientación y la generación y actualización de acciones del plan. Se ejecutan en la JVM local.

Abrir `app/build/reports/coverage/test/debug/index.html` para ver el informe de JaCoCo del módulo. La ejecución verificada cubrió **112 de 112 líneas** en `PerfilViewModel`, `DispositivoViewModel`, `EvaluacionViewModel` y `PlanPreventivo`. El total del módulo fue **5 % de instrucciones** y **9 % de ramas**, incluyendo pantallas y código de integración.

## Recursos nativos y permisos

- POST_NOTIFICATIONS: autorización solicitada cuando corresponde en Android 13 o superior. El usuario puede rechazarla y seguir usando el plan.
- La cámara se abre mediante una aplicación externa del sistema; no se solicita CAMERA porque no hay acceso directo al sensor.
- FileProvider comparte la Uri del archivo y restringe las rutas a la subcarpeta privada `fotos/`.
- La fotografía es opcional y no se incorpora al historial.
- WorkManager permite programar y cancelar un recordatorio desde el plan preventivo.
- INTERNET permite sincronizar las evaluaciones y el plan con los microservicios locales.

## Comprobaciones manuales realizadas

- Compilación y ejecución en emulador.
- Instalación del APK firmado con V2, carga de los cuatro consejos de MockAPI y sincronización de una evaluación de prueba con MySQL.
- Cambio de **1 de 4** a **2 de 4** al completar una actividad desde el APK firmado y borrado de la evaluación de prueba junto con su plan.
- Mensajes de error del perfil y dispositivo.
- Navegación y conservación de estado durante el recorrido.
- Cuatro respuestas Sí: 4 de 4 medidas, sin recomendaciones pendientes.
- Cuatro respuestas No: 0 de 4 medidas, con cuatro recomendaciones.
- Casillas y contador del plan.
- Recuperación del plan e historial tras detener y ejecutar nuevamente.
- Mensaje animado de validación del cuestionario.
- Envío y visualización de notificación.
- Captura y visualización de foto dentro de la app.

## Limitaciones y pendientes

- Los consejos remotos requieren conexión a Internet.
- Solicitudes de asistencia simuladas pendientes.
- Adaptabilidad con Window Size Classes pendiente. El desplazamiento vertical de formularios no sustituye diseños adaptativos.
- Perfil y formulario del dispositivo no tienen persistencia independiente. El historial conserva el alias y nombre del dispositivo de cada evaluación.
- La pantalla del plan muestra el plan activo. El historial conserva el progreso por evaluación en el dispositivo.
- La foto no está integrada al historial ni a un catálogo persistente de dispositivos.
- El cuestionario usa un error general; no todas las validaciones tienen iconos por campo.
- Las evaluaciones y el plan corresponden al flujo compartido de demostración. El historial aún no se separa por cuenta.
- Pendiente ampliar pruebas, manejo de fallos y accesibilidad.

## Repositorio y planificación

- Historial previo de GitHub: [commits originales del desarrollo](https://github.com/StatiX5893/TioTec-evaluacionfinal/commits/main/). Los commits identificados pertenecen a StatiX5893.
- Trello: https://trello.com/b/s5sFOZag/tiotec-preventivo

Los commits y el tablero registran avances reales. Las tareas pendientes no se presentan como funcionalidades terminadas.
