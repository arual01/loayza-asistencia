# Guion de la exposición — 8 minutos

**Antes de empezar (10 min antes):**

1. Abrir la app en Render para despertarla, y el panel en la laptop con sesión iniciada en
   **En vivo**.
2. Celular: la app abierta en la pantalla de la foto, con tu nombre ya elegido.
3. Proyector: la laptop con el panel a pantalla completa.
4. Respaldo: túnel local listo (`ejecutar-local.cmd`) y el vídeo de la demo en el
   escritorio. **Levantar el túnel al menos 10 minutos antes y no abrir su URL hasta 2
   minutos después**: si se consulta antes de que exista, la red guarda un «no existe» en
   caché durante varios minutos. En la laptop, el panel siempre puede abrirse por
   `http://localhost:8080/<ruta>`.
5. Datos del celular encendidos (hotspot) por si falla el wifi.

---

## 0:00 – 1:00 · El problema

> «Podología Loayza tiene 7 sedes. Hoy cada trabajadora marca mandando una foto a WhatsApp
> y alguien la copia a mano en un Excel. Analizamos ese Excel real: los conteos de personal
> llevaban **22 semanas sin recalcularse**, había turnos que «empezaban a las 2:45 de la
> madrugada» por un AM/PM invertido, y dos personas distintas con el mismo nombre.»

ODS 8: trabajo decente — asistencia justa y auditable.

## 1:00 – 3:00 · Demo en vivo

1. **En el celular:** foto → toca **ENTRADA**. «Ella elige entrada o salida; el sistema resalta la que espera. Desde la
   segunda vez son dos toques.»
2. **En el proyector:** la tarjeta aparece sola. «Esto es el patrón **Observer**: el
   servicio no sabe que este panel existe; sólo avisa al publicador, y el panel está
   suscrito.»
3. Mostrar las alertas de la tarjeta (ubicación, celular activado). «Nada se rechaza en
   silencio: lo dudoso va a revisión.»
4. **Revisión → Aprobar → Deshacer.** «Cada botón es un **Command**; deshacer restaura un
   **Memento**. Toda intervención queda auditada.»
5. **Cronograma → Descargar Excel.** «El mismo formato que ya usan, pero los conteos los
   recalcula un **stored procedure** cada vez.»

## 3:00 – 6:30 · Arquitectura y patrones (con el código abierto)

Mostrar `docs/ARQUITECTURA.md` (el diagrama) y luego el código:

| Capa | Mostrar | Frase clave |
|---|---|---|
| Control | `ServicioDeMarcacion.marcar()` | «**Facade**: una sola entrada a 7 pasos. El controlador no conoce ninguno.» |
| Modelo | `FabricaDeVerificaciones` | «**Factory** que arma un árbol **Composite**; cada hoja está envuelta en un **Decorator** que guarda la evidencia. Añadir una regla es una clase nueva.» |
| Modelo | `EstadoEnRevision` | «**State**: aprobar algo rechazado es imposible, no hay `if` repartidos.» |
| Modelo | `CalendarioFeriadosPeru` | «**Singleton** con doble verificación: los feriados son uno solo para todo el sistema.» |
| Modelo | `RejillaSemanal.clonar()` | «**Prototype**: la semana se arma una vez y se clona para cada sede.» |
| Vista | `AlmacenFotosProtegido` | «**Proxy** de protección: son rostros reales; sólo la administradora los ve, y cada acceso queda registrado.» |
| Vista | `Reporte` × `FormatoSalida` | «**Bridge**: 2 reportes × 2 formatos con 4 clases.» |
| BD | `V2__procedimientos.sql` | «Los agregados nunca se copian: se recalculan.» |

## 6:30 – 7:30 · Antifraude sin IMEI y criterio

- «Una página web no puede leer el IMEI. El celular genera una llave con WebCrypto que **no
  se puede copiar**, y firma cada marcación.»
- «Descartamos Abstract Factory y Adapter con argumento: aplicar un patrón porque sí es el
  antipatrón *Golden Hammer*.»
- ISP: interfaces de un solo propósito.

## 7:30 – 8:00 · Cierre

> «El sistema ya está en producción. Llena solo el cronograma, no inventa datos, y deja
> rastro de todo.»

---

## Si algo falla

| Falla | Qué hacer |
|---|---|
| Render no responde | Cambiar al túnel local (`ejecutar-local.cmd`) y abrir su URL en el celular |
| No hay internet | Hotspot del celular |
| Todo falla | Poner el vídeo y explicar el código igual |
| La cámara no abre | Usar el botón «Abrir cámara» (cámara del sistema) |
