# Hotel Vista Mar · Sistema de Gestión de Reservaciones

Proyecto final de **ISC-341 Sistemas de Información** · UNAH Campus Choluteca · III PAC 2026
Equipo 4: Olman Fernando Moreno Izaguirre · Reniery Josué Espinoza
Docente: Msc. Víctor Nahún Reyes Navas

Aplicación web para el Hotel Vista Mar (Choluteca): reservaciones de habitaciones, salones de eventos,
servicios adicionales, facturación con CAI, cierre de caja, mantenimiento de habitaciones y reportes para el gerente.

## Tecnologías

| Capa | Tecnología |
|---|---|
| Presentación | Thymeleaf, HTML, CSS, Bootstrap 5, Bootstrap Icons |
| Lógica de negocio | Java 17, Spring Boot 3.3 (Web, Security, Validation, Data JPA) |
| Datos | MySQL 8 en Docker (puerto 3306) · DBeaver para administrar la base |
| Herramientas | IntelliJ IDEA, Maven, Git y GitHub |

## Cómo ejecutar el proyecto

### 1. Crear la base de datos

**Opción A · ya tienen un contenedor MySQL en el puerto 3306** (recomendada si ya lo usan):

```bash
docker ps                                  # ver el nombre del contenedor
docker exec -i NOMBRE_CONTENEDOR mysql -uroot -pSU_CLAVE < database/hotel_vista_mar.sql
```

En Windows con PowerShell: `Get-Content database\hotel_vista_mar.sql | docker exec -i NOMBRE_CONTENEDOR mysql -uroot -pSU_CLAVE`

También se puede abrir el script en DBeaver y ejecutarlo completo con **Alt + X**.

**Opción B · contenedor nuevo con este proyecto** (si el puerto 3306 está libre):

```bash
docker compose up -d
```

La primera vez crea la base `hotel_vista_mar` y ejecuta el script (32 tablas, triggers, procedimiento,
vistas y datos de prueba). Para volver a cargarlo desde cero: `docker compose down -v` y `docker compose up -d`.

### 2. Conectarse con DBeaver

| Campo | Valor |
|---|---|
| Host | localhost |
| Puerto | **3306** |
| Base de datos | hotel_vista_mar |
| Usuario / contraseña | root y la clave de su contenedor (opción B: root / root2026) |

En *Driver properties* poner `allowPublicKeyRetrieval = true` y `useSSL = false`.

### 3. Ejecutar la aplicación (IntelliJ IDEA)

1. *File → Open* y elegir la carpeta del proyecto (IntelliJ lo detecta como proyecto Maven).
   Si la clave de root de su contenedor no es `root2026`, cámbienla en `src/main/resources/application.properties`.
2. Esperar a que Maven descargue las dependencias.
3. Ejecutar `HotelVistaMarApplication`.
4. Abrir http://localhost:8080

### Usuarios de prueba

| Usuario | Contraseña | Nombre | Rol |
|---|---|---|---|
| gerente | Admin2026* | Óscar Ramón Matute Aguilar | Administrador |
| recepcion1 | Recep2026* | Dunia Marisol Cálix Bonilla | Recepcionista |
| recepcion2 | Recep2026* | Wilmer Josué Andino Funes | Recepcionista |
| mantenimiento1 | Mant2026* | Santos Reinaldo Euceda Lagos | Mantenimiento |
| mantenimiento2 | Mant2026* | Iris Yolany Padilla Turcios | Mantenimiento |

Si la base ya estaba cargada de antes, ejecute una vez `database/actualizar_nombres_paso7.sql` para poner estos nombres
(o vuelva a cargar `hotel_vista_mar.sql` desde cero).

## Estructura

```
hotel-vista-mar/
├── database/hotel_vista_mar.sql        Script completo de la base de datos
├── docker-compose.yml                  MySQL 8 en el puerto 3306
├── src/main/java/hn/unah/hotelvistamar
│   ├── config/        Seguridad, inicio de sesión y datos comunes de las vistas
│   ├── controller/    Controladores de cada pantalla
│   ├── model/         Entidades JPA (tablas)
│   ├── repository/    Acceso a datos (Spring Data JPA)
│   └── service/       Reglas de negocio
└── src/main/resources
    ├── templates/     Vistas Thymeleaf
    └── static/        CSS, Bootstrap e íconos (sin depender de internet)
```

