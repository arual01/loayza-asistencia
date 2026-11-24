# Arquitectura y patrones de diseño

**Proyecto:** control de asistencia antifraude para las 7 sedes de Podología Loayza.
**ODS 8 — Trabajo decente y crecimiento económico:** un registro de asistencia justo y
auditable, que no acusa a nadie automáticamente y deja rastro de cada intervención.

## El problema

Hoy cada trabajadora marca enviando una foto a un grupo de WhatsApp de su sede, y una
persona transcribe a mano más de 100 horarios por semana a un Excel. El análisis de ese
Excel real mostró: conteos MAÑANA/TARDE congelados durante 22 semanas, horas con AM/PM
invertido, `INACISTENCIA` mal escrita 13 veces, nombres inconsistentes (dos «LAURA»,
«MARY P.»).

## La solución

```
 Celular (PWA)                         Servidor Spring Boot                    PostgreSQL
 ─────────────                         ────────────────────                    ──────────
 Sede → Nombre → Foto → ENVIAR  ──►  ServicioDeMarcacion (Facade)
                                       ├─ límite diario
                                       ├─ ¿entrada o salida?
                                       ├─ árbol antifraude (Composite+Decorator)
                                       ├─ Marcacion.builder() (Builder)  ───────►  marcacion, foto,
                                       ├─ estado inicial (State)                    verificacion_resultado
                                       └─ PublicadorDeMarcaciones (Observer)
                                              └─► PanelEnVivo ──SSE──► laptop de la administradora
```

- **La hora la pone el servidor**, nunca el celular.
- **Nada sospechoso se rechaza ni se acepta en silencio**: va a una cola de revisión.
- **Toda marcación conserva su evidencia**: foto, ubicación, hora y el resultado de cada
  verificación.

## Las cuatro capas

| Capa | Paquete | Responsabilidad |
|---|---|---|
| **Vista** | `vista/` + `templates/` + `static/` | Lo que ve y hace la administradora; la app de las trabajadoras |
| **Control** | `control/` | Orquesta los casos de uso y expone los endpoints |
| **Modelo** | `modelo/` | Reglas del negocio: marcación, estados, verificaciones, feriados, cronograma |
| **Base de datos** | `datos/` + `resources/db/migration/` | Acceso a PostgreSQL, scripts versionados y *stored procedures* |

## Patrones por capa — dónde están y qué resuelven

### Capa Vista

| Patrón | Clases | Qué resuelve |
|---|---|---|
| **Observer** | `vista/observador/PublicadorDeMarcaciones` (sujeto), `ObservadorDeMarcaciones` (interfaz), `PanelEnVivo`, `BitacoraDeAuditoria` (observadores) | Cuando llega una marcación, el panel de la laptop se actualiza **en vivo** y queda auditada. El servicio de marcación no conoce a ninguno de los dos. |
| **Command** | `vista/comando/AccionAdministrativa` (comando), `AprobarMarcacion`, `RechazarMarcacion`, `CorregirHora`, `RegistrarMarcacionManual` (concretos), `GestorDeAcciones` (invocador) | Cada botón del panel es un objeto: se registra quién hizo qué y cuándo, y **se puede deshacer**. |
| **Memento** | `modelo/memento/RecuerdoDeMarcacion` (memento), `Marcacion` (originador), `GestorDeAcciones` (cuidador) | Guarda el estado previo de la marcación para que `deshacer()` lo restaure, incluso tras reiniciar el servidor. |
| **Proxy** | `vista/foto/AlmacenFotos` (sujeto), `AlmacenFotosBD` (real), `AlmacenFotosProtegido` (proxy) | Son rostros de personas reales: **sólo una administradora** puede ver una foto, y cada acceso queda registrado. |
| **Bridge** | `vista/reporte/Reporte` (abstracción), `ReporteSemanalSede`, `ReporteMarcacionesDelDia` × `FormatoSalida` (implementador), `FormatoExcel`, `FormatoCsv` | 2 reportes × 2 formatos con 4 clases, no con una clase por combinación. Un formato nuevo (PDF) sirve para todos los reportes. |
| **Factory Method** | `vista/reporte/Exportacion` (creador, método `crearFormato()`), `ExportacionExcel`, `ExportacionCsv` (creadores concretos) | Cada subclase decide qué formato crea. Añadir PDF = una subclase nueva; ni el creador ni los controladores cambian. |
| **Adapter** | `vista/qr/GeneradorQR` (objetivo), `AdaptadorZxing` (adaptador) → `QRCodeWriter` de ZXing (adaptado) | El panel genera los QR de activación sin depender de la librería de terceros; cambiarla es reescribir una sola clase. |

### Capa Control

| Patrón | Clases | Qué resuelve |
|---|---|---|
| **Facade** | `control/ServicioDeMarcacion` | Un único punto de entrada a la tubería (marcar desde la app y registro manual). Los controladores hacen una sola llamada. |
| **Abstract Factory** | `control/canal/FabricaDeCanal` (fábrica abstracta), `CanalApp`, `CanalManual` (fábricas concretas) | Cada canal produce una **familia coherente**: sus verificaciones, su política de estado inicial y su origen. Mezclarlas sería un error: a un registro manual (sin foto ni celular) el árbol de la app lo mandaría siempre a revisión. |
| Fábricas de apoyo | `control/FabricaDeVerificaciones`, `control/FabricaDeFormatos`, `vista/comando/FabricaDeAcciones` | Arman el árbol antifraude, entregan el creador de exportación por su clave (sin `switch`: Spring las registra) y reconstruyen comandos desde el historial para deshacer. |

