# clinics_app

Aplicación en KMP del Sistema de Clínicas para Android.

## Requisitos

| Qué | Versión / valor |
|---|---|
| JDK | **25** — el que trae Android Studio: `~/Facultad/android-studio/jbr` |
| Android SDK | platform `android-37.0` y build-tools `36.0.0` |
| Emulador | AVD `Pixel_8` (API 37) |
| Gradle | el wrapper del repo (**9.6.0**) — no hace falta instalar Gradle |

**No hacen falta `cmdline-tools`**: AGP 9.4.1 no pide instalar ningún componente de SDK
adicional con estas versiones.

### `JAVA_HOME`

El Java del sistema es un JRE sin `javac`, y el build falla con
`does not provide the required capabilities: [JAVA_COMPILER]`. Exportalo antes de cada
build:

```bash
export JAVA_HOME="$HOME/Facultad/android-studio/jbr"
```

### `local.properties`

Apunta al Android SDK y **no se versiona** (está en el `.gitignore`). Si clonas el repo en
otra máquina, crealo:

```properties
sdk.dir=/home/<usuario>/Android/Sdk
lan.host=192.168.1.100
```

`lan.host` es la IP de la máquina sobre la que escuchan los backend. **No está hardcodeada**:
se lee de este archivo al hacer el build y solo la usa el destino `dispositivo`. Si no existe,
cae a `192.168.1.100` y hay que cambiarla por la IP real de la red local.

## Estructura

Van **dos módulos**, porque AGP 9 ya no permite aplicar `org.jetbrains.kotlin.multiplatform`
junto con `com.android.application` en el mismo módulo:

| Módulo | Plugin | Qué contiene |
|---|---|---|
| `:app` | `com.android.application` | `MainActivity`, `AndroidManifest.xml`, tema, recursos. El entry point |
| `:shared` | `com.android.kotlin.multiplatform.library` | `commonMain` (UI y lógica) y `androidMain` (`expect`/`actual`) |

`:app` depende de `:shared`, así que `./gradlew :app:assembleDebug` compila todo.

Las versiones están centralizadas en **`gradle/libs.versions.toml`** y las fija el
enunciado §3.2: AGP **9.4.1** · Kotlin **2.4.20** · Compose Multiplatform **1.9.3** ·
`compileSdk 37`, `minSdk 24`, `targetSdk 37`.

Detalle no obvio de `:shared`: el plugin Android-KMP trae los tests deshabilitados, así que
hay que habilitarlos con `withHostTest { }`. Sin eso `commonTest` queda sin compilación que
lo absorba y Gradle avisa en cada build.

### Paquetes en `:shared`

`commonMain` concentra la UI y la lógica; `androidMain` solo aporta lo que es de plataforma.

| Paquete | Contenido |
|---|---|
| `ui.theme` · `ui.components` · `ui.screens` | tema Material 3, componentes compartidos y las pantallas del flujo |
| `navigation` | rutas y grafo de navegación |
| `domain.error` · `domain.port` | errores de dominio y puertos que el dominio declara |
| `infrastructure.network` | cliente Ktor, mapeo del `problem+json` y el `actual` del motor |

La regla es que `domain` no mire hacia afuera: el cliente HTTP implementa el contrato que el
dominio declara, no al revés.

## Destinos y red

Hay dos **flavors** (dimensión `destino`), porque el emulador y el celular físico no llegan a
los backend por la misma dirección:

| Flavor | Booking | Sync | Motivo |
|---|---|---|---|
| `emulador` | `http://10.0.2.2:8082` | `http://10.0.2.2:8081` | `10.0.2.2` es el host de la máquina según el emulador Android |
| `dispositivo` | `http://<lan.host>:8082` | `http://<lan.host>:8081` | el celular sí está en la red local y necesita la IP real |

Los puertos los fija el enunciado: booking en **8082**, sync en **8081**.

Las dos URLs llegan a la app como `BuildConfig.BOOKING_BASE_URL` y `BuildConfig.SYNC_BASE_URL`
(declaradas en `app/build.gradle.kts`). **En el código Kotlin no hay ninguna URL escrita**: el
módulo `:shared` recibe un `AppConfig` desde el entry point.

### Tráfico sin TLS

`AndroidManifest.xml` declara `android:networkSecurityConfig` y ese archivo permite tráfico
claro para todo el dispositivo. Es a propósito y está justificado en el propio XML:

- los dos backend escuchan por HTTP simple, sin TLS configurado;
- no hay deploy de producción, son servicios de desarrollo.

