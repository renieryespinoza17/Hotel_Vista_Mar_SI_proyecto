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

Lo más seguro es abrir el script en DBeaver y ejecutarlo completo con **Alt + X**.

Desde la terminal (funciona igual en PowerShell, CMD o Linux):

```bash
docker ps                                  # ver el nombre del contenedor
docker cp database/hotel_vista_mar.sql NOMBRE_CONTENEDOR:/tmp/hotel.sql
docker exec NOMBRE_CONTENEDOR sh -c "mysql --default-character-set=utf8mb4 -uroot -pSU_CLAVE < /tmp/hotel.sql"
```

> No usar `Get-Content ... | docker exec` en PowerShell: convierte las letras con tilde y la ñ en `?`.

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

Si la base ya estaba cargada de antes, ejecute una vez `database/actualizar_nombres.sql` para poner estos nombres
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

## Cómo funciona

### Reservaciones y estadías

- **Reservación:** se buscan habitaciones libres por fechas y tipo; el precio se calcula noche por noche con el ajuste de la
  temporada que corresponda. La base de datos también impide reservar dos veces la misma habitación en las mismas fechas.
- **Cancelación:** se aplica la política según los días de anticipación.
- **Check-in:** solo el día de llegada o después (si el huésped llega tarde) y antes de la salida; todas las habitaciones
  deben estar *Disponible*. Antes de las 15:00 del día de llegada se cobra el recargo de check-in anticipado del tipo.
- **Consumos:** solo con la reservación *En curso* y con servicios de habitación activos; el precio queda guardado.
- **Check-out:** exige turno de caja abierto y CAI vigente. En una sola transacción se emite la factura, se registra el pago,
  las habitaciones quedan *Sucia* con su tarea de limpieza y la reservación queda *Finalizada*. Con tarjeta o transferencia
  se exige la referencia; en efectivo se calcula el cambio.
- **No se presentó:** desde el día siguiente a la llegada se puede marcar la reservación y se liberan las habitaciones.

### Facturación y CAI del SAR

- Los datos del CAI se copian tal como vienen en el documento oficial del SAR: código de 32 caracteres
  (`XXXXXX-XXXXXX-XXXXXX-XXXXXX-XXXXXX-XX`, los guiones se ponen solos), prefijo de 8 dígitos (`000-001-01`),
  rango inicial y final (el final debe ser mayor que el inicial) y fecha límite de emisión futura.
- Un CAI se puede corregir solo mientras no tenga facturas emitidas. Con al menos una factura ya no se puede modificar;
  la única acción es desactivarlo. Volver a usar un CAI desactivado con facturas exige una justificación que queda en la bitácora.
- Al marcar un CAI para facturar se desactiva el que estaba en uso para el mismo punto de emisión.
- Cada factura toma el siguiente número del rango (bloqueado para que dos cobros no tomen el mismo número). No se puede
  facturar con un CAI vencido o agotado. ISV 15 % sobre el subtotal e impuesto de turismo 4 % sobre el alojamiento.
- Las facturas no se eliminan (también lo impide un trigger); el administrador las anula con un motivo.
- La factura se descarga en PDF con los datos del CAI y el total en letras.

### Caja

- Un turno abierto por recepcionista, con fondo inicial. Todo cobro o reembolso queda en el turno abierto.
- El cierre usa el procedimiento `sp_cerrar_turno` (fondo inicial + cobros en efectivo − reembolsos en efectivo);
  si lo contado no coincide, la justificación es obligatoria. El comprobante de cierre se descarga en PDF.

### Eventos en salones

- Calendario mensual por salón con los horarios ocupados; desde un día libre se abre la cotización.
- Cotización: horas × precio por hora del salón + decoración, catering y audiovisual, con ISV y anticipo del 50 %.
- Se reserva desde el día siguiente y hasta un año adelante, de 06:00 a 23:30 en medias horas, de 1 a 16 horas, sin pasar la
  capacidad del salón y sin cruzarse con otro evento (también lo impide un trigger). Los servicios "por persona" no pasan del
  número de invitados y los "por evento" se contratan una vez.
- Al cobrar el anticipo el evento queda *Confirmado*; el día del evento se cobra el saldo y queda *Finalizado*.
  El comprobante de la reservación se descarga en PDF.
- Al cancelar se aplica la política de eventos; el reembolso se registra en la caja y el resto queda como comisión retenida.

### Limpieza y mantenimiento

- El check-out crea la tarea de limpieza de cada habitación (prioridad Alta si hay otra llegada ese día).
- Recepción o mantenimiento reportan tareas; si el tipo de tarea saca la habitación de venta, pasa a *Mantenimiento*.
- El personal de mantenimiento ve solo sus tareas y las libres, por prioridad; al terminar la última, la habitación vuelve a *Disponible*.

### Reportes y bitácora (solo el gerente)

- Ocupación, ingresos, eventos, servicios más vendidos, mantenimiento, cierres de caja y reservaciones por canal; cada uno con
  filtro de fechas (máximo 3 años), indicadores, gráfico y tablas, y exportación a **Excel**.
- Las consultas son preparadas y usan las vistas `vw_ocupacion_mensual`, `vw_ingresos_mensuales`, `vw_eventos_resumen`,
  `vw_mantenimiento` y `vw_cierres_caja`.
- La bitácora guarda entradas, salidas, intentos fallidos y acciones importantes con usuario, fecha y hora; se filtra y se exporta a Excel.

## Diseño