### Capa Modelo

| Patrón | Clases | Qué resuelve |
|---|---|---|
| **Singleton** | `modelo/CalendarioFeriadosPeru` | Los feriados del Perú son uno solo para todo el sistema. Constructor privado, `getInstance()` con doble verificación y `volatile` (seguro con varias marcaciones a la vez). Calcula la Semana Santa. |
| **Prototype** | `modelo/cronograma/RejillaSemanal.clonar()` | La rejilla base de una semana (días, cabeceras, feriados) es igual para las 7 sedes: se construye una vez y se clona (copia profunda) por sede. |
| **Builder** | `Marcacion.builder()` | La marcación junta datos de tres fuentes (celular, servidor, verificaciones) y valida que esté completa antes de existir. |
| **State** | `modelo/estado/EstadoMarcacion` + `EstadoRegistrada`, `EstadoEnRevision`, `EstadoAprobada`, `EstadoRechazada` | Cada estado decide qué transiciones son legales. Aprobar algo rechazado es **imposible**, sin `switch` repetidos. |
| **Composite** | `modelo/verificacion/Verificacion`, `VerificacionCompuesta` + 6 hojas | Las reglas antifraude forman un árbol (Tiempo, Ubicación, Identidad) que se usa como una sola regla. El veredicto es el peor de sus hijas. Ejemplo de extensibilidad: `VerificacionSecuencia` (¿la entrada o salida que eligió cuadra con su historial?) se añadió con una clase y una línea en la fábrica. |
| **Decorator** | `modelo/verificacion/VerificacionConEvidencia` | Envuelve cualquier verificación y guarda su resultado como evidencia, sin modificarla. |

### Capa Base de datos

| Elemento | Archivo | Qué hace |
|---|---|---|
| Esquema | `V1__esquema.sql` | Tablas con restricciones `CHECK` para el vocabulario: un único término por concepto. |
| `sp_jornadas_semana` | `V2__procedimientos.sql` | Empareja cada ENTRADA con su SALIDA (funciones de ventana `LEAD`/`LAG`). |
| `sp_conteo_turnos` | `V2__procedimientos.sql` | Recalcula los conteos MAÑANA/TARDE **siempre**: nunca se copian. |
| `sp_resumen_del_dia` | `V2__procedimientos.sql` | Totales por sede para el panel en vivo. |
| Datos iniciales | `V3__datos_iniciales.sql` | Las 7 sedes con coordenadas decodificadas de sus Plus Codes. |

## Principio ISP (Unidad I)

Interfaces pequeñas y separadas; ninguna clase implementa métodos que no usa:

- `Verificacion` — `verificar()` y `nombre()`.
- `AlmacenFotos` — `guardar()` y `obtener()`.
- `FormatoSalida` — sólo escribir.
- `ObservadorDeMarcaciones` — un solo método, `alRegistrarse()`.
- `AccionAdministrativa` — ejecutar y deshacer.

Contraejemplo evitado: una interfaz «ServicioDeAsistencia» con marcar, exportar, aprobar
y ver fotos obligaría a la app de las trabajadoras a depender de métodos de administración.

## Los 15 patrones del curso, todos aplicados

| Creacionales | Estructurales | De comportamiento |
|---|---|---|
| Singleton · Factory Method · Abstract Factory · Builder · Prototype | Adapter · Facade · Decorator · Composite · Proxy · Bridge | State · Observer · Command · Memento |

Criterio para no caer en *Golden Hammer* (usar un patrón porque sí): cada uno se aplicó
sólo donde resuelve un problema concreto del negocio, y su clase lo explica en el
comentario de cabecera. Abstract Factory y Adapter se habían descartado en el primer
diseño; entraron cuando aparecieron sus casos reales (dos canales con familias distintas,
y una librería de terceros para los QR).

## Antipatrones evitados

| Antipatrón | Cómo se evita |
|---|---|
| Big Ball of Mud | Cuatro capas y una Facade como única entrada |
| Shotgun Surgery | Añadir una verificación = una clase + una línea en la fábrica |
| Magic Numbers | Todas las reglas en `application.properties` → `ReglasNegocio` |
| Vendor Lock-In | Fotos tras `AlmacenFotos`; PostgreSQL estándar; Docker |
| Golden Hammer | Cada patrón está donde resuelve un problema real, justificado en su clase |
| Blame Culture | El sistema nunca escribe «INASISTENCIA» por su cuenta; nunca le dice «no eres tú» a nadie |

## GRASP

| Principio | Dónde |
|---|---|
| Controlador | `ServicioDeMarcacion` recibe el evento del sistema «marcar» |
| Experto en información | `Sede.distanciaA()` calcula la distancia: tiene las coordenadas |
| Creador | `FabricaDeVerificaciones` crea el árbol que usará la fachada |
| Fabricación pura | `AlmacenFotos`, `ProcedimientosAlmacenados`: no son del dominio, existen para dar cohesión |
| Polimorfismo | Los estados y las verificaciones responden distinto al mismo mensaje |
| Bajo acoplamiento | El servicio de marcación no conoce a los observadores |
| Alta cohesión | Cada verificación hace una sola cosa |
