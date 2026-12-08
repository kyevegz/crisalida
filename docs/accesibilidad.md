# Lista de verificación de accesibilidad

Revisión del issue 12.9. Se marca `[x]` lo revisado y corregido en el código y `[ ]` lo que solo se puede confirmar en un teléfono.

## Cómo se revisó

- **Código, todas las pantallas:** se buscaron toques menores a 48 dp (cajas con `clickable`, `Surface` o botones de icono con tamaño fijo), controles de selección sin estado, iconos sin descripción o repetidos, textos que se cortan con «…» y topes de escala de texto.
- **Contraste:** `python docs/contraste.py` calcula la relación de contraste (WCAG) de los pares texto/fondo de `Paleta.kt` en modo claro y oscuro (4.5:1 para texto, 3:1 para bordes e iconos). Se corre desde la raíz del repo y termina con error si algún par deja de pasar.
- **Teléfono:** TalkBack, texto al 200 % y modo oscuro en un dispositivo real **no se pudieron probar al preparar este cambio**; esas casillas siguen abiertas (ver «Para probar en el teléfono»). Los `@PreviewResponsivo` de Android Studio (320 dp, texto al 200 %) sirven para una primera vuelta sin emulador.

## Reglas para toda pantalla nueva

- [ ] Todo lo que se toca mide **al menos 48 dp**. Un `Button`, `OutlinedButton` o `IconButton` de Material ya amplía su zona táctil a 48 dp, pero una `Box`/`Column` con `clickable`, o un `Surface`/`IconButton` con `.size(...)` fijo menor, **no**: usar `heightIn(min = 48.dp)` o `ChipAccesible`.
- [ ] Lo que se toca declara su rol: `clickable(role = Role.Button)`, `selectable(..., role = Role.Tab / Role.RadioButton)` o `toggleable`. Así TalkBack dice «botón», «pestaña» u «opción, seleccionada».
- [ ] Un icono **solo** lleva `contentDescription` si está solo. Si al lado hay texto que dice lo mismo, `contentDescription = null` (si no, TalkBack lo lee dos veces).
- [ ] Los botones repetidos en una lista dicen **a qué** se refieren («Pausar publicación», «Reportar este reto»), no solo «Pausar».
- [ ] Los títulos de pantalla y de sección llevan `semantics { heading() }`.
- [ ] Lo que cambia de estado solo (avisos, errores, cargas) usa `liveRegion = Polite`.
- [ ] El texto usa `sp`, la pantalla va dentro de `ConEscalaDeTexto(tope = 2f)` y los textos que se cortan usan `maxLines = lineasMaximas(n)` (con letra grande no se corta).
- [ ] El lila de la marca como **texto** usa `ColorTextoEnlace`; como relleno de botón con letra blanca, `ColorBotonEntrar`.
- [ ] Los colores salen de `Paleta` y el par texto/fondo se agrega a `docs/contraste.py`.
- [ ] El estado no se comunica solo con color (la pestaña activa también lleva pastilla; los chips y opciones, estado de selección).

## Por pantalla

| Pantalla | Revisado y corregido en el código | Falta (teléfono) |
|---|---|---|
| **Barras (arriba y abajo)** | [x] Pestañas inferiores: toda la pestaña se toca (antes solo el icono y el texto, menos de 48 dp), rol «pestaña» con estado, el nombre se lee una vez y la activa lleva pastilla además del color. [x] «Salida de emergencia»: 48 dp (antes 33), rol botón, etiqueta «Cerrar la app y borrar lo guardado en el teléfono», icono sin repetir el texto. [x] Logo decorativo y título como encabezado. [x] Contraste de pestañas, de «Salida de emergencia» y del subtítulo. | [ ] Orden de lectura de la barra de arriba. |
| **Inicio** | [x] Tarjetas que se tocan con rol botón. [x] Saludo y «Tu bitácora de hoy» como encabezados. [x] Reto y producto destacados ya no se cortan con letra grande. [x] Texto hasta 200 %. | [ ] Orden de lectura. |
| **Perfil** | [x] Pausar: 48 dp (antes 38), rol botón, «Pausar publicación». [x] Selector de avatar: estado seleccionado. [x] «¿Cómo subo de nivel?», «Portafolio personal» y «Habilidades y talentos» como encabezados. [x] Nombre y títulos ya no se cortan con letra grande. [x] Texto hasta 200 % (antes 160 %). | [ ] Orden de lectura. |
| **Marketplace** | [x] Chips: 48 dp (antes 30) con estado. [x] Tarjetas con rol botón. [x] Reportar/bloquear: 48 dp. [x] «Explorar por rubro» como encabezado. [x] Las fotos son decorativas a propósito: la tarjeta ya lee título, vendedora y precio. | [ ] Orden de lectura de la tarjeta. |
| **Retos** | [x] Chips «Disponibles / Mis retos» (antes 36) y de categoría (antes 34): 48 dp con estado. [x] Tarjetas con rol botón. [x] Reportar/bloquear: 48 dp. | [ ] Orden de lectura de la tarjeta. |
| **Bienestar** | [x] Emociones: estado «seleccionada». [x] Caritas: TalkBack lee «Claridad mental, nivel 2 de 5, cara sonriente» (antes el nombre del emoji). [x] Las cinco secciones como encabezados. [x] Icono de búsqueda decorativo. [x] Texto hasta 200 % (antes 160 %). | [ ] Orden de lectura de las tarjetas. |
| **Reportar y bloquear** | [x] Botones con texto y de icono: 48 dp, rol botón y «Reportar este reto / esta publicación». | |
| **Inicio de sesión, registro y recuperar PIN** | [x] Botones de ver/ocultar PIN: 48 dp (antes 24 y 32). [x] Lila con contraste suficiente (botón con letra blanca y enlaces). | [ ] Lectura de las casillas del PIN. |
| **Detalle de producto** | [x] Miniaturas de fotos: rol de opción con estado y «Foto 2 de 4» (antes sin descripción). | |
| **Radar** | [x] Chips de opciones: 48 dp (antes 26) y estado marcado. [x] Filas de opciones: rol opción/casilla con estado. [x] Botones con contraste suficiente. | [ ] Recorrido completo con TalkBack. |
| **Detalles y volver** | [x] Fila «Volver» y tarjetas de la galería con rol botón. [x] Textos del lila (Cancelar, Entendido, Borrar...) con contraste suficiente. | |
| **Mascota, Configuración, Portafolio, Mis borradores, Respira con Lilu, Registros de bienestar, Publicar producto y reto, Aviso legal** | [x] Revisadas por código: sin cajas táctiles pequeñas, interruptores y casillas con etiqueta y estado, textos largos que ya no se cortan. [x] Texto hasta 200 %. | [ ] Recorrido con TalkBack. |