En cuanto aparezca HTTPS hay que restringirlo a los dominios concretos y sacar el permiso
global.

## Dónde queda la app en la arquitectura

La app es una de las tres piezas del sistema. No habla con la cátedra: habla con
nuestros dos servicios, que son los dueños de sus datos.

```
┌──────────────────────────────┐
│  clinics_app  (KMP)          │
│  :app  +  :shared            │
│                              │
│ · registro y sesion  ────────┼──────▶ ┌────────────────────────────┐
│  · busqueda (catalogo) ──────┼──────▶ │  clinics_sync_service      │
│  · disponibilidad ───────────┼──┐     │  :8081                     │
│  · reservas propias ─────────┼──┼────▶│  dueno del catalogo local  │
└──────────────────────────────┘  │     └────────────────────────────┘
                                  │
                                  │  REST + JWT de sesion
                                  ▼
                         ┌────────────────────────────┐
                         │  clinics_booking_service   │
                         │  :8082                     │
                         │  dueno de las reservas     │
                         └─────────────┬──────────────┘
                                       │  REST + JWT tecnico
                                       ▼
                         ┌────────────────────────────┐
                         │  catedra  :8090            │
                         │  catalogo autoritativo,    │
                         │  retiene y confirma turnos │
                         └────────────────────────────┘

       PostgreSQL :55432 (sync)   PostgreSQL :55433 (booking)
       Kafka 172.17.201.1:9094 · Redis de la catedra
```

Tres cosas que se leen del diagrama y conviene saber:

- **La app nunca le pide un profesional a la cátedra.** Consulta al servicio de
  catálogo, que es el dueño de la copia local.
- **La app nunca habla con la cátedra.** Ni el token técnico ni las
  credenciales de integración están en la interfaz (§4.2 del enunciado).
- **Los turnos no se calculan en la app.** El backend los arma combinando la
  agenda del catálogo con las ocupaciones que informa la cátedra; la app solo
  los muestra.

## El recorrido del usuario

| # | Qué hace el usuario | Qué ve | Qué pasa por detrás |
|---|---|---|---|
| 1 | abre la app | *Iniciar sesión* | se busca una sesión guardada; si no hay, a entrar |
| 2 | se registra | *Crear cuenta* → login, contraseña, nombre, apellido, email, foto (opcional), idioma (opcional) | `POST /api/auth/register` contra el servicio de reservas |
| 3 | entra | *Iniciar sesión* → token | `POST /api/auth/login`; el token queda guardado cifrado en el dispositivo |
| 4 | busca | *Buscar*: filtros de especialidad, nombre, estado habilitado y disponibilidad; lista de profesionales | `GET /api/catalog/professionals` contra el **servicio de catálogo** |
| 5 | abre un profesional | categoría, si está habilitado y su agenda semanal | `GET /api/catalog/professionals/{id}` y sus horarios, de la **copia local** |
| 6 | ve los turnos | grilla de turnos libres | `GET /api/professionals/{id}/availability`: agenda − ocupaciones |
| 7 | reserva | *Turno reservado*, con el turno y su vencimiento | `POST /api/reservations`: el backend toma el retén en la cátedra |
| 8 | carga el teléfono | *Tu teléfono* | la cátedra lo pidió por Kafka; `POST /api/reservations/{id}/phone` |
| 9 | espera | *Reserva confirmada* | la confirmación llega por Kafka; la app consulta el estado del proceso |
| 10 | ve sus reservas | *Mis reservas*: las propias, con *Cancelar* | `GET /api/reservations`: el backend devuelve solo las del usuario de la sesión |
| 11 | cancela | *Reserva cancelada* | `POST /api/reservations/{id}/cancel`: el backend cancela en la cátedra |
| 12 | mira la sincronización | *Sincronización*: versión local, versión de la cátedra y si la copia está al día | `GET /api/sync/status` contra el servicio de catálogo |

Las tres secciones de la barra inferior son **Buscar**, **Mis reservas** y
**Sincronización**. El cierre de sesión está arriba a la derecha, en el título.

### Lo que la app NO hace

- **No guarda el teléfono del paciente.** Se lo manda a la cátedra y no lo
  conserva: la reserva guardada tiene el nombre histórico que la cátedra
  devolvió, no datos del paciente.
- **No ve las reservas de otro.** No hay forma de pedir las de otro usuario: el
  backend filtra por la sesión y responde 404 (no 403) por las ajenas.
- **No calcula la disponibilidad.** Y no habla con la cátedra para nada.

