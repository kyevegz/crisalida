# Crisálida
Por Carrillo Castillo Jimena y Vázquez Canchola Maryjose

App móvil (Android) de acompañamiento y emprendimiento para mujeres en situación de vulnerabilidad en zonas rurales de Guanajuato. Combina un **radar de talentos**, **microrretos** remunerados, un **marketplace** de productos y servicios, **bienestar emocional** privado, y una mascota virtual (**Lilu**) que crece con las flores que la usuaria gana. Incluye una **galería de mariposas** como app de camuflaje para proteger su seguridad.

## Tecnología
| Parte | Tecnología |
|---|---|
| App | Kotlin, Jetpack Compose, Retrofit |
| Servidor | Python, FastAPI, Pydantic 2, JWT, bcrypt, AES-256-GCM |
| Base de datos | PostgreSQL en Neon |
| Hospedaje del servidor | Render |

## Cómo instalar y usar la app
1. Descarga el archivo **`crisalidaV1.4.0.apk`** desde la [última Release](https://github.com/kyevegz/crisalida/releases/latest) en un celular Android.
2. Ábrelo y acepta **"Instalar apps de origen desconocido"** si el teléfono lo pide.
3. Abre **Crisálida** e inicia sesión con las credenciales de prueba.
4. Necesitas **conexión a internet**: la app consulta un servidor en la nube.
5. **Los pagos son de prueba.** No uses una tarjeta real: para probar usa las tarjetas de prueba de Stripe (ver «Correr las pruebas»). No se cobra ni se mueve dinero real.

> **Importante:** debido a que el servidor está en un plan gratuito de Render, este se "duerme" tras unos minutos sin uso. La primera vez puede tardar **de 30 a 60 segundos** en responder. Si una petición tarda más de 8 segundos, la app muestra arriba «Estamos despertando el servidor, puede tardar hasta 1 minuto» y reintenta sola si Render responde que aún está arrancando; el aviso se quita solo cuando el servidor contesta. Si el inicio de sesión falla, es recomendable que se abra en el navegador la url `https://crisalidabackend.onrender.com/docs`, esperar a que cargue y volver a intentarlo en la app.

## Credenciales de prueba
| Modo | Seudónimo | PIN |
|---|---|---|
| Normal (app completa) | `carmina6` | `231197` |
| Camuflaje (galería de mariposas) | `carmina6` | `980236` |

También puedes crear una cuenta nueva con **Crear cuenta**: eliges seudónimo, un PIN de 6 dígitos y un PIN de camuflaje, y respondes el radar de talentos (unos minutos).

## Novedades de la versión 1.4.0
**Perfil, Configuración y ventas más claros.** No cambian las reglas de pagos de la 1.3.0.
- **Mis ventas (vendedoras):** en *Perfil → Mis ventas* se ve cada venta con su estado en palabras sencillas (por pagar, en curso, concluida, reembolsada o sin efecto), el precio, la comisión, cuándo se pagó y cuándo se libera el dinero. Se filtra por grupo y se cargan más ventas con «Ver más ventas». No se muestra ningún dato de quien compró. Si una venta tiene un reembolso, aparece ahí (ya no hay tarjeta aparte de «Reembolsos»). Necesita el servidor actualizado con la ruta `GET /pagos/ventas`.
- **Perfil con pestañas:** la vendedora ve *Portafolio*, *Mis borradores* (con su número) y *Mis ventas*; se quitaron los botones de acceso. La compradora usa las mismas pestañas con sus opciones.
- **Configuración por categorías:** en lugar de una lista larga, hay 4 categorías (*Seguridad*, *Cuenta*, *Apariencia* y *Ayuda*) y cada una abre su pantalla. Las pantallas de categorías también salen en blanco en aplicaciones recientes y no permiten capturas.
- **¿Cómo subo de nivel?:** la tarjeta grande de nivel del Perfil ahora es una fila compacta que abre una pantalla con el requisito de cada nivel, el próximo nivel y cuántas flores faltan.
- **Crear producto:** botón verde «+ Crear producto» al inicio del Marketplace (solo para vendedoras; no aparece a compradoras ni en camuflaje).
- **Cobros:** cuando los cobros de la vendedora ya están activos, la tarjeta de Perfil se oculta y queda una fila con el estado en *Configuración → Cuenta*.
- **Panel web del equipo y servidor:** el equipo ya puede aprobar publicaciones y retos, revisar reportes y reembolsos desde un panel web (repositorio [crisalidaPanel](https://github.com/kyevegz/crisalidaPanel)) con correo y contraseña; ver el README de [crisalidaBackend](https://github.com/kyevegz/crisalidaBackend).

## Novedades de la versión 1.3.0
**Todo el trabajo de pagos, en modo de prueba** (con Stripe; no se cobra dinero real). Las reglas completas están en [`docs/reglas-de-pagos.md`](docs/reglas-de-pagos.md).
- **Comprar:** «Comprar» muestra el precio, la comisión de Crisálida (8 %, la paga quien compra) y el total, y deja pagar con **tarjeta o Google Pay**, **OXXO** (avisa que no se reembolsa) o **transferencia**, solo con los métodos que el servidor permite para ese monto. El pago se marca como hecho cuando el servidor lo confirma, nunca antes. Si se corta a medias, se retoma sin cobrar dos veces.
- **Cobrar (vendedoras):** una tarjeta en Perfil lleva a activar los cobros con Stripe; sin ellos se puede publicar, pero todavía no se les puede pagar. El dinero queda en custodia y se transfiere: las vendedoras nuevas, 2 días después de confirmado el pago.
- **Mis compras y reembolsos:** en *Perfil → Mis compras* se ven los pedidos y se puede pedir el reembolso por arrepentimiento (hasta 2 días) o porque no llegó el producto o servicio (hasta 7 días). Lo aprueba una administradora; la app muestra el estado y, si se rechaza, el motivo. A la vendedora le aparece una tarjeta «Reembolsos» cuando una venta tiene uno en curso.
- **Retos con recompensa:** quien trabaja un reto lo **entrega** con un mensaje y/o un archivo (PDF, imagen, Word, Excel, CSV o TXT, hasta 2 MB; sin internet queda en la cola cifrada). Quien lo publicó lo revisa en *Perfil → Mis retos* y lo **acepta y paga** (la app muestra recompensa, comisión y total, y avisa que aceptar cobra) o lo **rechaza** con un motivo (rechazar nunca cobra). El reto muestra si el pago está pendiente, pagado o liberado.
- **Sugerencia al publicar un reto:** en el último paso, si ya hay servicios o productos parecidos, aparece «¿Es lo que buscas?» con hasta 3 (etiqueta «Servicio» o «Producto»). Se pueden abrir, o ignorar y publicar el reto igual.
- **Aviso de privacidad versión 3:** menciona a Stripe como procesador de pagos y los datos que se le comparten (la tarjeta solo la ve Stripe; OXXO: nombre y correo; vendedoras: Stripe verifica su identidad). Los Términos de uso explican ahora las compras y pagos. A todas las usuarias se les pide aceptarlo otra vez al entrar. `VERSION_AVISO` (app) y `AVISO_VERSION` (servidor) valen `3` y deben cambiar el mismo día.
- **Servidor:** hace los cobros, la custodia, la transferencia a las vendedoras y los reembolsos, con pruebas del recorrido completo (ver el README de [crisalidaBackend](https://github.com/kyevegz/crisalidaBackend)).
- **Texto:** pantallas de pagos revisadas para TalkBack, zonas táctiles de 48 dp y contraste en modo claro y oscuro.

## Novedades de la versión 1.2.0
- **Formularios por pasos.** Publicar un reto (3 pasos) y publicar un producto o servicio (4 pasos) ya no son una sola pantalla larga: cada paso avisa con palabras claras lo que falta.
- **Borradores.** Se pueden guardar varios borradores de retos y de productos (hasta 10 de cada uno); viven cifrados en el teléfono y se abren desde *Perfil → Mis borradores* o desde el apartado de retos.
- **Sugerencia de precio.** Al publicar, la app calcula un precio sugerido (insumos + horas × tarifa por hora). La tarifa la da el servidor y, sin conexión, se usan $75 por hora. La sugerencia nunca cambia sola lo que escribiste: la vendedora decide con «Usar sugerencia».
- **Líneas de ayuda** en Inicio y en *Respirar con Lilu*.
- **Aviso cuando el servidor está despertando** y reintento automático (ver la nota de arriba).
- **Aplicaciones recientes:** muestran el contenido de la app, salvo en las pantallas sensibles (incluidos el registro y los formularios de datos personales); en Configuración se puede ocultar siempre.
- **Accesibilidad:** pantallas revisadas para TalkBack, zonas táctiles de 48 dp, texto hasta 200 % y contraste WCAG en modo claro y oscuro (ver [`docs/accesibilidad.md`](docs/accesibilidad.md)).
- **Voz, vibración y sonidos opcionales:** dictado por voz en descripciones y bienestar, control por voz para moverse por la app, vibración y sonidos propios (se activan en *Configuración → Sonidos y vibración*) y respiración con Lilu con vibración al terminar de inhalar y exhalar.
- **APK más ligero** (optimización con R8).
- **Aviso de privacidad versión 2:** incluye el dictado por voz, así que a todas las usuarias se les pide aceptarlo otra vez al entrar.
- **Servidor:** el equipo puede aprobar o rechazar publicaciones y retos con las rutas `/admin` (rechazar guarda el motivo y se avisa por correo), y ya hay pruebas automáticas del servidor y de la app que corren en cada pull request.

## Seguridad y privacidad
- Las usuarias se identifican con un **seudónimo** y un **PIN**; no se pide nombre real, correo ni teléfono.
- **PIN de camuflaje:** abre una galería de mariposas inofensiva y bloquea el acceso a los datos reales.
- Las compradoras solo ven la **zona pública** del producto. La dirección real se guarda **cifrada** y solo la ve quien publicó.
- Los textos públicos rechazan teléfonos, correos y ligas.
- Las reflexiones y la bitácora se guardan **cifradas (AES-256-GCM) en el servidor**. La llave vive en el servidor.
- Los **borradores** de retos y productos se guardan **cifrados** (AES-256-GCM, llave del Keystore) solo en el teléfono, sin fotos ni la dirección privada, y se borran al cerrar sesión o con la salida de emergencia.
- En la vista de **aplicaciones recientes** se ve el contenido de la app, salvo en las pantallas sensibles (bienestar, bitácora, perfil, configuración, registro, formularios de correo y datos, y códigos de recuperación), donde la miniatura sale en blanco. En Configuración → Seguridad, «Ocultar la app en recientes» la deja en blanco en todas las pantallas. El bloqueo de capturas de pantalla en pantallas sensibles es aparte y se puede apagar. En modo camuflaje no se oculta nada.

## Limitaciones de la versión 1.4.0
- **Los pagos son de prueba:** el servidor usa las claves de prueba de Stripe. Antes de cobrar de verdad falta definir quién responde ante Stripe, resolver el IVA de la comisión, que una persona con conocimiento legal revise el aviso de privacidad y los términos (son un borrador), y cambiar a claves de producción (ver [`docs/reglas-de-pagos.md`](docs/reglas-de-pagos.md)).
- Todavía no hay seguimiento de la **entrega de productos** (solo el de los retos): la compra se da por entregada cuando Stripe confirma el pago.
- Las pantallas de pagos se probaron en un celular, pero la revisión de las pantallas nuevas (Mis ventas, Perfil con pestañas, Configuración por categorías y ¿Cómo subo de nivel?) y la revisión completa con **TalkBack**, texto al 200 % y modo oscuro sigue pendiente (ver `docs/accesibilidad.md`).
- **Administradores:** aprobar o rechazar publicaciones, retos y reembolsos y revisar reportes se hace desde el panel web del equipo (repositorio [crisalidaPanel](https://github.com/kyevegz/crisalidaPanel)) o con las rutas `/admin` del servidor. Los contratistas siguen sin app propia: validar retos se simula con el panel `/demo` o con comandos SQL.
- Si una publicación es **rechazada**, la app solo muestra el estado «Rechazado»; el motivo ya lo entrega el servidor, pero aún no se muestra en la pantalla.
- Los **borradores** viven solo en el teléfono: no se pasan a otro teléfono y no incluyen fotos ni la dirección privada.
- El servidor gratuito puede tardar en responder la primera vez (ver nota arriba).

## Correr el proyecto desde el código
**Backend**
```bash
pip install -r requirements.txt
cp env.example .env        # llena tus datos de Neon y las llaves secretas
uvicorn main:app --host 0.0.0.0 --port 8000
```
En Render: *Build* `pip install -r requirements.txt` · *Start* `uvicorn main:app --host 0.0.0.0 --port $PORT`.
El servidor tiene su propio repositorio: [crisalidaBackend](https://github.com/kyevegz/crisalidaBackend).

**App:** abre la carpeta en Android Studio, en `Apicrisalida.kt` pon `BASE_URL` con la dirección del servidor (terminada en `/`, por ejemplo `https://crisalidabackend.onrender.com/`) y ejecuta **Build → Build APK(s)**.

## Correr las pruebas
Las pruebas unitarias (reglas del dictado, PIN, líneas de ayuda, pasos de los formularios, recientes, sugerencia de precio, y de los pagos: compra, desglose, cobro de retos y reembolsos, además del texto del aviso de privacidad) están en `app/src/test/`. No necesitan teléfono ni emulador.

**Desde la terminal**, en la carpeta del proyecto:
```bash
./gradlew testDebugUnitTest          # Linux y macOS
gradlew.bat testDebugUnitTest        # Windows
```
**Desde Android Studio:** clic derecho sobre la carpeta `app/src/test` → *Run Tests in 'test'*.

El reporte con el detalle de cada prueba queda en `app/build/reports/tests/testDebugUnitTest/index.html`.

**Automático:** en cada pull request, GitHub Actions (`.github/workflows/pruebas.yml`) corre `./gradlew testDebugUnitTest` y marca el PR en rojo si alguna prueba falla. Si falla, en la corrida se puede descargar el reporte.

**Backend:** las pruebas del servidor están en su propio repositorio (`pip install -r requirements-dev.txt` y luego `pytest`); ahí `tests/test_flujo_completo.py` recorre compra, pago, retención, transferencia y reembolso sin llamar a Stripe real.

**Probar los pagos en un celular (modo de prueba):** el servidor debe tener `PAGOS_MODO=prueba` y sus claves de prueba de Stripe, y el webhook funcionando. Necesitas una cuenta compradora y una vendedora con su cuenta de Stripe verificada. Tarjetas de prueba: `4242 4242 4242 4242` (se aprueba), `4000 0000 0000 0002` (se rechaza) y `4000 0025 0000 3155` (pide 3D Secure), con cualquier fecha futura y cualquier CVC. En OXXO, un correo cualquiera simula que se pagó; uno con la forma `algo_fill_never@ejemplo.com` deja la ficha sin pagar. La guía completa, con cómo adelantar la retención y consultar el estado en la base, está en el README del servidor, sección «Cierre de pagos».

## Mediciones de rendimiento (versión 1.1.0)
| Medición |	Resultado |
|---|---|
| Fecha y teléfono |	23/11/2026, motorola moto g(20) |
| Versión	| 1.1.0 (código 2), release firmado |
| Tamaño del APK	| 18.4 MB (descarga de 17.8 MB); el APK que revisó el profesor pesaba unos 26 MB |
| Arranque en frío (5 pruebas)	| 1077, 626, 599, 673 y 603 ms; promedio 716 ms y mediana 626 ms |
| Memoria (PSS total)	| 77.5 MB al inicio y 115.3 MB después de recorrer la app |
| Respuesta del servidor (/docs, 5 pruebas)	| 0.51, 0.35, 0.31, 0.31 y 0.38 s; promedio 0.37 s |

Interpretación:
- Arranque: Android vitals considera excesivo un arranque en frío de 5 segundos o más.
- Memoria: La primera lectura fue en Inicio y la última después de abrir las pantallas (Inicio, retos, marketplace, bienestar, perfil y configuración). Subió unos 38 MB al navegar, y ahí se estabilizó cerca de 118 MB.
- Servidor: el servidor estaba despierto así que no tomó en cuenta el arranque en frío de Render.

## Sonidos
| Archivo | Uso | Duración | Tamaño |
|---|---|---|---|
| sfx_flor.ogg | Flor ganada | 0.55 s | ~6.5 KB |
| sfx_nivel.ogg | Nivel subido | 0.85 s | ~7.3 KB |
| sfx_envio.ogg | Envío exitoso | 0.35 s | ~4.8 KB |
| sfx_error.ogg | Error | 0.40 s | ~4.8 KB |
| sfx_calma_inhala.ogg | Respirar con Lilu: fin de inhalar | 1.6 s | ~8 KB |
| sfx_calma_exhala.ogg | Respirar con Lilu: fin de exhalar | 2.0 s | ~10 KB |

**Origen:** sonidos propios del proyecto, generados por síntesis (ondas senoidales) con el script `tools/gen_sounds.py` (Python + NumPy/SciPy) y codificados a OGG Vorbis mono 44.1 kHz con ffmpeg (`-q:a 3`). No usan muestras ni material de terceros, por lo que no tienen restricciones de licencia y se distribuyen bajo la misma licencia que el resto del proyecto.  