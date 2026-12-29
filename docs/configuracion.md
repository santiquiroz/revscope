> 🇬🇧 [Read in English](en/configuration.md)

# Configuración

> Índice: [Vehículo](#vehículo) · [Alertas de audio y vibración](#alertas-de-audio-y-vibración) · [Alertas de voz por categoría](#alertas-de-voz-por-categoría) · [Alertas personalizadas por PID](#alertas-personalizadas-por-pid) · [Radares](#radares-de-velocidad) · [Combustible](#combustible) · [Inteligencia artificial](#inteligencia-artificial) · [Detección de caída](#detección-de-caída) · [Mapa](#mapa) · [Avisos en segundo plano](#avisos-en-segundo-plano) · [Muestreo OBD](#muestreo-obd) · [Servidor MCP](#servidor-mcp-red-local) · [Copia de seguridad](#copia-de-seguridad) · [PIDs personalizados](#pids-personalizados) · [Pico y placa](#pico-y-placa)
>
> Ver también: [Instalación](instalacion.md) · [Manual de usuario](manual-usuario.md) · [FAQ](faq.md) · [Desarrollo](desarrollo.md)

Esta página describe cada sección de la pestaña **Ajustes**, en el mismo orden en que aparecen en la app, con sus valores por defecto.

## Vehículo

| Opción | Qué hace | Default |
|---|---|---|
| Vehículo activo | Fila de navegación a Perfiles de vehículo — muestra el nombre del vehículo activo o "Ninguno" | — |
| Preguntar vehículo al inicio | Si está activo, la app pregunta qué vehículo usar cada vez que abre desde cero | Activado |
| Iniciar viaje automáticamente al moverse (Herramientas) | Con el adaptador conectado y sin viaje (tras **Finalizar viaje (seguir conectado)**), abre un viaje al sostener 10 km/h durante 5 s | Activado |

El perfil CAN, el modo de lectura (Estándar, Combinado o Solo bus) y la fuente de cada señal no están en Ajustes: son de cada vehículo y se eligen en su perfil, en la tarjeta **Datos del bus CAN** (ver [Manual → Datos del bus CAN](manual-usuario.md#datos-del-bus-can)). Un vehículo sin perfil CAN usa el modo Estándar. La fuente **GPS** de la velocidad es la misma preferencia que el chip OBD/GPS del velocímetro de Conducir.

## Alertas de audio y vibración

Dos interruptores generales antes de las categorías:

| Opción | Qué hace | Default |
|---|---|---|
| Alertas activas | Interruptor maestro — si está apagado, ninguna alerta sonará ni vibrará, sin importar las categorías | Activado |
| Voz (TTS) | Si está apagado, las alertas siguen sonando (tono/vibración) pero sin hablar el mensaje | Activado |

### Alertas de voz por categoría

Cada categoría se puede apagar sin afectar a las demás:

| Categoría | Qué anuncia | Default |
|---|---|---|
| Temperatura | Sobrecalentamiento del motor | **Activado** |
| Batería y carga | Voltaje bajo / problema de carga | **Activado** |
| Radares de velocidad | Solo al ir HACIA un radar registrado (rumbo GPS a ±60° del radar y acercándote) — cámaras atrás o en calles perpendiculares ya no suenan | **Activado** |
| Umbrales personalizados | Cualquier PID fuera del rango que definas en [Alertas personalizadas por PID](#alertas-personalizadas-por-pid) | **Activado** |
| Tiempos 0-100 y vueltas | Resultados de aceleración y vueltas en Modo Pista | **Activado** |
| Pico y placa al entrar a otra ciudad | Aviso al detectar por GPS que entraste a una ciudad con restricción vigente para tu placa | **Activado** |
| Anomalías inteligentes | Comportamientos anómalos detectados por el motor de inteligencia | Desactivado |
| Testigo del motor (MIL) | Cuando se encienda el testigo de check-engine en marcha | Desactivado |
| Zona roja | Aviso al acercarte a la línea roja (además del *shift light* visual) | Desactivado |
| Información local al cambiar de ciudad | Usa tu proveedor de IA con búsqueda web para avisar de eventos/cierres relevantes al llegar a un municipio nuevo | Desactivado |
| Pico y placa por IA en cualquier ciudad | Tu proveedor de IA (con búsqueda web) investiga la restricción vehicular de la ciudad donde estés — pico y placa, hoy no circula, rodízio… — y la guarda hasta que venza (cache local, ~1-2 consultas al mes) | Desactivado |

> 💡 "Información local" es la única categoría que consume tu proveedor de IA (con búsqueda web) cada vez que cambias de municipio — por eso viene apagada por defecto y su subtítulo en la app aclara el costo aproximado. No está disponible con el proveedor "Compatible OpenAI" genérico (LM Studio, etc.) porque no ofrece búsqueda web administrada.

Debajo de las categorías hay tres campos numéricos y un botón **Guardar alertas**:

| Campo | Uso |
|---|---|
| Temp máx °C | Umbral de sobrecalentamiento (60-150°C válido) |
| Volt mín | Umbral de voltaje bajo (8-15V válido) |
| Zona roja RPM | RPM de la línea roja — también controla el *shift light* visual del panel de Conducir (3000-20000 RPM válido) |

## Alertas personalizadas por PID

Editor de texto con un arreglo JSON de umbrales sobre cualquier parámetro:

```json
[{"pid":"0A","min":200,"nombre":"Presión de combustible"}]
```

Cada objeto acepta `pid`, `min` y/o `max` (omite el que no quieras vigilar) y `nombre` (el texto que se anuncia). Para sensores propietarios del fabricante (por ejemplo, presión de llantas si tu vehículo la expone), primero define el [PID personalizado](#pids-personalizados) por Modo 22 y luego crea aquí su alerta. Botón **Validar y aplicar**.

## Radares de velocidad

Descarga los radares en 50 km a la redonda de tu ubicación actual, combinando dos fuentes:

| Fuente | Qué aporta |
|---|---|
| OpenStreetMap | Radares reportados por la comunidad |
| ANSV (registro oficial) | Radares fijos oficiales de la Agencia Nacional de Seguridad Vial |

Se actualiza **una vez por semana automáticamente** y funciona sin conexión después de la primera descarga. El botón **"Descargar radares de mi zona"** dispara una descarga manual inmediata; debajo aparece el conteo total y por fuente una vez completada.

Además, durante un viaje la app detecta cuando te alejas **más de 35 km** del centro de la última descarga (por ejemplo, un viaje Medellín → Bogotá) y **re-descarga sola** los radares alrededor de tu nueva posición — silencioso, con reintento cada 30 minutos si no hay señal de datos. El refresco semanal sigue a ese nuevo centro automáticamente. Fuera de Colombia solo aplica la fuente OpenStreetMap.

El campo **Radio de aviso (m)** controla a qué distancia suena la voz al acercarte a un radar (100-1000 m, default 250 m). Menos metros = avisos más puntuales y menos parloteo en ciudad; el círculo rojo del mapa dibuja exactamente ese radio.

## Sonido de motor

Simulador estilo SoundRacer sin comprar el adaptador: sintetiza en tiempo real el sonido de un motor siguiendo las RPM reales del OBD2 y lo saca por los parlantes del teléfono, el estéreo del carro o el intercomunicador del casco (Bluetooth).

- **Sonido de motor al conducir** — apagado por defecto; solo suena con telemetría OBD conectada.
- **Pack de sonido** — deportivos (V8 muscle, V10 F1, V12 GT) y graciosos (motor flatulento, podracer, arcade 8-bit).
- **Volumen (0-100)** — con botón **Guardar volumen**; el cambio de pack aplica al instante.

No usa grabaciones: todo es síntesis procedural, así que el tono sigue tus RPM sin cortes ni loops.

## Combustible

Tres campos numéricos, uno por tipo de combustible, usados para estimar el costo de cada viaje según el tipo de combustible configurado en el vehículo activo:

| Campo | Default (COP/galón) |
|---|---|
| Precio galón corriente | 16.000 |
| Precio galón extra | 20.000 |
| Precio galón diésel / ACPM | 10.500 |

> No existe hoy una fuente oficial en línea vigente en datos.gov.co para precios de combustible por municipio — los tres valores se ajustan manualmente según tu estación. Botón **Guardar precios**.

## Inteligencia artificial

Función opcional que explica códigos de falla, alimenta el Mecánico IA y — si el proveedor lo soporta — el aviso de información local. Sin API key, esas funciones simplemente no ofrecen explicación de IA.

| Proveedor | Modelo por defecto | Búsqueda web |
|---|---|---|
| Claude (Anthropic) | `claude-haiku-4-5-20251001` | Sí |
| OpenAI | `gpt-5-mini` | Sí |
| Gemini (Google) | `gemini-2.5-flash` | Sí |
| Compatible OpenAI (LM Studio, DeepSeek, Groq, OpenRouter…) | según tu servidor | No |

Campos:
- **Proveedor de IA**: menú desplegable con las cuatro opciones de la tabla.
- **API key**: campo tipo contraseña — cambia de valor según el proveedor elegido (cada proveedor guarda su propia llave cifrada en el dispositivo).
- **Modelo**: opcional; si lo dejas vacío usa el default de la tabla.
- **Base URL**: solo aparece con "Compatible OpenAI" — apunta a tu servidor, por ejemplo `https://api.deepseek.com/v1`. Android bloquea `http://` hacia cualquier equipo que no sea el propio teléfono (solo se permiten `localhost`, `127.0.0.1` y `10.0.2.2` del emulador), así que un LM Studio u Ollama de tu PC **no** funciona con `http://<ip-del-pc>:1234/v1`: publícalo por `https` (un proxy inverso con certificado) o por un túnel que termine en `https`. Si lo intentas por `http`, **Probar conexión** lo avisa con un mensaje explícito en vez de un error genérico.

Botones **Guardar configuración de IA** y **Probar conexión** (hace una llamada mínima y muestra si respondió correctamente).

## Detección de caída

Pensada para motociclistas. Está **desactivada por defecto**.

**Requisitos:**
- Teléfono de contacto de emergencia guardado.
- Permiso de envío de SMS (`SEND_SMS`) y, en Android 13+, de notificaciones — la app los pide en el momento de activar el interruptor si faltan.
- Una sesión activa grabando (OBD o [viaje GPS](manual-usuario.md#conducir)): el detector se alimenta de las muestras de movimiento y velocidad del servicio de grabación, así que **sin un viaje en curso no hay vigilancia**.

**Cómo funciona:**
1. Se detecta un impacto cuando se cumplen **las tres** condiciones: la aceleración total supera **6G**, la componente **horizontal** de ese pico supera **2.5G**, y la velocidad venía siendo mayor a **20 km/h** en los 5 segundos anteriores. La exigencia horizontal es la que distingue un choque (convierte la velocidad en deceleración hacia adelante o al costado) de un golpe del camino: un **resalto o un hueco tomado rápido es un pico casi puramente vertical** y ya no dispara nada. Por encima de **12G** se acepta el impacto sin exigir componente horizontal, porque ningún resalto explica ese pico.
2. Tras el impacto, la velocidad debe **colapsar a inmovilidad dentro de 8 segundos** — un choque real detiene la moto de inmediato. Si sigue rodando pasado ese plazo, se descarta el impacto: una parada posterior (semáforo, parqueo) ya no se reinterpreta como el desenlace de ese golpe.
3. Si el vehículo queda inmóvil (velocidad menor a 3 km/h y aceleración por debajo de 1.3G) durante **30 segundos sostenidos**, se dispara la alarma. Si detecta movimiento normal después del golpe (por ejemplo, seguiste rodando a más de 10 km/h), lo interpreta como falso positivo y vuelve a vigilar sin avisar nada.
4. Se muestra una notificación de pantalla completa con alarma sonora y una cuenta regresiva de **60 segundos** con el botón **"ESTOY BIEN"**. Además, la cuenta regresiva **se anuncia por voz y vibración** cada 10 segundos: la voz sale por el stream de media, que es el que llega al **intercomunicador del casco** por Bluetooth, para que puedas cancelarla con el celular en el bolsillo. Ese aviso hablado **ignora a propósito** el interruptor maestro de alertas y las categorías de voz — es el único canal por el que te enterás mientras rodás.
5. Si nadie responde a tiempo, se envía un **SMS** (partido en varios mensajes si es largo) al contacto de emergencia con tu última ubicación conocida: *"RevScope: posible caida detectada (‹vehículo›). Ubicacion: https://maps.google.com/?q=lat,lon"*.

Campos y controles: **Teléfono de emergencia** + botón **Guardar teléfono**, interruptor **Activar detección de caída**, y botón **"Probar (sin enviar SMS real)"** que simula la alarma completa sin enviar ningún mensaje.

> ⚠️ Esta función es un apoyo adicional, no un sistema de emergencias certificado: depende de que haya una sesión de grabación activa, de la señal GPS/celular en el momento del incidente, y de umbrales fijos que pueden no cubrir todos los tipos de caída o accidente. No sustituye el sentido común ni el equipo de protección al conducir.

## Mapa

El motor de mapas es **MapLibre** (open source, sin API key). Reemplazó a osmdroid, que su autor archivó en noviembre de 2024.

De dónde salen los tiles, en cascada — el primero que esté disponible gana:

| Tier | Origen | Funciona sin red |
|---|---|---|
| 1 | Archivo `colombia.pmtiles` en el almacenamiento del dispositivo | **Sí** |
| 2 | `revscope-server` sirviendo el mismo archivo | No |
| 3 | Tiles ráster de OpenStreetMap | No |
| 4 | Solo fondo — el mapa queda vacío pero la pantalla sigue dibujando tu ruta, radares y huecos | — |

Hoy aplica el tier 3: son los mismos tiles que servía osmdroid. Los tiers 1 y 2 se activan cuando exista el extracto vectorial de Colombia; ahí el modo nocturno pasa a ser un estilo oscuro de verdad en vez de la aproximación actual (bajar brillo y saturación).

> El servidor **no** es un requisito. Sin él, y sin red, la app sigue funcionando en todo lo demás: telemetría, avisos de radar por voz, detección de caída y pico y placa viven de la base de datos local.

## Avisos en segundo plano

El aviso diario **"Vehículo al día"** (pico y placa de hoy, documentos por vencer en 30/15/7/1/0 días) sale a las **5:30am** hora de Colombia, sin necesidad de abrir la app.

Lo dispara una **alarma del sistema** que atraviesa el modo Doze, y se reagenda sola tras cada disparo, al reiniciar el celular y al actualizar la app. El trabajo periódico de WorkManager quedó como red de seguridad; el aviso se deduplica por día calendario, así que nunca llega dos veces.

Dos ajustes del sistema pueden retrasarlo, y la sección muestra el estado de cada uno con ✓ o ✗:

| Ajuste | Efecto si falta |
|---|---|
| **Alarmas exactas** (Android 12+) | El aviso cae a una alarma inexacta: llega igual, pero con hasta una hora de margen. El botón **"Permitir alarmas exactas"** abre el ajuste del sistema. |
| **Optimización de batería** | Samsung puede "dormir" la app y retrasar o saltarse el aviso. El botón **"Optimización de batería"** abre la lista del sistema para marcar RevScope como *sin restricciones*. |

El botón **"Probar aviso (15 s)"** agenda el aviso real dentro de 15 segundos por la misma cadena que usa el disparo diario — sirve para comprobar en el propio celular que llega, sobre todo después de conceder alguno de los dos permisos.

> Si el aviso solo aparece **al abrir la app**, es justo el síntoma de que el sistema está postergando el trabajo en segundo plano: revisa los dos ajustes de arriba.

## Servidor MCP (red local)

Expone el estado de tu vehículo a asistentes de IA de escritorio (Claude Desktop, LM Studio…) conectados a la misma red WiFi, usando el protocolo [MCP](https://modelcontextprotocol.io) (Model Context Protocol) sobre HTTP. **Apagado por defecto.**

Al activar el interruptor **"Servidor MCP activo"** aparecen la URL (con tu IP local, puerto `8765`) y un token generado automáticamente, ambos copiables con un botón.

Configuración de ejemplo para Claude Desktop (`claude_desktop_config.json` o el equivalente de tu cliente MCP):

```json
{
  "mcpServers": {
    "revscope": {
      "type": "streamable-http",
      "url": "http://192.168.1.20:8765/mcp",
      "headers": {
        "Authorization": "Bearer <tu-token>"
      }
    }
  }
}
```

Herramientas (*tools*) de lectura, siempre disponibles con el servidor activo:

| Tool | Qué devuelve |
|---|---|
| `get_estado` | Estado actual del vehículo: conexión, viaje (`grabando` / `sin_viaje` / `sin_enlace`), muestreo (preset y si hay captura rápida), permisos del MCP, perfil activo y lecturas en vivo con su edad en ms. Es una **foto**: la frecuencia con la que la ves la ponen tus llamadas, no el adaptador. Para ver un sensor a alta tasa usa `iniciar_captura` + `get_captura` |
| `get_viajes` | Últimos viajes del vehículo activo con sus estadísticas (distancia, velocidad, eco score) |
| `get_viaje_detalle` | Detalle agregado de un viaje puntual por su id (distancia, velocidad, RPM máxima, temperatura máxima del motor en `tempMotorMaxC` —null si el viaje no tiene lecturas del PID 05—, combustible, lanzamientos) |
| `get_chequeo_salud` | Último chequeo de salud del vehículo — hallazgos por área con su nivel (OK/ATENCION/FALLA). Desde el formato 2 (`formato: 2`) trae también `metricas`: ajustes `stft`/`ltft` y `correccionTotal` en %, `voltaje` con `motorEncendido`, `ect`, monitores completos/totales y los códigos (`dtcs`, con `dtcsLeidos: false` si la lectura falló). Los chequeos anteriores (formato 1) se siguen leyendo, sin métricas |
| `get_dtc` | Códigos de falla leídos en vivo: activos (03), pendientes (07), permanentes (0A), testigo MIL, conteo según la ECU y freeze frame con el DTC que lo guardó. **Funciona durante o después de un viaje sin cortar la conexión**: el sondeo se pausa solo mientras dura la lectura. Argumentos opcionales: `modos` (`["activos","pendientes","permanentes"]`), `freeze_frame` (por defecto `true`) e `incluir_crudo` (respuesta cruda del ECU por comando). Caché de 10 s por combinación de argumentos y como mucho una lectura al ECU cada 5 s. Con una sesión del Taller abierta, cada lectura real (no la de caché) queda en su línea de tiempo con origen MCP |
| `get_guia_dtc` | Guía local de un código (`{"codigo": "P0122"}`), sin adaptador: título SAE J2012, urgencia, causas probables en orden, verificaciones numeradas con la prueba guiada, la plantilla de multímetro o el borrado que corresponde (`accion`: `PRUEBA:TPS_BARRIDO`, `MULTIMETRO:TPS`, `DTC:BORRAR`…) y notas de moto. La base trae unos 45 códigos genéricos P0 (MAP, IAT, ECT, TPS P0120-P0124, O2 B1S1, mezcla, inyector, bomba, encendido, CKP, velocidad, ralentí, voltaje y ECU) con la etiqueta «Orientación general, no es el procedimiento del fabricante»; los valores de referencia se marcan como típicos. Si el código no está, devuelve su estructura SAE (sistema P/C/B/U, genérico o del fabricante y subsistema); un código del fabricante nunca recibe una descripción inventada |
| `get_sesion_taller` | Sesión de diagnóstico del Taller, sin adaptador: la abierta del vehículo activo o la de `sesion_id`. Trae síntomas, notas, `codigosActuales` (de la lectura, borrado o chequeo más reciente), la `comparacion` contra el chequeo de salud anterior a la sesión (código nuevo = FALLA; ajustes ±5 pp y voltaje ±0,5 V son umbrales típicos editables y cada fila dice su origen), las `pruebasSugeridas` con su motivo («por P0122 y «Se ahoga al acelerar»») y la línea de tiempo paginada (`desde_evento`, `max_eventos` hasta 50; con `incluir_payload` trae el crudo del ECU, las métricas y las series reducidas, hasta 5 eventos por página) |
| `get_prueba_guiada` | Estado de la prueba guiada del Taller: precondiciones con qué hacer si alguna falla, paso actual (`paso` de `total`, instrucción, `fase` `POSICIONANDO`/`SOSTENIENDO`/`GRABANDO` y `restanteMs`) con el valor en vivo del sensor, y al terminar el veredicto: patrón (p. ej. `SENAL_BAJA_TODO_EL_RECORRIDO`, `SE_APAGA` en el mínimo, `SALTOS_ECT` en el arranque, `ADAPTADOR_REINICIADO` o `SOBRECARGA` en la batería y `MAP_BAJO` o `NO_CONCLUYENTE` en el MAP, con la referencia barométrica usada y su origen), interpretación «compatible con…», siguiente paso, tabla por paso en % y V, comprobaciones con su banda y origen («Típico (editable)», «Fuente: …» o «Editado por ti»), cortes, saltos y zonas muertas, y la tasa medida (bajo 8 Hz las detecciones se marcan de baja confianza). También dice si quedó guardada en la sesión |
| `get_mantenimiento` | Ítems de mantenimiento configurados y kilómetros restantes para cada uno |
| `get_documentos` | Estado de documentos del vehículo activo: SOAT, tecnomecánica, pico y placa, seguro y licencia |
| `get_muestreo` | Preset del sondeo normal, si hay captura rápida activa (y su límite de Hz si la frenan las salvaguardas), tasa medida por PID, peticiones/s, latencia p50/p95, qué la limita y el adaptador (nombre, versión ELM, protocolo) |
| `get_captura` | Muestras de la captura rápida desde un cursor: `capturaId`, `desde_seq` (0 al inicio, luego `seqSiguiente`), `max` (hasta 2000) y `pids` opcional. Devuelve series por PID con `t_ms` (relativo al inicio) y `v`, más `perdidas` > 0 si el cursor quedó fuera del búfer. Consultando cada 1-2 s recibes **todas** las muestras capturadas entre una llamada y la siguiente. Sigue respondiendo después de detener la captura, mientras esté en memoria |
| `get_info_ecu` | Identificación de la ECU (modo 09): VIN, calibraciones de software (CALID), CVN, nombre de la ECU, protocolo (`AT DPN`) y voltaje del adaptador. Cada dato es independiente: si uno no responde queda en `null` y sale en `errores` |
| `get_mode06` | Resultados de las pruebas a bordo (modo 06): contadores de fallo de encendido, catalizador, sondas O2, con valor, mínimo, máximo y si pasa. Si la ECU no lo soporta lo dice (`soportado: false`) |
| `descubrir_modulos` | Sondea los headers CAN de 11 bits candidatos (7E0–7E7 y direcciones propietarias comunes) y dice cuáles contestan y con qué header de respuesta. Solo en protocolos CAN 11 bits (6 y 8) |
| `leer_did` | Lee hasta 32 identificadores de fabricante (UDS `22`, `{"dids": ["F190","F187"]}`) del motor o de un módulo (`header` de 3 hex). Cada DID trae la respuesta positiva con sus bytes y su texto ASCII, o la negativa con su significado (p. ej. `31` fuera de rango = DID inexistente). Sirve para explorar datos propietarios, como el modo de manejo de la TVS |
| `comando_lectura` | Un comando de diagnóstico de **solo lectura** (`comando`, `header` opcional): servicios `01 02 03 06 07 09 0A 19 1A 21 22 23 24` y `AT RV`/`AT DPN`/`AT I`. Todo lo demás se rechaza, incluido el control de sesión (`10`) y el *tester present* (`3E`), que cambian el estado de la ECU y van por `comando_escritura`. Las respuestas de modo 01 vuelven decodificadas con su nombre y unidad |
| `get_catalogo` | Catálogo de operaciones de fabricante (DIDs propietarios, escrituras y rutinas) filtrable por `marca`, `modelo`, `tipo` y `texto`. Ver [Catálogo de fabricante](#catálogo-de-fabricante) |
| `leer_catalogo` | Ejecuta una entrada de lectura del catálogo por su `id` y aplica su fórmula: devuelve valor, unidad, bytes crudos, si está verificada y su fuente |
| `get_registro_escrituras` | Auditoría de las últimas escrituras (`n`, hasta 100): qué tool, a qué módulo, qué comandos, si se autorizó con un toque, con el bypass, se rechazó o no tuvo respuesta, y qué contestó la ECU |
| `listar_capturas_can` | Capturas CAN guardadas (del modo escucha por MCP y de la **Captura CAN de ruta** de la app), de la más nueva a la más antigua, con sus metadatos: protocolo, duración, tramas, desbordes, huecos, `origen` (`mcp` o `app`) y `muestrasGps` (0 si no tiene GPS) |
| `leer_captura_can` | Una página de tramas de una captura en formato candump (`id`, `desde`, `limite` de 1 a 1000, 500 por defecto) con los mismos metadatos, incluidos `origen` y `muestrasGps` |
| `leer_gps_captura_can` | Una página de las muestras GPS de una captura de ruta (`id`, `desde`, `limite` de 1 a 1000, 500 por defecto): `{id, total, desde, muestras: [{tMs, velocidadKmh, precisionM, rumboGrados}]}`. `tMs` es relativo al inicio de la captura, igual que las tramas; un dato que el GPS no dio sale `null`. Nunca trae latitud ni longitud (no se guardan). Error si la captura no existe o no tiene GPS |

Herramientas de control, **apagadas por defecto** (el interruptor se llama «Permitir control desde MCP (viaje, muestreo, captura)»). Solo aparecen en `tools/list` si activas sus permisos en **Ajustes → Avanzado y diagnóstico → Servidor MCP**; si un cliente las llama sin permiso recibe un error que dice dónde activarlas. Estos permisos **no viajan en la copia de seguridad**: restaurar nunca concede control remoto.

| Tool | Permiso | Qué hace |
|---|---|---|
| `finalizar_viaje` | Permitir control desde MCP | Cierra el viaje en curso (queda en el historial con sus estadísticas) y deja el adaptador conectado: el sondeo sigue y `get_dtc` responde. Idempotente: sin viaje no hace nada |
| `iniciar_viaje` | Permitir control desde MCP | Abre un viaje nuevo sobre el adaptador ya conectado. Falla si no hay adaptador o ya hay un viaje grabando |
| `set_muestreo` | Permitir control desde MCP | Cambia el preset del sondeo normal: `estandar_2s`, `1s`, `500ms`, `250ms` o `maximo` (ver [Muestreo OBD](#muestreo-obd)) |
| `iniciar_captura` | Permitir control desde MCP | Arranca la captura rápida de 1 a 6 PIDs de modo 01 (`pids: ["49","4A","11"]`), con `duracion_s` de 1 a 600 (60 por defecto). Devuelve el `capturaId`, los PIDs aceptados y no soportados, cómo se agrupan por petición (`lotes`) y las técnicas que el adaptador aceptó |
| `detener_captura` | Permitir control desde MCP | Detiene la captura y vuelve al muestreo normal. Devuelve n, Hz, mín, máx y media por PID, latencia p50/p95, el motivo de fin y la ruta del CSV en el teléfono |
| `iniciar_sesion_taller` | Permitir control desde MCP | Abre una sesión de diagnóstico para el vehículo activo con `sintomas` (claves como `SE_APAGA_AL_SOLTAR`; las que no reconoce vuelven en `sintomasIgnorados`), `sintomas_texto`, `notas` y `titulo` opcionales. Toma como base el último chequeo de salud anterior y devuelve las pruebas sugeridas. Si ya hay una abierta la respeta, salvo `cerrar_anterior: true` |
| `agregar_nota_taller` | Permitir control desde MCP | Agrega una nota con hora (`texto`, hasta 2 000 caracteres) a la sesión abierta, p. ej. una medición a mano o lo que se vio en el conector |
| `registrar_medicion` | Permitir control desde MCP | Anota en la sesión abierta una medición del multímetro: `plantilla` (`TPS`, `MAP`, `ECT`, `IAT`, `INYECTOR` o `BATERIA`), `funcion` del cable (`REF_5V`, `MASA`, `SENAL`, `ALIMENTACION_12V` para los bornes, `OTRO` para la bobina del inyector), `condicion` (`CERRADO`/`MEDIO`/`FONDO` en el TPS, `CONTACTO` en MAP, ECT e IAT, `DESCONECTADO` en el inyector, `CONTACTO`/`ARRANQUE`/`CARGA` en la batería), `valor` y `unidad` (V por defecto; ohmios en el inyector). Devuelve el veredicto de la celda contra su banda con el origen («Típico (editable)», «Fuente: …» o «Editado por ti»; la posición media del TPS no tiene banda fija y solo debe quedar entre cerrado y a fondo), el color del cable si el modelo tiene su cableado guardado (si no, la plantilla genérica sin colores), las celdas que faltan y el veredicto acumulado con todo lo medido de esa plantilla en la sesión, p. ej. «Referencia y masa correctas; señal baja en todo el recorrido». Si en la sesión hay un barrido del TPS terminado, compara con lo que recibió la ECU (±0,1 V típico en cerrado y a fondo): «la ECU recibe lo mismo» o «apunta al cableado o al conector del lado de la ECU» |
| `iniciar_prueba_guiada` | Permitir control desde MCP | Arranca una prueba guiada (`tipo`): `TPS_BARRIDO`, barrido del acelerador con el motor apagado y el contacto puesto, en 5 pasos (cerrado, medio, a fondo, cerrado otra vez y un barrido lento de 8 s); `MINIMO_RETORNO`, con el motor encendido y en neutro, 45 s de mínimo y 3 retornos desde ~3 000 rpm (deriva, oscilación, apagones, TPS de ralentí, valle y tiempo de retorno); `ARRANQUE_FRIO`, contacto 10 s, arranque (intentos y tiempo) y calentamiento hasta 60 °C (arranque tibio etiquetado si motor y aire difieren 5 °C o más, perfil del mínimo rápido y saltos de la temperatura); `BATERIA_CARGA`, ráfaga de `AT RV` con el contacto 10 s, el arranque 8 s, el mínimo 15 s y rpm altas 10 s (reposo, valle, carga y sobrecarga contra bandas típicas, el reinicio del adaptador al arrancar como hallazgo y el desfase de calibración del vehículo si se guardó); `MAP_BARO`, 10 s con el contacto: el MAP contra la barométrica del PID 33, el barómetro del teléfono o la altitud GPS (estimada), con ±3 kPa típico más la incertidumbre de la fuente. Verifica antes las precondiciones de cada prueba (adaptador, motor apagado o encendido, moto detenida, PID disponible; la caja en neutro y el motor tibio salen como aviso); si algo falla no arranca y dice qué hacer. `voz` (por defecto `true`) guía cada paso por voz en el teléfono, y `vref_v` fija la referencia medida con el multímetro para pasar el % a voltios (5,0 V típico). Corre sobre la captura rápida (la de batería, sobre una ráfaga de `AT RV` que comparte con ella el turno de una captura a la vez): una prueba a la vez y no con una captura manual activa. Si la moto se mueve se cancela; si se pierde el enlace queda fallida y se puede repetir, salvo en el arranque de la de batería, donde se analiza lo capturado como «adaptador reiniciado». El resultado, con el CSV, queda en la sesión de taller abierta |
| `avanzar_prueba_guiada` | Permitir control desde MCP | Equivale a tocar «Listo»: con el acelerador ya en la posición del paso, arranca su cuenta regresiva de 5 s. En el arranque y el calentamiento del arranque en frío equivale a «Terminar». El barrido lento y los pasos del mínimo graban solos |
| `cancelar_prueba_guiada` | Permitir control desde MCP | Cancela la prueba en curso y vuelve al muestreo normal; no anota nada en la sesión |
| `borrar_dtc` | Permitir borrar códigos desde MCP (exige también el anterior) | Borra los códigos (modo 04) y relee los activos antes y después. Exige `confirmar: "BORRAR"`, el vehículo **detenido** (velocidad 0 con una lectura de menos de 2 s) y tu **toque en la notificación** (o el bypass, ver [Escrituras de taller](#escrituras-de-taller)). Si la ECU responde `7F 04 22` (condiciones no correctas, típico con el motor encendido) lo informa. Deja un aviso en el teléfono. **Reinicia los monitores de readiness**: la revisión técnico-mecánica puede rechazar el vehículo hasta completar ciclos de manejo |
| `guardar_en_catalogo` | Permitir control desde MCP | Guarda o actualiza en tu catálogo una operación descubierta en el vehículo (p. ej. un DID hallado con `leer_did`): `entrada` con `id`, `marca`, `tipo`, `pasos`, `descripcion` y opcionales, y `verificado` (solo `true` si se comprobó en el vehículo). Se valida antes de guardar |
| `borrar_dtc_modulo` | Permitir escrituras de taller desde MCP | Borra los códigos de **un módulo** por su header (UDS `14 FF FF FF` o el `grupo` dado), p. ej. ABS o carrocería, a donde el modo 04 no llega |
| `reiniciar_ecu` | Permitir escrituras de taller desde MCP | Reinicia la ECU o un módulo (UDS `11`): `tipo` `suave` (03, por defecto), `apagado_encendido` (02) o `duro` (01); `header` por defecto `7E0`. Exige **motor apagado** con el contacto puesto. Que no responda es normal si se reinició |
| `prueba_a_bordo` | Permitir escrituras de taller desde MCP | Modo 08: sin `tid` lista las pruebas soportadas (`08 00`, sin pedir confirmación); con `tid` (y `datos` opcionales) la ejecuta. Casi ningún vehículo lo implementa, y lo dice |
| `ejecutar_catalogo` | Permitir escrituras de taller desde MCP | Ejecuta una escritura o rutina del catálogo por su `id`. La notificación dice el riesgo y si la entrada está **SIN VERIFICAR**; si el riesgo no es bajo exige motor apagado |
| `comando_escritura` | Permitir escrituras de taller desde MCP | Secuencia libre de 1 a 10 comandos (`pasos`) a un módulo (`header` opcional) con una `descripcion` que ves en la notificación: control de sesión, acceso de seguridad `27`, escritura `2E`, control de actuadores `2F`, rutinas `31`, reinicio `11`, borrado `14`… Se detiene en el primer paso sin respuesta positiva y dice cuál falló. **La programación/flasheo (`10 02`, `34`–`38`, `3D`) está bloqueada siempre**: un ELM327 por Bluetooth no flashea de forma confiable y un corte a mitad deja el módulo inservible |

### Escrituras de taller

Toda escritura del MCP (`borrar_dtc` y las de «Permitir escrituras de taller desde MCP») pasa por el mismo camino:

1. **Guardas físicas**, que nada salta: adaptador conectado y vehículo **detenido** (velocidad 0 con una lectura de menos de 2 s); `reiniciar_ecu` y las rutinas de catálogo de riesgo medio o alto exigen además **motor apagado** (RPM 0 reciente).
2. **Bloqueo de flasheo**: `10 02`, `34`–`38` y `3D` se rechazan siempre.
3. **Tu toque**: el teléfono muestra una notificación «La IA pide escribir en el vehículo» con la acción, el módulo y los comandos exactos, y los botones **Permitir** / **Rechazar** (deslizarla también rechaza). Sin respuesta en 45 s se cancela. Si las notificaciones de RevScope están desactivadas, la escritura se rechaza y la tool lo dice.
4. **Registro**: cada intento queda en la auditoría (`get_registro_escrituras`), con quién lo autorizó y qué respondió la ECU.

**Saltar confirmaciones (bypass)**: aparece debajo del interruptor de escrituras y pide confirmar con una advertencia. Con el bypass encendido las escrituras se ejecutan sin preguntarte (las guardas y el bloqueo de flasheo siguen); la notificación del servidor dice «BYPASS: escrituras sin confirmación». Vive solo en memoria: **se apaga solo al detener el servidor MCP**, al perder el WiFi o al cerrar la app.

### Catálogo de fabricante

`get_catalogo` reúne operaciones específicas de marca que no están en el estándar OBD:

- **Incluido en la app** (`catalogo_propietario.json`): 467 lecturas (461 de fuentes públicas, todas `verificado: false`, más 6 medidas en una Apache RTR 160 4V 2024). 263 son del PCM y la caja del Mazda CX-30 (vida de aceite, dilución, elongación de cadena, fallos de encendido por cilindro…, capturadas en buena parte en el Mazda3), 198 son genéricas de Renault y Nissan, sin confirmación para el Kardian ni el March, y 6 fueron medidas en una Apache RTR 160 4V 2024 (odómetro por DID 0x0178 y contadores; ver catálogo). No hay escrituras o rutinas públicas de ninguna de estas marcas. El detalle está en [catalogo-propietario-fuentes.md](catalogo-propietario-fuentes.md).
- **Tu catálogo**: lo que guardes con `guardar_en_catalogo` (o la IA, con el permiso de control). Si un `id` coincide con uno incluido, gana el tuyo.

Para descubrir datos propietarios en tu vehículo: `descubrir_modulos` → `leer_did` sobre rangos de DIDs → `guardar_en_catalogo` lo que responda con sentido. Las lecturas no piden confirmación; las escrituras y rutinas (`ejecutar_catalogo`, `comando_escritura`) sí.

De las entradas incluidas, 461 derivan de [OBDb](https://github.com/OBDb) y 6 de TVS Apache fueron medidas con RevScope el 2026-12-28. Todas se distribuyen bajo **CC-BY-SA-4.0** (el archivo de datos; el código de RevScope sigue en Apache-2.0).

**Seguridad**: el servidor solo se enlaza a tu IP de **WiFi** (nunca datos móviles) y un vigilante interno revisa cada 60 segundos que esa IP siga siendo la misma — si cambias de red o pierdes el WiFi, se apaga solo. Actívalo únicamente en redes de confianza (tu casa, tu taller).

## Muestreo OBD

**Ajustes → Avanzado y diagnóstico → Muestreo OBD.** Controla cada cuánto se leen los sensores en el uso normal (todos los PIDs a la vez). La regla es `intervalo = mín(intervalo base del grupo, preset)`:

| Preset | RPM, velocidad, mariposa | Carga, refrigerante, MAF, MAP, torque | Temperaturas, trims, O2, consumo | Taller | Nota |
|---|---|---|---|---|---|
| **Estándar (2 s)**, por defecto | 100 ms | 500 ms | 2 s | 1 s | Igual que hasta v1.19 |
| 1 s | 100 ms | 500 ms | 1 s | 1 s | |
| 500 ms | 100 ms | 500 ms | 500 ms | 500 ms | |
| 250 ms | 100 ms | 250 ms | 250 ms | 250 ms | Más batería y calor |
| Máximo | sin espera | sin espera | sin espera | sin espera | El adaptador fija la tasa real: más batería y calor. Se frena solo (ver abajo) |

Son intervalos objetivo: el intervalo cuenta desde el inicio de cada ciclo, así que la duración de las peticiones ya no se suma, pero todos los grupos comparten un canal serie de una sola vía (cada petición por Bluetooth tarda unos 30-150 ms) y el adaptador pone el techo. Con la pantalla del teléfono apagada los intervalos se estiran (×5, ×3 y ×2) para ahorrar batería, **salvo** que un cliente MCP haya llamado alguna tool en los últimos 60 s. Tras un `BUFFER FULL` del adaptador los intervalos se duplican (hasta ×8) y vuelven a la mitad cada 30 s sin eventos. En **Máximo** esas dos reglas parten de los intervalos del preset 250 ms (sin espera no hay nada que duplicar ni estirar): tras un `BUFFER FULL` o con la pantalla apagada sin cliente MCP, Máximo se comporta como 250 ms con sus factores. Además, cada 5 s revisa el teléfono con las mismas reglas de la captura rápida: con calor moderado o batería por debajo de 30 % sin cargar baja a 250 ms, y con el teléfono muy caliente o la batería por debajo de 15 % sin cargar vuelve a los intervalos de Estándar (2 s), hasta que la condición pase.

**Captura rápida.** Para ver uno o pocos sensores a la tasa de un escáner profesional (por ejemplo el pedal del acelerador, PIDs `49`/`4A`, junto con la mariposa `11`) está **Taller → Sensores → Captura rápida** (botón de la barra superior) o las tools `iniciar_captura` / `get_captura` / `detener_captura` del MCP:

- Sondea solo de 1 a 6 PIDs elegidos; los demás gauges quedan en pausa mientras dura. Sigue leyendo el refrigerante cada 5 s (alerta de sobrecalentamiento) y el voltaje cada 10 s.
- Técnicas, cada una se omite si el adaptador responde `?`: varios PIDs por petición en CAN (3 PIDs de 1 byte caben en una trama), sufijo de número de respuestas (`01 49 4A 11 1`), direccionamiento físico al ECM (`AT SH 7E0` + `AT CRA 7E8`, solo CAN 11-bit), `AT AT 2` y lectura de baja latencia del Bluetooth. Todo se revierte al terminar, también si se pierde el enlace. Como al detener casi siempre queda una petición cortada a mitad, antes de revertir se resincroniza con el adaptador y cada comando se reintenta si no responde `OK` (por ejemplo `STOPPED`); si aun así el filtro al ECM no se pudo quitar, la siguiente lectura de DTC lo vuelve a intentar antes de empezar. Una lectura de DTC durante la captura se hace con el header funcional y la captura sigue después.
- Muestra la **tasa medida** (Hz por PID, peticiones/s, latencia p50/p95 y qué la limita). No promete una cifra: depende del adaptador, del protocolo y de la ECU. Como referencia no verificada, un adaptador ELM genuino por Bluetooth clásico en CAN 500k podría rondar 20-35 peticiones/s y los clones baratos o K-line bastante menos.
- Guarda un CSV mientras corre en `cache/exports/revscope-captura-AAAAMMDD-HHmmss.csv` (se conservan las 5 últimas): una línea `# revscope-captura v1; adaptador=…; elm=…; protocolo=…; pids=…; inicio=…; tecnicas=…` y luego `epoch_ms,t_ms,pid,nombre,valor,unidad,lote,latencia_ms`, con `epoch_ms` y `t_ms` enteros en ms. Al terminar se puede compartir ese CSV o uno **ancho** (`epoch_ms,t_ms,<pid>,…`, una fila por petición).
- En la grabación del viaje (Room) se guarda como mucho una fila cada ~100 ms por PID, así la captura no infla la base de datos.

| Ajuste | Por defecto | Detalle |
|---|---|---|
| Preset de muestreo | Estándar (2 s) | Tabla de arriba. Viaja en la copia de seguridad |
| Captura rápida: duración máxima | 5 min | 1, 5, 10 o 30 min. Desde el MCP el máximo es 10 min |
| Última tasa medida | — | Hz por PID y latencia p50 de la última captura de esta sesión |

**Salvaguardas de la captura** (se evalúan cada segundo): se detiene al llegar a la duración máxima, con la batería del teléfono por debajo de 15 % sin cargar, con el teléfono muy caliente (estado térmico SEVERE, Android 10+) o si más del 30 % de al menos 50 peticiones falla ("el adaptador no sostiene la captura"). Con calor moderado o batería por debajo de 30 % sin cargar se limita a 10 Hz. Al detenerse por cualquier causa se vuelve al muestreo normal y se muestra el motivo.

## Copia de seguridad

Incluye viajes, perfiles, informes de chequeo y ajustes en un único archivo `.zip`. **La API key de IA nunca se incluye** (queda cifrada en el dispositivo) — hay que volver a ingresarla después de restaurar en un equipo nuevo.

| Acción | Detalle |
|---|---|
| Exportar copia | Guarda `revscope-backup-AAAA-MM-DD.zip` donde elijas (selector de archivos del sistema) |
| Importar copia | Reemplaza **todos** los datos actuales por los del archivo elegido, con diálogo de confirmación; al terminar la app se reinicia sola |
| Copia automática semanal | Interruptor, **activado por defecto** — guarda una copia cada semana en `Descargas/RevScope`, conservando las últimas **4** |

Las sesiones del Taller viajan en la copia con su línea de tiempo, métricas y series reducidas. Los CSV completos de las capturas que se copian a la sesión (en el almacenamiento interno de la app) **no** entran en la copia.

## PIDs personalizados

Editor JSON con el mismo esquema que usa RevScope internamente (`pids_mode01.json`), para agregar parámetros propios del fabricante — típicamente descubiertos con el [Escáner Mode 22](manual-usuario.md#taller) del Taller. Incluye botones **Validar y aplicar**, **Compartir pack** (lo manda por cualquier app de mensajería/correo como texto) e **Importar** (desde un archivo `.json` o `.txt` que te compartan).

## Pico y placa

RevScope trae reglas incorporadas para dos ciudades y reconoce una tercera sin reglas aún:

| Ciudad | Esquema | Horario | Restringe por | Vigencia |
|---|---|---|---|---|
| **Medellín** | Rotación semanal (S1-2026) | 5:00–20:00 | Carros: **último** dígito de la placa · Motos: **primer** dígito | Hasta el **31 de julio de 2026** |
| **Bogotá** | Par/impar por día del mes | 6:00–21:00 | Último dígito de la placa (motos **exentas** siempre) | Todo 2026 |
| **Cali** | Sin confirmar | 6:00–19:00 (fuente) | — | — |

Rotación vigente de Medellín (S1-2026, días sin restricción sábados/domingos/festivos):

| Día | Dígitos restringidos |
|---|---|
| Lunes | 1, 7 |
| Martes | 0, 3 |
| Miércoles | 4, 6 |
| Jueves | 5, 9 |
| Viernes | 2, 8 |

Bogotá alterna por el **día del mes**: en día impar circulan las placas terminadas en 1-5 (restringidas 6,7,8,9,0) y en día par lo inverso — las motos nunca tienen restricción en Bogotá.

> ⚠️ Al llegar el 1 de agosto de 2026 (o la fecha de vigencia que corresponda), la app deja de aplicar la regla vencida de Medellín. Si tienes activado **"Pico y placa por IA en cualquier ciudad"** (Ajustes → Alertas por voz), la app le pide a tu proveedor de IA la rotación nueva y la aplica sola — con una notificación mostrando la rotación aplicada para que la verifiques. Sin ese toggle, la tarjeta de Vehículo al día muestra "reglas vencidas" hasta que configures la rotación manualmente (JSON abajo) o llegue una actualización de la app.

**Cali** aparece en el listado de ciudades pero sin una rotación incorporada — la tarjeta de Vehículo al día mostrará "sin datos" con la indicación de configurar la rotación vigente. El motor interno (`PicoYPlacaEngine`) soporta reglas de ciudad totalmente personalizadas en JSON, con este esquema (verificado en el código, campos con default cuando se omiten):

```json
{
  "cityId": "cali",
  "displayName": "Cali",
  "scheme": "WEEKDAY_ROTATION",
  "rotation": { "2": [1, 2], "3": [3, 4], "4": [5, 6], "5": [7, 8], "6": [9, 0] },
  "startHour": 6,
  "endHour": 19,
  "carDigit": "LAST",
  "motoDigit": "FIRST",
  "motosExentas": false,
  "validFromMs": 1767243600000,
  "validUntilMs": 1798779599000
}
```

Para un esquema tipo Bogotá (par/impar por día del mes) se usa `"scheme": "DATE_PARITY"` con `dateParityRestricted: {"ODD_DAY": [...], "EVEN_DAY": [...]}` en vez de `rotation`.

> ⚠️ A la fecha de esta guía, el motor y el formato JSON de arriba ya funcionan de punta a punta (se guardan en `PICO_PLACA_RULES_JSON` y los consumen tanto la tarjeta de Vehículo al día como el aviso por voz al cambiar de ciudad), pero **todavía no hay un campo en Ajustes para pegar este JSON** — a diferencia de PIDs y Alertas personalizadas, que sí tienen su editor en la app. Hasta que se agregue esa pantalla, es una capacidad de la plataforma sin superficie de usuario terminada.

La ciudad de pico y placa de cada vehículo se elige en **Taller → Perfiles de vehículo**, junto con la placa, con un menú desplegable ("Ninguna" + las ciudades del listado).

---

¿Algo no se comporta como se describe aquí? Revisa la [FAQ](faq.md) o mira el detalle de implementación en [Desarrollo](desarrollo.md).