## Guion de evidencia: el proceso completo, de punta a punta

Este guion reproduce el flujo entero y es lo que hay que mostrar. Cada paso
dice qué tiene que verse.

### 0. Los tres servicios arriba

```bash
# el de catálogo, en :8081
cd ../clinics_sync_service
set -a; . ~/.config/clinics/secrets/sync.properties; set +a
setsid nohup ~/Facultad/android-studio/jbr/bin/java \
  -jar build/libs/clinics-sync-service-0.0.1-SNAPSHOT.jar > /tmp/sync.log 2>&1 < /dev/null &

# el de reservas, en :8082
cd ../clinics_booking_service
set -a; . ~/.config/clinics/secrets/booking.properties; set +a
setsid nohup ~/Facultad/android-studio/jbr/bin/java \
  -jar build/libs/clinics-booking-service-0.0.1-SNAPSHOT.jar > /tmp/booking.log 2>&1 < /dev/null &

curl -s localhost:8081/actuator/health     # el de catálogo
curl -s localhost:8082/actuator/health     # el de reservas
```

> **Los tres puertos tienen que ser los mismos en los tres lados.** El de
> catálogo escucha en `8081` (el default del servicio y el de
> `libs.versions.toml` en esta app) y el de reservas lo consulta en
> `CLINICS_CATALOG_BASE_URL`. Si no coinciden, la búsqueda falla con
> `catalog-unavailable`.

### 1. La app

```bash
export JAVA_HOME="$HOME/Facultad/android-studio/jbr"

# el destino 'dispositivo' habla con la maquina por su IP de LAN
ip -4 addr show scope global | grep -oP 'inet \K[\d.]+' | head -1   # <- a lan.host
./gradlew :app:assembleDispositivoDebug

$HOME/Android/Sdk/emulator/emulator -avd Pixel_8 -no-window -no-snapshot &
$HOME/Android/Sdk/platform-tools/adb install -r \
  app/build/outputs/apk/dispositivo/debug/app-dispositivo-debug.apk
$HOME/Android/Sdk/platform-tools/adb shell am start -n com.bartolomeo.clinics.app/.MainActivity
```

> **En este entorno el emulador no llega a `10.0.2.2` desde la app** (sí desde
> el shell): la conexión se queda en timeout y el paquete ni siquiera llega al
> host. Por eso el guion usa el destino `dispositivo`, que habla con la IP de
> LAN. El destino `emulador` sirve en un emulador con ventana.

### 2. El recorrido

| Evidencia | Qué hacer | Qué tiene que verse |
|---|---|---|
| El registro | *Crear cuenta*, completar y *Registrarme* | "Cuenta creada para `<login>`" |
| La sesión | *Entrar* | la pantalla principal con las tres secciones abajo |
| La búsqueda | sección *Buscar*, con un filtro puesto | la lista de profesionales y el total |
| La ficha | tocar un profesional | su categoría, su estado y su agenda semanal |
| La disponibilidad | *Ver turnos disponibles* | los turnos, en la agenda de ese profesional |
| El retén | *Reservar* | "Turno reservado" con el turno y que el botón del teléfono aparezca |
| La confirmación | *Cargar el teléfono*, escribirlo y *Enviar* | "Reserva confirmada" y "Estado: CONFIRMED" |
| Las reservas | sección *Mis reservas* | solo las propias, con *Cancelar* |
| La cancelación | *Cancelar* | "Reserva cancelada." y el estado `CANCELLED` |
| La sincronización | sección *Sincronización* | "La copia está al día" con las dos versiones |

### 3. Lo que se puede comprobar desde atrás

Para el que quiera ver que no es una maqueta:

```bash
# el proceso de la reserva, con el identificador de la cátedra y el del pedido
docker exec clinics-booking-postgres psql -U booking_app -d clinics_booking -c \
  "select id, user_id, external_patient_id, status, catedra_process_id, request_event_id
   from reservation_process order by id desc limit 3;"

# la versión de la copia local del catálogo
docker exec clinics-sync-postgres psql -U postgres -d clinics_sync -c \
  "select version, source, applied_at from catalog_version order by version desc limit 3;"
```

## Compilar y ejecutar

```bash
export JAVA_HOME="$HOME/Facultad/android-studio/jbr"

# APK de depuración de un destino
./gradlew :app:assembleEmuladorDebug
./gradlew :app:assembleDispositivoDebug

# build completo: compila, lint y tests de los dos destinos
./gradlew clean build
```

