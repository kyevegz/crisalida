# Reglas de pagos

Estas son las reglas con las que funciona el cobro dentro de Crisálida (issues 13.x), ya construido en la app y en el servidor. Por ahora **todo es modo de prueba**: no se cobra ni se mueve dinero real.

Última actualización: 7 de diciembre de 2026 (cierre de pagos, issue 13.14).

## Cómo funciona

- La pasarela es **Stripe**, con **Connect** para marketplaces.
- La compradora le paga a Crisálida y Crisálida le transfiere a la vendedora (en Stripe se llama «cargos separados y transferencias»).
- El servidor es el único que usa la clave secreta de Stripe. La app solo usa la clave publicable y nunca ve datos de tarjeta.
- Un pago se considera hecho cuando Stripe lo confirma por *webhook*, no cuando la app dice que terminó.
- El desglose (precio, comisión y total) lo calcula el servidor; la app solo lo muestra y nunca cambia los montos.

## Comisión

- Crisálida cobra **8 % sobre el precio**, y lo paga la **compradora**, aparte. La vendedora recibe el **100 % del precio que fijó**.
- Aplica a productos, servicios y retos, sin monto mínimo.
- La tarifa de Stripe la paga Crisálida con esa comisión (más IVA, según el documento de modelo de negocio).
- El porcentaje se guarda como configuración, no escrito en el código.

Ejemplo con un precio de $250 MXN:

| Concepto | Monto |
|---|---|
| Precio de la vendedora | $250.00 |
| Comisión de Crisálida (8 %) | $20.00 |
| **Total que paga la compradora** | **$270.00** |
| Tarifa de Stripe con tarjeta nacional (3.6 % + $3.00) | $12.72 |
| Queda para Crisálida (sin IVA) | $7.28 |
| Tarifa de Stripe con OXXO (4 % + $3.00) | $13.80 |
| Queda para Crisálida con OXXO (sin IVA) | $6.20 |

Una compra pequeña deja poco o nada; el modelo de negocio lo compensa con compras grandes y apoyos de organizaciones. Cada disputa con tarjeta (contracargo) cuesta $150 MXN aunque se gane.

## Métodos de pago

| Método | Disponible | Notas |
|---|---|---|
| Tarjeta (incluye Google Pay) | Sí | Tarifa de 3.6 % + $3.00 MXN en tarjetas nacionales. |
| Transferencia bancaria de México (SPEI) | Sí | Mínimo $10 MXN. Se confirma en unos 30 minutos en días hábiles, o hasta 1 día hábil. |
| OXXO (efectivo) | Sí, solo si el total está entre **$10 y $10,000 MXN** | La ficha vence a los 5 días (se puede cambiar de 1 a 7). Se confirma al siguiente día hábil. |
| Meses sin intereses | No | Tarifa desde 5 %. |
| Pago contra entrega | No, por ahora | Stripe no interviene; queda fuera de esta etapa. |

El límite de OXXO se calcula sobre el total que paga la compradora, comisión incluida. Fuera de ese rango, OXXO simplemente no se ofrece.

## Entrega y retención del dinero

- La entrega se da por confirmada **cuando Stripe confirma el pago**.
- **Vendedoras nuevas** (sus primeras 3 ventas completadas sin reclamos): reciben el dinero **2 días después** de confirmado el pago.
- **Vendedoras con historial sin reclamos:** reciben el dinero en cuanto el pago está disponible en el saldo de Crisálida.
- Con OXXO y transferencia, Stripe tarda hasta 4 y 3 días hábiles en liquidar el dinero, así que en esos pagos la espera puede ser mayor.
- Para recibir dinero, la vendedora debe tener su cuenta verificada en Stripe. Si no la tiene, el pago queda en espera y se le avisa.

## Reembolsos