## Avance del desarrollo

| Paso | Contenido | Requerimientos | Commit |
|---|---|---|---|
| 1 | Base del proyecto, conexión a MySQL, inicio de sesión por rol y panel de inicio | RF-01, RF-21 (login), RNF-01, RNF-10 | ✅ Reniery |
| 2 | Usuarios, clientes, habitaciones y tipos de habitación con validaciones | RF-02, RF-03, RF-04, RNF-11 | ✅ Olman |
| 3 | Catálogos (servicios, salones, temporadas, políticas de cancelación, CAI) y reservaciones: disponibilidad, registro con varias habitaciones, temporada por noche, confirmación y cancelación con política | RF-05, RF-06, RF-07, RF-22, RF-31, RF-32, RNF-12 | ✅ Reniery |
| 4 | Check-in con recargo anticipado, consumos, check-out con cobro, factura con CAI (ISV 15 % y turismo 4 %), anulación de facturas, apertura y cierre de caja con arqueo | RF-08 a RF-11, RF-27 a RF-30, RF-34, RNF-12 | ✅ Olman |
| 5 | Salones de eventos (calendario, cotización, registro con anticipo, comprobante, saldo y cancelación con reembolso) y tareas de limpieza y mantenimiento | RF-12 a RF-16, RF-23 a RF-25 | ✅ Reniery |
| 6 | Reportes del gerente (ocupación, ingresos, eventos, servicios, mantenimiento, caja y canales), bitácora, exportación a PDF y pruebas unitarias | RF-17 a RF-21, RF-26, RF-29, RF-33 | ✅ Olman |
| 7 | Diseño final según los mockups, fotos del hotel y de las habitaciones, reportes a Excel, facturas y comprobantes en PDF, nombres de prueba hondureños | RNF-05, RNF-06, RNF-08 | ✅ Reniery |

### Reglas del paso 4 (estadías, facturación y caja)

- **Check-in:** solo el día de llegada o después (si el huésped llega tarde) y antes de la salida; todas las habitaciones
  deben estar *Disponible*. Antes de las 15:00 del día de llegada se cobra el recargo de check-in anticipado del tipo.
- **Consumos:** solo con la reservación *En curso* y con servicios de habitación activos; el precio queda guardado.
- **Check-out:** exige turno de caja abierto y CAI vigente con números disponibles. En una sola transacción se emite la
  factura (siguiente número del CAI, bloqueado para que no se repita), se registra el pago, las habitaciones quedan
  *Sucia* y la reservación *Finalizada*. Con tarjeta o transferencia se exige la referencia; en efectivo se calcula el cambio.
- **Facturas:** no se eliminan (trigger en la base); el administrador las anula con un motivo que queda en la bitácora.
- **Caja:** un turno abierto por usuario; el cierre usa el procedimiento `sp_cerrar_turno`
  (fondo inicial + cobros en efectivo − reembolsos en efectivo) y si hay diferencia la justificación es obligatoria.
- **No se presentó:** desde el día siguiente a la llegada se puede marcar la reservación y se liberan las habitaciones.

### Reglas del paso 5 (eventos y mantenimiento)

- **Calendario (RF-12):** vista mensual por salón con los horarios ocupados; desde un día libre se abre la cotización.
- **Cotización (RF-13):** horas × precio por hora del salón + decoración, catering y audiovisual; muestra ISV y el anticipo del 50 %.
- **Registro (RF-14):** desde el día siguiente y hasta un año adelante, de 06:00 a 23:30 en medias horas, de 1 a 16 horas,
  sin pasar la capacidad del salón y sin cruzarse con otro evento (también lo impide el trigger `trg_res_salon_validar`).
  Los servicios "por persona" no pasan del número de invitados y los "por evento" se contratan una vez.
- **Anticipo y comprobante (RF-15):** al cobrar el anticipo se emite factura de anticipo con el CAI y el evento queda *Confirmado*;
  el comprobante se imprime o se guarda como PDF. El día del evento se cobra el saldo con la factura final y queda *Finalizado*.