Salida: `app/build/outputs/apk/<destino>/debug/app-<destino>-debug.apk`, por ejemplo
`app/build/outputs/apk/emulador/debug/app-emulador-debug.apk`.

### Emulador

```bash
# arrancar (headless, sin ventana)
$HOME/Android/Sdk/emulator/emulator -avd Pixel_8 -no-window -no-snapshot &

# instalar y abrir
$HOME/Android/Sdk/platform-tools/adb install -r app/build/outputs/apk/emulador/debug/app-emulador-debug.apk
$HOME/Android/Sdk/platform-tools/adb shell am start -n com.bartolomeo.clinics.app/.MainActivity
```

> **En un emulador sin ventana, la app no llega al host por `10.0.2.2`.** La
> conexión se queda en timeout y el paquete ni siquiera llega a la máquina
> (desde el shell del emulador sí llega: se comprueba con
> `adb shell 'toybox nc -w 3 10.0.2.2 8082'`). Con ventana funciona; sin
> ventana, usar el destino `dispositivo` con la IP de LAN.

## Tests

Viven en `shared/src/commonTest`, que es donde van a estar los de ViewModel y casos de uso:

```bash
./gradlew :shared:testAndroidHostTest
```

Ahora cubren el contrato del cliente HTTP contra un `MockEngine`: que un error del backend
llegue como excepción tipada con su `code`, que el interceptor inyecte el JWT de sesión, y que
los reintentos queden acotados (3 intentos ante un 5xx, 1 solo ante un 4xx).

También los dos ViewModel contra dobles de los puertos, sin HTTP y sin servidor: el de catálogo
(que se pida al aparecer la pantalla y no antes, los filtros, los errores y el estado de
sincronización) y el de la reserva (la clave de idempotencia, el teléfono, la espera de la
confirmación y la cancelación).

## Estado

M0 completo: toolchain, módulos, tema Material 3, cliente Ktor con manejo de errores
`problem+json` y el grafo de navegación con las diez pantallas del flujo.

M1 completo: formularios de sesión con el token guardado cifrado en el dispositivo, pantalla
principal con las tres secciones, búsqueda contra el catálogo local con los cuatro filtros,
ficha del profesional, disponibilidad, reserva completa con el teléfono y el resultado,
reservas propias con cancelación, y estado de la copia local.

El proceso completo se verificó contra los dos servicios de verdad y contra la cátedra:
registro, búsqueda, ficha, disponibilidad, retén, teléfono, confirmación por Kafka, listado,
cancelación y estado de sincronización.

El recorrido funcional y el guion de evidencia estan en esta README.

Las pruebas: 68 en verde, entre ellas las de los dos ViewModel con dobles de los puertos. Falta
el test de interfaz de los flujos principales: con Compose Multiplatform hace falta Robolectric en
el host de Android, y el source set `androidHostTest` del plugin de AGP no toma dependencias con el
DSL actual. El propio issue lo marca como complementario.

## Convenciones de commits

Los commits siguen [Conventional Commits](https://www.conventionalcommits.org/es/v1.0.0/):

```
tipo(ámbito): descripción
```

| Tipo | Para qué |
|---|---|
| `feat` | funcionalidad nueva |
| `fix` | corrección de defecto |
| `docs` | documentación |
| `test` | pruebas automatizadas |
| `refactor` | cambio sin alterar comportamiento |
| `chore` | tooling, configuración, dependencias |

**Ámbitos sugeridos en este repo**: app, kmp, infra, docs, adrs

Ejemplos:

```
    feat(app): agrega la pantalla de disponibilidad de turnos
    feat(kmp-android): permite HTTP claro solo en builds de desarrollo
    fix(app): no muestra acciones cuando el proceso ya expiró
```

Reglas adicionales:

- El tipo va en inglés (lo entienden las herramientas estándar); la descripción en español.
- La línea de asunto tiene máximo 72 caracteres y no termina en punto.
- Si un commit cierra una issue, se indica `Closes #N` en el cuerpo; si solo la menciona, `Refs #N`.
- Un `!` antes de los dos puntos (`feat(api)!:`) marca un cambio incompatible del contrato.
- Commits generados por Git (`Merge`, `Revert`, `squash!`, `fixup!`) se aceptan sin validar.

### Validación automática

El hook `scripts/git-hooks/commit-msg` rechaza los commits que no cumplen el formato.
Está versionado en este repo y se activa en cada clon con:

```bash
git config core.hooksPath scripts/git-hooks
```

Para saltearlo a propósito: `git commit --no-verify` (no se recomienda).