## Contraste (modo claro y oscuro)

`python docs/contraste.py` revisa 42 pares en los dos modos y todos pasan. Cambios en `Paleta.kt` (la paleta conserva su aspecto: son ajustes de tono, no colores nuevos):

| Color | Antes | Ahora |
|---|---|---|
| Subtítulo de la barra superior (`grisInicio`) | 3.2:1 | 4.9:1 |
| Pestañas sin seleccionar (`iconosBarraNormal`, nuevo) | 1.8:1 | 5.6:1 |
| Fondo de «Salida de emergencia» (`moradoEmergencia`, nuevo) | 2.6:1 | 6.0:1 |
| Texto secundario (`placeholder`) | 2.2:1 | 4.8:1 |
| Mensaje de éxito (`exito`) | 4.4:1 | 4.9:1 |
| Botón lila con letra blanca (`botonEntrar`: #9E7E9B → #866685) | 3.6:1 | 4.9:1 |
| Lila como texto sobre el fondo (`textoEnlace`, nuevo; claro #7D5D7D, oscuro #9E7E9B) | 3.1:1 | 4.9:1 |
| Botones del radar (`moradoAcento`: #A47DAB → #8A5F93) | 3.1:1 | 4.6:1 |

Los controles deshabilitados quedan exentos de WCAG.

## Texto grande

- Todas las pantallas aceptan texto hasta **200 %** (`ConEscalaDeTexto(tope = 2f)`).
- A partir de 130 % los textos con tope de líneas dejan de cortarse con «…» (`lineasMaximas`).
- Las barras de arriba y abajo tienen alto fijo y limitan su escala a propósito (arriba hasta 115 %, abajo 100 %); su texto es corto.

## Para probar en el teléfono

Con TalkBack activado (Ajustes → Accesibilidad), recorrer deslizando a la derecha:

- [ ] Barra inferior: «Retos, pestaña» (el nombre se lee una sola vez) y «seleccionada» en la activa.
- [ ] Salida de emergencia: «Salida de emergencia, botón. Toca dos veces para cerrar la app y borrar lo guardado en el teléfono».
- [ ] Marketplace, Retos y Radar: cada chip dice si está seleccionado o marcado.
- [ ] Bienestar: cada carita dice la pregunta, «nivel N de 5» y la cara.
- [ ] Perfil: «Pausar publicación, botón»; el avatar elegido dice «seleccionado».
- [ ] Inicio de sesión: el botón de ver PIN se acierta al tocar y dice «Ver PIN».
- [ ] Publicar un reto, paso 3 (13.12): al escribir un título con algo parecido publicado (por ejemplo «bordar playeras» si existe un servicio o producto de bordado), TalkBack anuncia «¿Es lo que buscas?», cada sugerencia dice «Ver el servicio …, de …. Desde … pesos, botón» o «Ver el producto …, de …. Cuesta … pesos, botón» y «Ignorar sugerencia» mide 48 dp; con letra al máximo no se corta nada.
- [ ] Tamaño de fuente del sistema al máximo en todas las pantallas: no se corta ni se empalma nada.
- [ ] Modo oscuro y modo claro: todo se lee, incluidos los botones lila y los del radar.