- **Cancelación (RF-16):** se aplica la política de eventos por días de anticipación; el reembolso se registra como pago de tipo
  *Reembolso* en el turno de caja abierto y el resto queda como comisión retenida.
- **Limpieza al salir (RF-23):** el check-out deja cada habitación *Sucia* y crea su tarea de limpieza (prioridad Alta si hay otra llegada hoy).
- **Reportar (RF-24):** recepción o mantenimiento reportan tareas con tipo, prioridad y descripción; si el tipo bloquea la habitación,
  pasa a *Mantenimiento* y no se ofrece para llegadas de hoy.
- **Mis tareas (RF-25):** el personal de mantenimiento ve solo sus tareas (y las libres para tomar), ordenadas por prioridad;
  las inicia y las termina con el costo de repuestos. Al terminar la última, la habitación vuelve a *Disponible*.

### Reglas del paso 6 (reportes y bitácora)

- **Reportes (solo Administrador, RNF-02):** ocupación (RF-17), ingresos (RF-18), eventos (RF-19), servicios más vendidos (RF-20),
  mantenimiento (RF-26), cierres de caja (RF-29) y reservaciones por canal (RF-33). Cada uno se filtra por período
  (máximo 3 años), muestra indicadores, un gráfico de barras y sus tablas, y se exporta a **Excel** con los mismos datos
  (desde el paso 7; en el paso 6 se exportaba a PDF).
- Las consultas son preparadas (RNF-03) y usan las vistas `vw_ocupacion_mensual`, `vw_ingresos_mensuales`, `vw_eventos_resumen`,
  `vw_mantenimiento` y `vw_cierres_caja`.
- **Bitácora (RF-21):** entradas, salidas, intentos fallidos y todas las acciones críticas (cancelaciones, anulaciones, eliminaciones,
  cierres de caja) con usuario, fecha y hora; filtros por usuario, acción, texto y fechas; exportación a Excel. La aplicación no
  modifica ni borra la bitácora.

## Pruebas

### Pruebas unitarias (JUnit 5 + Mockito)

En IntelliJ: clic derecho sobre `src/test/java` → **Run 'All Tests'** (o en Maven: *Lifecycle → test*). No necesitan la base de datos.

| Clase | Qué comprueba |
|---|---|
| `PasswordEncoderTest` | Las contraseñas se guardan con BCrypt y nunca en texto plano (RNF-01) |
| `FacturacionServiceTest` | ISV 15 %, turismo 4 % y redondeo a dos decimales; la factura de prueba cuadra (RF-11, RNF-15) |
| `EventoServiceTest` | Cotización del evento, capacidad, fechas, horario, servicios por persona y por evento (RF-13, RF-14) |
| `ReporteServiceTest` | Formato de montos y porcentajes, duración, meses en español y validación del período |
| `ExcelServiceTest` | El reporte sale en Excel con una hoja por tabla y los montos y porcentajes como números |
| `ComprobantePdfServiceTest` | La factura sale en PDF (también anulada, con sello) |
| `NumeroALetrasTest` | El total de la factura en letras: "CINCO MIL QUINIENTOS CUARENTA Y NUEVE LEMPIRAS CON 00/100" |
| `ModeloTest`, `GraficoTest` | Rango y números disponibles del CAI, horas y subtotal del evento, cálculo de las barras |

### Casos de prueba funcionales