| Motivo | Plazo | Qué recibe la compradora | Qué pasa con la vendedora y Crisálida |
|---|---|---|---|
| Arrepentimiento | Hasta 2 días después del pago confirmado | El precio ($250 en el ejemplo) | Crisálida conserva la comisión de $20. La vendedora devuelve el precio. |
| La vendedora falló (no entregó, o no se prestó el servicio) | Hasta 7 días | Todo lo que pagó ($270) | La vendedora devuelve el precio y se le descuenta la tarifa de Stripe, para que Crisálida no pierda dinero. |
| Pago en OXXO | No aplica | Nada | Los pagos en OXXO no se reembolsan, y la app lo avisa antes de pagar. |

- La compradora solicita el reembolso desde su pedido. **Lo aprueba una administradora.**
- Si la vendedora falló, ella devuelve: se revierte la transferencia o se descuenta de sus pagos siguientes.
- Stripe no devuelve la tarifa original de un pago reembolsado.
- Si más adelante se quiere un saldo a favor dentro de la app para pagos en OXXO, se revisa en un issue aparte.

## Retos

- Un reto se cobra cuando quien lo publicó **valida la entrega**, y entonces se transfiere a quien lo hizo. Al publicarlo no se cobra nada.
- Los retos **no se limitan** a tareas digitales ni cortas.
- La vendedora entrega su trabajo con un mensaje y/o un archivo (issue 13.11). Quien publicó lo revisa y lo **acepta** o lo **rechaza**.
- **Aceptar cobra** (issue 13.13): la app muestra el desglose (recompensa, comisión del 8 % y total) y quien publicó paga con tarjeta, Google Pay, OXXO o transferencia. La entrega queda validada, y la vendedora recibe sus flores, cuando Stripe confirma el pago. **Rechazar nunca cobra.**
- Si el pago falla o vence, la entrega sigue pendiente y quien publicó puede aceptarla de nuevo.
- En la app el reto muestra si el pago está **pendiente**, **pagado** (en custodia) o **liberado** (ya se transfirió a quien lo hizo).
- Los reembolsos de un reto siguen las mismas reglas que una compra (ver Reembolsos).

## Identidad y datos

- Las vendedoras que quieran cobrar verifican su identidad con **Stripe**, con los datos que Stripe pida. Esos datos los guarda Stripe, no Crisálida.
- En la app siguen usando su seudónimo.
- De las compradoras se pide lo mínimo (OXXO pide nombre y correo) y no se muestra a otras usuarias.
- El Aviso de privacidad (versión 3) menciona a Stripe como procesador de pagos y los datos que se le comparten, y los Términos de uso explican las compras y pagos (issue 13.14). El texto vive en la app (`AvisoLegal.kt`); el servidor solo guarda el número de versión (`AVISO_VERSION`), que debe ser igual a `VERSION_AVISO` de la app.
- Lo que va a Stripe: con tarjeta, solo el monto y números de referencia internos (la tarjeta la captura Stripe); con OXXO, además el nombre y correo de la ficha (Crisálida no los guarda); con transferencia, solo números de referencia; las vendedoras, su correo y país, y Stripe les pide el resto de su identidad. El seudónimo no se manda a Stripe.
- Crisálida guarda los números de referencia, montos, estados y fechas; nunca datos de tarjeta, claves ni el `client_secret`.

## Pendientes antes de pagos reales

- Definir la persona o empresa responsable ante Stripe.
- Resolver el IVA: si la comisión de 8 % lo lleva y cómo se factura (lo define una persona contadora).
- Asesoría sobre guardar dinero de terceras personas hasta la entrega.
- Confirmar las tarifas de Connect en México y el costo de pagar a cada vendedora.
- Cambiar a claves de producción.

## Fuentes

- Stripe: [OXXO](https://docs.stripe.com/payments/oxxo.md), [transferencias bancarias de México](https://docs.stripe.com/payments/mx-bank-transfers), [reembolsos y disputas en marketplaces](https://docs.stripe.com/connect/marketplace/tasks/refunds-disputes), [disputas en Connect](https://docs.stripe.com/connect/disputes).
- Tarifas: página de tarifas de Stripe México, consultada el 5 de diciembre de 2026.
- Modelo de negocio de Crisálida (documento del equipo).