- Colores de los mockups: azul noche `#111827` y rojo `#e11d2a`; tipografía **Poppins** incluida en `static/fonts`
  (licencia SIL OFL), así que funciona sin internet.
- Cada tipo de habitación toma su foto de `static/img/habitaciones/<nombre-del-tipo>.jpg` (por ejemplo `junior-suite.jpg`)
  y cada salón de `static/img/salones/<nombre-del-salon>.jpg`; si no hay foto se muestra una imagen de respaldo.
  La fachada es `static/img/hotel.jpg`. Para cambiar una foto basta reemplazar el archivo con el mismo nombre.
- Ventana de confirmación propia, protección contra doble clic al guardar o cobrar y ajustes para teléfono y tableta.

## Pruebas

### Pruebas unitarias (JUnit 5)

En IntelliJ: clic derecho sobre `src/test/java` → **Run 'All Tests'**. No necesitan la base de datos ni Mockito
(se usan repositorios falsos con `java.lang.reflect.Proxy`, que funcionan con cualquier versión de Java).

| Clase | Qué comprueba |
|---|---|
| `PasswordEncoderTest` | Las contraseñas se guardan con BCrypt y nunca en texto plano |
| `FacturacionServiceTest` | ISV 15 %, turismo 4 % y redondeo a dos decimales; la factura de prueba cuadra |
| `CaiReglasTest` | Formato del código CAI y del prefijo, CAI con historial no editable, elección del CAI vigente |
| `EventoServiceTest` | Cotización del evento, capacidad, fechas, horario, servicios por persona y por evento |
| `ReporteServiceTest` | Formato de montos y porcentajes, duración, meses en español y validación del período |
| `ExcelServiceTest` | El reporte sale en Excel con una hoja por tabla y los montos y porcentajes como números |
| `ComprobantePdfServiceTest` | La factura sale en PDF (también anulada, con sello) |
| `NumeroALetrasTest` | El total en letras: "CINCO MIL QUINIENTOS CUARENTA Y NUEVE LEMPIRAS CON 00/100" |
| `ModeloTest`, `GraficoTest` | Rango y números disponibles del CAI, horas y subtotal del evento, cálculo de las barras |

### Casos de prueba funcionales

| N.º | Caso | Pasos | Resultado esperado |
|---|---|---|---|
| CP-01 | Inicio de sesión por rol | Entrar como `recepcion1` | No ve Usuarios, Administración ni Reportes |
| CP-02 | Intento fallido | Inicio con clave incorrecta | Mensaje de error e "Intento de sesión fallido" en la bitácora |
| CP-03 | Doble reservación | Reservar una habitación ya ocupada en esas fechas | La habitación no aparece disponible; el trigger lo impide |
| CP-04 | Temporada | Reservar del 19 al 21 de diciembre | La noche del 20 lleva el ajuste de Navidad |
| CP-05 | Cancelación de reservación | Cancelar con menos de 3 días | Aplica la política del 50 % o 0 % |
| CP-06 | Check-in anticipado | Check-in el día de llegada antes de las 15:00 | Se carga el recargo del tipo de habitación |
| CP-07 | Cobro sin caja | Check-out sin turno abierto | No deja cobrar y pide abrir la caja |
| CP-08 | Factura con CAI | Check-out completo | Factura con el siguiente número del CAI, ISV y turismo; habitación Sucia con tarea de limpieza |
| CP-09 | Anular factura | Recepcionista intenta anular | Acceso denegado; el gerente sí puede, con motivo |
| CP-10 | CAI con historial | Abrir Administración → CAI | El CAI con facturas no tiene lápiz; solo se puede desactivar |
| CP-11 | Rango del CAI | Registrar un CAI con "hasta" menor o igual que "desde" | Mensaje: "Hasta el número" debe ser mayor |
| CP-12 | Cierre con diferencia | Cerrar caja con un monto distinto al esperado | Exige justificación; queda la diferencia en el turno |
| CP-13 | Traslape de salón | Reservar el Gran Salón el 12/12 de 18:00 a 20:00 | Mensaje: el salón ya está reservado en ese horario |
| CP-14 | Capacidad del salón | 40 invitados en la Sala Executive (30) | Mensaje de capacidad |
| CP-15 | Cancelar evento con anticipo | Cancelar con 30 días o más | Reembolso del 90 % registrado en caja y 10 % retenido |
| CP-16 | Mantenimiento | Reportar mantenimiento correctivo | Habitación pasa a Mantenimiento; al terminar, Disponible |
| CP-17 | Solo sus tareas | Entrar como `mantenimiento1` | Ve solo sus tareas y las libres, ordenadas por prioridad |
| CP-18 | Reportes en Excel | Gerente → Reportes → Ingresos → Exportar a Excel | El Excel trae los mismos totales que la pantalla |
| CP-19 | Factura en PDF | Facturas → Ver → Factura en PDF | PDF con CAI, rango, ISV, turismo y total en letras |
| CP-20 | Sesión inactiva | Dejar la sesión 15 minutos sin usar | Regresa al inicio de sesión |

## Créditos de las fotos

Fotos de [Unsplash](https://unsplash.com) bajo la licencia de Unsplash (uso gratuito):
fachada del hotel por Valeriia Bugaiova, habitación sencilla por Point3D Commercial Imaging Ltd., Junior Suite por João Emanuel.
Gran Salón Vista Mar por Manya Sivanandam y Sala Executive Boardroom por Matt Benson.
Las fotos de la habitación doble y la suite familiar también son de Unsplash.