| N.º | Caso | Pasos | Resultado esperado |
|---|---|---|---|
| CP-01 | Inicio de sesión por rol | Entrar como `recepcion1` | No ve Usuarios, Administración ni Reportes |
| CP-02 | Intento fallido | Inicio con clave incorrecta | Mensaje de error y `LOGIN_FALLIDO` en la bitácora |
| CP-03 | Doble reservación | Reservar una habitación ya ocupada en esas fechas | La habitación no aparece disponible; el trigger lo impide |
| CP-04 | Temporada | Reservar del 19 al 21 de diciembre | La noche del 20 lleva el ajuste de Navidad |
| CP-05 | Cancelación de reservación | Cancelar con menos de 3 días | Aplica la política del 50 % o 0 % |
| CP-06 | Check-in anticipado | Check-in el día de llegada antes de las 15:00 | Se carga el recargo del tipo de habitación |
| CP-07 | Cobro sin caja | Check-out sin turno abierto | No deja cobrar y pide abrir la caja |
| CP-08 | Factura con CAI | Check-out completo | Factura con el siguiente número del CAI, ISV y turismo; habitación Sucia con tarea de limpieza |
| CP-09 | Anular factura | Recepcionista intenta anular | Acceso denegado; el gerente sí puede, con motivo |
| CP-10 | Cierre con diferencia | Cerrar caja con un monto distinto al esperado | Exige justificación; queda la diferencia en el turno |
| CP-11 | Traslape de salón | Reservar el Gran Salón el 12/12 de 18:00 a 20:00 | Mensaje: el salón ya está reservado en ese horario |
| CP-12 | Capacidad del salón | 40 invitados en la Sala Executive (30) | Mensaje de capacidad |
| CP-13 | Cancelar evento con anticipo | Cancelar con 30 días o más | Reembolso del 90 % registrado en caja y 10 % retenido |
| CP-14 | Mantenimiento | Reportar mantenimiento correctivo | Habitación pasa a Mantenimiento; al terminar, Disponible |
| CP-15 | Solo sus tareas | Entrar como `mantenimiento1` | Ve solo sus tareas y las libres, ordenadas por prioridad |
| CP-16 | Reportes en Excel | Gerente → Reportes → Ingresos → Exportar a Excel | El Excel trae los mismos totales que la pantalla |
| CP-18 | Factura en PDF | Facturas → Ver → Factura en PDF | PDF con CAI, rango, ISV, turismo y total en letras |
| CP-17 | Sesión inactiva | Dejar la sesión 15 minutos sin usar | Regresa al inicio de sesión (RNF-10) |

### Paso 7 · diseño final, fotos y documentos

- Se siguen los mockups del Avance 2: azul noche `#111827` dominante, rojo Vista Mar `#e11d2a` de acento y tipografía **Poppins**
  (incluida en `static/fonts`, licencia SIL OFL, funciona sin internet).
- **Pantallas:** menú agrupado por área (ícono arriba y texto abajo, como en los mockups), inicio de sesión de dos paneles (mockup 1),
  panel de control con encabezado ilustrado e indicadores de habitaciones (mockup 2), páginas de error, pie de página e ícono del sitio.
  La ilustración del encabezado (`static/img/hero-vista-mar.svg`) es propia del proyecto.
- **Módulos:** tablas como el mockup 3 (encabezado suave, montos en rojo, acciones redondas), filtros agrupados, ventana de
  confirmación propia en lugar del cuadro del navegador, protección contra doble clic al guardar o cobrar (evita facturas
  repetidas), mis tareas con indicadores y tabla como el mockup 7, cierre de caja con la diferencia resaltada como el mockup 8,
  y ajustes para teléfono y tableta (RNF-08).
- **Fotos:** cada tipo de habitación toma su foto de `static/img/habitaciones/<nombre-del-tipo>.jpg` (por ejemplo
  `junior-suite.jpg`) y cada salón de `static/img/salones/<nombre-del-salon>.jpg`. Si un tipo nuevo no tiene foto se muestra
  una imagen de respaldo; para cambiar una foto basta reemplazar el archivo con el mismo nombre. La fachada es `static/img/hotel.jpg`.
- **Documentos:** los reportes del gerente y la bitácora se exportan a **Excel** (Apache POI); la factura (con el total en letras),
  el comprobante de evento y el comprobante de cierre de caja se descargan en **PDF** (OpenPDF).

### Créditos de las fotos

Fotos de [Unsplash](https://unsplash.com) bajo la licencia de Unsplash (uso gratuito):
fachada del hotel por Valeriia Bugaiova, habitación sencilla por Point3D Commercial Imaging Ltd., Junior Suite por João Emanuel.
Las fotos de la habitación doble, la suite familiar y el salón también son de Unsplash.
