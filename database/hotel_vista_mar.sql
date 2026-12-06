-- =====================================================================
-- Hotel Vista Mar · Sistema de Gestión de Reservaciones
-- Script de base de datos (MySQL 8.0+ / MariaDB 10.6+)
-- Proyecto Final · Sistemas de Información · UNAH Campus Choluteca · III PAC 2026
-- Equipo 4: Olman Fernando Moreno Izaguirre, Reniery Josué Espinoza
-- 32 tablas en tercera forma normal (3FN)
-- =====================================================================
DROP DATABASE IF EXISTS hotel_vista_mar;
CREATE DATABASE hotel_vista_mar CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci;
USE hotel_vista_mar;
SET NAMES utf8mb4;

-- Seguridad: Catálogo de roles de acceso al sistema.
CREATE TABLE rol (
  id_rol INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(30) NOT NULL,
  descripcion VARCHAR(150) NULL,
  CONSTRAINT pk_rol PRIMARY KEY (id_rol),
  CONSTRAINT uq_rol_nombre UNIQUE (nombre)
) ENGINE=InnoDB;

-- Seguridad: Cuentas del personal que usa el sistema.
CREATE TABLE usuario (
  id_usuario INT NOT NULL AUTO_INCREMENT,
  id_rol INT NOT NULL,
  username VARCHAR(40) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  nombre_completo VARCHAR(100) NOT NULL,
  correo VARCHAR(100) NULL,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  ultimo_acceso DATETIME NULL,
  fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT pk_usuario PRIMARY KEY (id_usuario),
  CONSTRAINT uq_usuario_username UNIQUE (username),
  CONSTRAINT uq_usuario_correo UNIQUE (correo),
  CONSTRAINT fk_usuario_id_rol FOREIGN KEY (id_rol) REFERENCES rol(id_rol) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

-- Seguridad: Registro de inicios de sesión y acciones críticas (auditoría).
CREATE TABLE bitacora (
  id_bitacora BIGINT NOT NULL AUTO_INCREMENT,
  id_usuario INT NOT NULL,
  accion VARCHAR(30) NOT NULL,
  tabla_afectada VARCHAR(40) NULL,
  id_registro INT NULL,
  detalle VARCHAR(255) NULL,
  fecha_hora DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT pk_bitacora PRIMARY KEY (id_bitacora),
  CONSTRAINT fk_bitacora_id_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

-- Clientes: Catálogo de documentos de identificación aceptados.
CREATE TABLE tipo_documento (
  id_tipo_doc INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(30) NOT NULL,
  CONSTRAINT pk_tipo_documento PRIMARY KEY (id_tipo_doc),
  CONSTRAINT uq_tipo_documento_nombre UNIQUE (nombre)
) ENGINE=InnoDB;

-- Clientes: Catálogo de países para la nacionalidad del cliente.
CREATE TABLE pais (
  id_pais INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(60) NOT NULL,
  codigo_iso CHAR(2) NOT NULL,
  CONSTRAINT pk_pais PRIMARY KEY (id_pais),
  CONSTRAINT uq_pais_nombre UNIQUE (nombre),
  CONSTRAINT uq_pais_codigo_iso UNIQUE (codigo_iso)
) ENGINE=InnoDB;

-- Clientes: Huéspedes y clientes de eventos. Un solo registro por persona.
CREATE TABLE cliente (
  id_cliente INT NOT NULL AUTO_INCREMENT,
  id_tipo_doc INT NOT NULL,
  numero_documento VARCHAR(20) NOT NULL,
  id_pais INT NOT NULL,
  nombre VARCHAR(60) NOT NULL,
  apellido VARCHAR(60) NOT NULL,
  telefono VARCHAR(20) NOT NULL,
  correo VARCHAR(100) NULL,
  rtn VARCHAR(14) NULL,
  fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT pk_cliente PRIMARY KEY (id_cliente),
  CONSTRAINT uq_cliente_1 UNIQUE (id_tipo_doc, numero_documento),
  CONSTRAINT fk_cliente_id_tipo_doc FOREIGN KEY (id_tipo_doc) REFERENCES tipo_documento(id_tipo_doc) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_cliente_id_pais FOREIGN KEY (id_pais) REFERENCES pais(id_pais) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

-- Habitaciones y tarifas: Tipos de habitación; aquí viven el precio base, la capacidad y el recargo.
CREATE TABLE tipo_habitacion (
  id_tipo INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(40) NOT NULL,
  descripcion VARCHAR(200) NULL,
  capacidad_max TINYINT NOT NULL,
  precio_base DECIMAL(10,2) NOT NULL,
  recargo_checkin DECIMAL(10,2) NOT NULL DEFAULT 0,
  CONSTRAINT pk_tipo_habitacion PRIMARY KEY (id_tipo),
  CONSTRAINT uq_tipo_habitacion_nombre UNIQUE (nombre),
  CONSTRAINT ck_tipo_habitacion_capacidad_max CHECK (capacidad_max > 0),
  CONSTRAINT ck_tipo_habitacion_precio_base CHECK (precio_base > 0),
  CONSTRAINT ck_tipo_habitacion_recargo_checkin CHECK (recargo_checkin >= 0)
) ENGINE=InnoDB;

-- Habitaciones y tarifas: Estado físico de la habitación (no confundir con reservaciones).
CREATE TABLE estado_habitacion (
  id_estado_hab INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(30) NOT NULL,
  CONSTRAINT pk_estado_habitacion PRIMARY KEY (id_estado_hab),
  CONSTRAINT uq_estado_habitacion_nombre UNIQUE (nombre)
) ENGINE=InnoDB;

-- Habitaciones y tarifas: Habitaciones físicas del hotel.
CREATE TABLE habitacion (
  id_habitacion INT NOT NULL AUTO_INCREMENT,
  id_tipo INT NOT NULL,
  id_estado_hab INT NOT NULL,
  numero VARCHAR(10) NOT NULL,
  piso TINYINT NOT NULL,
  observaciones VARCHAR(200) NULL,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT pk_habitacion PRIMARY KEY (id_habitacion),
  CONSTRAINT uq_habitacion_numero UNIQUE (numero),
  CONSTRAINT ck_habitacion_piso CHECK (piso >= 1),
  CONSTRAINT fk_habitacion_id_tipo FOREIGN KEY (id_tipo) REFERENCES tipo_habitacion(id_tipo) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_habitacion_id_estado_hab FOREIGN KEY (id_estado_hab) REFERENCES estado_habitacion(id_estado_hab) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

-- Habitaciones y tarifas: Temporadas con su ajuste de precio por rango de fechas.
CREATE TABLE temporada (
  id_temporada INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(40) NOT NULL,
  fecha_inicio DATE NOT NULL,
  fecha_fin DATE NOT NULL,
  ajuste_porcentaje DECIMAL(5,2) NOT NULL,
  CONSTRAINT pk_temporada PRIMARY KEY (id_temporada),
  CONSTRAINT ck_temporada_ajuste_porcentaje CHECK (ajuste_porcentaje BETWEEN -50 AND 100),
  CONSTRAINT ck_temporada_1 CHECK (fecha_fin >= fecha_inicio)
) ENGINE=InnoDB;

-- Reservaciones: Canal por el que llegó la reservación (para medir de dónde vienen los clientes).
CREATE TABLE canal_reserva (
  id_canal INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(30) NOT NULL,
  CONSTRAINT pk_canal_reserva PRIMARY KEY (id_canal),
  CONSTRAINT uq_canal_reserva_nombre UNIQUE (nombre)
) ENGINE=InnoDB;

-- Reservaciones: Estados del ciclo de vida de una reservación (habitación o salón).
CREATE TABLE estado_reservacion (
  id_estado_res INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(30) NOT NULL,
  CONSTRAINT pk_estado_reservacion PRIMARY KEY (id_estado_res),
  CONSTRAINT uq_estado_reservacion_nombre UNIQUE (nombre)
) ENGINE=InnoDB;

-- Reservaciones: Encabezado de la reservación de hospedaje: quién, cuándo y por qué canal.
CREATE TABLE reservacion (
  id_reservacion INT NOT NULL AUTO_INCREMENT,
  codigo VARCHAR(12) NOT NULL,
  id_cliente INT NOT NULL,
  id_canal INT NOT NULL,
  id_estado_res INT NOT NULL,
  id_usuario INT NOT NULL,
  fecha_entrada DATE NOT NULL,
  fecha_salida DATE NOT NULL,
  num_adultos TINYINT NOT NULL,
  num_ninos TINYINT NOT NULL DEFAULT 0,
  observaciones VARCHAR(255) NULL,
  fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT pk_reservacion PRIMARY KEY (id_reservacion),
  CONSTRAINT uq_reservacion_codigo UNIQUE (codigo),
  CONSTRAINT ck_reservacion_num_adultos CHECK (num_adultos >= 1),
  CONSTRAINT ck_reservacion_num_ninos CHECK (num_ninos >= 0),
  CONSTRAINT ck_reservacion_1 CHECK (fecha_salida > fecha_entrada),
  CONSTRAINT fk_reservacion_id_cliente FOREIGN KEY (id_cliente) REFERENCES cliente(id_cliente) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_reservacion_id_canal FOREIGN KEY (id_canal) REFERENCES canal_reserva(id_canal) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_reservacion_id_estado_res FOREIGN KEY (id_estado_res) REFERENCES estado_reservacion(id_estado_res) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_reservacion_id_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

-- Reservaciones: Detalle: cada habitación incluida en una reservación, con el precio que se aplicó y su check-in y check-out.
CREATE TABLE reservacion_habitacion (
  id_res_hab INT NOT NULL AUTO_INCREMENT,
  id_reservacion INT NOT NULL,
  id_habitacion INT NOT NULL,
  id_temporada INT NULL,
  precio_noche DECIMAL(10,2) NOT NULL,
  subtotal_alojamiento DECIMAL(10,2) NOT NULL,
  recargo_checkin DECIMAL(10,2) NOT NULL DEFAULT 0,
  checkin_real DATETIME NULL,
  checkout_real DATETIME NULL,
  CONSTRAINT pk_reservacion_habitacion PRIMARY KEY (id_res_hab),
  CONSTRAINT uq_reservacion_habitacion_1 UNIQUE (id_reservacion, id_habitacion),
  CONSTRAINT ck_reservacion_habitacion_precio_noche CHECK (precio_noche > 0),
  CONSTRAINT ck_reservacion_habitacion_subtotal_alojamiento CHECK (subtotal_alojamiento >= 0),
  CONSTRAINT fk_reservacion_habitacion_id_reservacion FOREIGN KEY (id_reservacion) REFERENCES reservacion(id_reservacion) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_reservacion_habitacion_id_habitacion FOREIGN KEY (id_habitacion) REFERENCES habitacion(id_habitacion) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_reservacion_habitacion_id_temporada FOREIGN KEY (id_temporada) REFERENCES temporada(id_temporada) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

-- Servicios adicionales: Agrupa los servicios y dice si se venden a huéspedes o a eventos.
CREATE TABLE categoria_servicio (
  id_categoria INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(40) NOT NULL,
  aplica_a VARCHAR(12) NOT NULL,
  CONSTRAINT pk_categoria_servicio PRIMARY KEY (id_categoria),
  CONSTRAINT uq_categoria_servicio_nombre UNIQUE (nombre),
  CONSTRAINT ck_categoria_servicio_aplica_a CHECK (aplica_a IN ('Habitacion','Evento'))
) ENGINE=InnoDB;

-- Servicios adicionales: Catálogo de servicios con su precio vigente.
CREATE TABLE servicio (
  id_servicio INT NOT NULL AUTO_INCREMENT,
  id_categoria INT NOT NULL,
  nombre VARCHAR(60) NOT NULL,
  precio DECIMAL(10,2) NOT NULL,
  unidad VARCHAR(20) NOT NULL,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT pk_servicio PRIMARY KEY (id_servicio),
  CONSTRAINT uq_servicio_nombre UNIQUE (nombre),
  CONSTRAINT ck_servicio_precio CHECK (precio > 0),
  CONSTRAINT fk_servicio_id_categoria FOREIGN KEY (id_categoria) REFERENCES categoria_servicio(id_categoria) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

-- Servicios adicionales: Servicios cargados a una habitación durante la estadía.
CREATE TABLE consumo_servicio (
  id_consumo INT NOT NULL AUTO_INCREMENT,
  id_res_hab INT NOT NULL,
  id_servicio INT NOT NULL,
  id_usuario INT NOT NULL,
  cantidad DECIMAL(8,2) NOT NULL,
  precio_unitario DECIMAL(10,2) NOT NULL,
  subtotal DECIMAL(10,2) NOT NULL,
  fecha_consumo DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT pk_consumo_servicio PRIMARY KEY (id_consumo),
  CONSTRAINT ck_consumo_servicio_cantidad CHECK (cantidad > 0),
  CONSTRAINT ck_consumo_servicio_precio_unitario CHECK (precio_unitario > 0),
  CONSTRAINT fk_consumo_servicio_id_res_hab FOREIGN KEY (id_res_hab) REFERENCES reservacion_habitacion(id_res_hab) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_consumo_servicio_id_servicio FOREIGN KEY (id_servicio) REFERENCES servicio(id_servicio) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_consumo_servicio_id_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

-- Eventos y cancelaciones: Salones de eventos y convenciones.
CREATE TABLE salon (
  id_salon INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(60) NOT NULL,
  capacidad INT NOT NULL,
  precio_hora DECIMAL(10,2) NOT NULL,
  descripcion VARCHAR(200) NULL,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT pk_salon PRIMARY KEY (id_salon),
  CONSTRAINT uq_salon_nombre UNIQUE (nombre),
  CONSTRAINT ck_salon_capacidad CHECK (capacidad > 0),
  CONSTRAINT ck_salon_precio_hora CHECK (precio_hora > 0)
) ENGINE=InnoDB;

-- Eventos y cancelaciones: Catálogo de tipos de evento (para reportes por tipo).
CREATE TABLE tipo_evento (
  id_tipo_evento INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(40) NOT NULL,
  CONSTRAINT pk_tipo_evento PRIMARY KEY (id_tipo_evento),
  CONSTRAINT uq_tipo_evento_nombre UNIQUE (nombre)
) ENGINE=InnoDB;

-- Eventos y cancelaciones: Reservación de un salón para un evento.
CREATE TABLE reservacion_salon (
  id_res_salon INT NOT NULL AUTO_INCREMENT,
  codigo VARCHAR(12) NOT NULL,
  id_salon INT NOT NULL,
  id_cliente INT NOT NULL,
  id_tipo_evento INT NOT NULL,
  id_estado_res INT NOT NULL,
  id_usuario INT NOT NULL,
  fecha_evento DATE NOT NULL,
  hora_inicio TIME NOT NULL,
  hora_fin TIME NOT NULL,
  num_invitados INT NOT NULL,
  precio_hora DECIMAL(10,2) NOT NULL,
  subtotal_salon DECIMAL(10,2) NOT NULL,
  anticipo_requerido DECIMAL(10,2) NOT NULL,
  observaciones VARCHAR(255) NULL,
  fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT pk_reservacion_salon PRIMARY KEY (id_res_salon),
  CONSTRAINT uq_reservacion_salon_codigo UNIQUE (codigo),
  CONSTRAINT ck_reservacion_salon_num_invitados CHECK (num_invitados > 0),
  CONSTRAINT ck_reservacion_salon_anticipo_requerido CHECK (anticipo_requerido >= 0),
  CONSTRAINT ck_reservacion_salon_1 CHECK (hora_fin > hora_inicio),
  CONSTRAINT fk_reservacion_salon_id_salon FOREIGN KEY (id_salon) REFERENCES salon(id_salon) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_reservacion_salon_id_cliente FOREIGN KEY (id_cliente) REFERENCES cliente(id_cliente) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_reservacion_salon_id_tipo_evento FOREIGN KEY (id_tipo_evento) REFERENCES tipo_evento(id_tipo_evento) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_reservacion_salon_id_estado_res FOREIGN KEY (id_estado_res) REFERENCES estado_reservacion(id_estado_res) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_reservacion_salon_id_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

-- Eventos y cancelaciones: Servicios contratados para un evento (decoración, catering, audiovisual).
CREATE TABLE reservacion_salon_servicio (
  id_res_salon_serv INT NOT NULL AUTO_INCREMENT,
  id_res_salon INT NOT NULL,
  id_servicio INT NOT NULL,
  cantidad DECIMAL(8,2) NOT NULL,
  precio_unitario DECIMAL(10,2) NOT NULL,
  subtotal DECIMAL(10,2) NOT NULL,
  CONSTRAINT pk_reservacion_salon_servicio PRIMARY KEY (id_res_salon_serv),
  CONSTRAINT uq_reservacion_salon_servicio_1 UNIQUE (id_res_salon, id_servicio),
  CONSTRAINT ck_reservacion_salon_servicio_cantidad CHECK (cantidad > 0),
  CONSTRAINT ck_reservacion_salon_servicio_precio_unitario CHECK (precio_unitario > 0),
  CONSTRAINT fk_reservacion_salon_servicio_id_res_salon FOREIGN KEY (id_res_salon) REFERENCES reservacion_salon(id_res_salon) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_reservacion_salon_servicio_id_servicio FOREIGN KEY (id_servicio) REFERENCES servicio(id_servicio) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

-- Eventos y cancelaciones: Reglas de reembolso según los días de anticipación con que se cancela.
CREATE TABLE politica_cancelacion (
  id_politica INT NOT NULL AUTO_INCREMENT,
  aplica_a VARCHAR(12) NOT NULL,
  dias_min_anticipacion SMALLINT NOT NULL,
  porcentaje_reembolso DECIMAL(5,2) NOT NULL,
  descripcion VARCHAR(150) NOT NULL,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT pk_politica_cancelacion PRIMARY KEY (id_politica),
  CONSTRAINT uq_politica_cancelacion_1 UNIQUE (aplica_a, dias_min_anticipacion),
  CONSTRAINT ck_politica_cancelacion_aplica_a CHECK (aplica_a IN ('Habitacion','Evento')),
  CONSTRAINT ck_politica_cancelacion_dias_min_anticipacion CHECK (dias_min_anticipacion >= 0),
  CONSTRAINT ck_politica_cancelacion_porcentaje_reembolso CHECK (porcentaje_reembolso BETWEEN 0 AND 100)
) ENGINE=InnoDB;

-- Eventos y cancelaciones: Cancelación de una reservación de habitación o de salón, con el reembolso calculado.
CREATE TABLE cancelacion (
  id_cancelacion INT NOT NULL AUTO_INCREMENT,
  id_reservacion INT NULL,
  id_res_salon INT NULL,
  id_politica INT NOT NULL,
  id_usuario INT NOT NULL,
  fecha_cancelacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  motivo VARCHAR(200) NOT NULL,
  monto_pagado DECIMAL(10,2) NOT NULL,
  monto_reembolso DECIMAL(10,2) NOT NULL,
  monto_retenido DECIMAL(10,2) NOT NULL,
  CONSTRAINT pk_cancelacion PRIMARY KEY (id_cancelacion),
  CONSTRAINT uq_cancelacion_1 UNIQUE (id_reservacion),
  CONSTRAINT uq_cancelacion_2 UNIQUE (id_res_salon),
  CONSTRAINT ck_cancelacion_monto_pagado CHECK (monto_pagado >= 0),
  CONSTRAINT ck_cancelacion_monto_reembolso CHECK (monto_reembolso >= 0),
  CONSTRAINT ck_cancelacion_monto_retenido CHECK (monto_retenido >= 0),
  CONSTRAINT ck_cancelacion_3 CHECK ((id_reservacion IS NULL) <> (id_res_salon IS NULL)),
  CONSTRAINT ck_cancelacion_4 CHECK (monto_reembolso + monto_retenido = monto_pagado),
  CONSTRAINT fk_cancelacion_id_reservacion FOREIGN KEY (id_reservacion) REFERENCES reservacion(id_reservacion) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_cancelacion_id_res_salon FOREIGN KEY (id_res_salon) REFERENCES reservacion_salon(id_res_salon) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_cancelacion_id_politica FOREIGN KEY (id_politica) REFERENCES politica_cancelacion(id_politica) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_cancelacion_id_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

-- Facturación y caja: Autorizaciones de impresión (CAI) del SAR con su rango de facturas.
CREATE TABLE cai (
  id_cai INT NOT NULL AUTO_INCREMENT,
  numero_cai VARCHAR(40) NOT NULL,
  prefijo CHAR(11) NOT NULL,
  correlativo_inicial INT NOT NULL,
  correlativo_final INT NOT NULL,
  correlativo_actual INT NOT NULL,
  fecha_limite DATE NOT NULL,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT pk_cai PRIMARY KEY (id_cai),
  CONSTRAINT uq_cai_numero_cai UNIQUE (numero_cai),
  CONSTRAINT ck_cai_correlativo_inicial CHECK (correlativo_inicial > 0),
  CONSTRAINT ck_cai_1 CHECK (correlativo_final >= correlativo_inicial)
) ENGINE=InnoDB;

-- Facturación y caja: Encabezado de la factura de una reservación de habitación o de un evento.
CREATE TABLE factura (
  id_factura INT NOT NULL AUTO_INCREMENT,
  id_cai INT NOT NULL,
  numero VARCHAR(19) NOT NULL,
  id_cliente INT NOT NULL,
  id_reservacion INT NULL,
  id_res_salon INT NULL,
  id_usuario INT NOT NULL,
  tipo VARCHAR(10) NOT NULL,
  fecha_emision DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  subtotal DECIMAL(10,2) NOT NULL,
  isv DECIMAL(10,2) NOT NULL,
  impuesto_turismo DECIMAL(10,2) NOT NULL DEFAULT 0,
  total DECIMAL(10,2) NOT NULL,
  estado VARCHAR(10) NOT NULL DEFAULT 'Emitida',
  CONSTRAINT pk_factura PRIMARY KEY (id_factura),
  CONSTRAINT uq_factura_numero UNIQUE (numero),
  CONSTRAINT ck_factura_tipo CHECK (tipo IN ('Anticipo','Final')),
  CONSTRAINT ck_factura_subtotal CHECK (subtotal >= 0),
  CONSTRAINT ck_factura_estado CHECK (estado IN ('Emitida','Anulada')),
  CONSTRAINT ck_factura_1 CHECK ((id_reservacion IS NULL) <> (id_res_salon IS NULL)),
  CONSTRAINT fk_factura_id_cai FOREIGN KEY (id_cai) REFERENCES cai(id_cai) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_factura_id_cliente FOREIGN KEY (id_cliente) REFERENCES cliente(id_cliente) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_factura_id_reservacion FOREIGN KEY (id_reservacion) REFERENCES reservacion(id_reservacion) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_factura_id_res_salon FOREIGN KEY (id_res_salon) REFERENCES reservacion_salon(id_res_salon) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_factura_id_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

-- Facturación y caja: Líneas de la factura: alojamiento, recargos, servicios y salón.
CREATE TABLE factura_detalle (
  id_detalle INT NOT NULL AUTO_INCREMENT,
  id_factura INT NOT NULL,
  tipo_linea VARCHAR(12) NOT NULL,
  concepto VARCHAR(150) NOT NULL,
  cantidad DECIMAL(8,2) NOT NULL,
  precio_unitario DECIMAL(10,2) NOT NULL,
  subtotal DECIMAL(10,2) NOT NULL,
  CONSTRAINT pk_factura_detalle PRIMARY KEY (id_detalle),
  CONSTRAINT ck_factura_detalle_tipo_linea CHECK (tipo_linea IN ('Alojamiento','Recargo','Servicio','Salon')),
  CONSTRAINT ck_factura_detalle_cantidad CHECK (cantidad > 0),
  CONSTRAINT fk_factura_detalle_id_factura FOREIGN KEY (id_factura) REFERENCES factura(id_factura) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

-- Facturación y caja: Catálogo de métodos de pago.
CREATE TABLE metodo_pago (
  id_metodo INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(30) NOT NULL,
  requiere_referencia BOOLEAN NOT NULL DEFAULT FALSE,
  CONSTRAINT pk_metodo_pago PRIMARY KEY (id_metodo),
  CONSTRAINT uq_metodo_pago_nombre UNIQUE (nombre)
) ENGINE=InnoDB;

-- Facturación y caja: Apertura y cierre de caja de cada recepcionista (arqueo).
CREATE TABLE turno_caja (
  id_turno INT NOT NULL AUTO_INCREMENT,
  id_usuario INT NOT NULL,
  fecha_apertura DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  monto_inicial DECIMAL(10,2) NOT NULL,
  fecha_cierre DATETIME NULL,
  efectivo_esperado DECIMAL(10,2) NULL,
  efectivo_contado DECIMAL(10,2) NULL,
  diferencia DECIMAL(10,2) NULL,
  observaciones VARCHAR(255) NULL,
  estado VARCHAR(8) NOT NULL DEFAULT 'Abierto',
  CONSTRAINT pk_turno_caja PRIMARY KEY (id_turno),
  CONSTRAINT ck_turno_caja_monto_inicial CHECK (monto_inicial >= 0),
  CONSTRAINT ck_turno_caja_estado CHECK (estado IN ('Abierto','Cerrado')),
  CONSTRAINT fk_turno_caja_id_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

-- Facturación y caja: Cobros y reembolsos registrados contra una factura dentro de un turno de caja.
CREATE TABLE pago (
  id_pago INT NOT NULL AUTO_INCREMENT,
  id_factura INT NOT NULL,
  id_metodo INT NOT NULL,
  id_turno INT NOT NULL,
  id_cancelacion INT NULL,
  tipo VARCHAR(10) NOT NULL,
  monto DECIMAL(10,2) NOT NULL,
  referencia VARCHAR(40) NULL,
  fecha_pago DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT pk_pago PRIMARY KEY (id_pago),
  CONSTRAINT ck_pago_tipo CHECK (tipo IN ('Cobro','Reembolso')),
  CONSTRAINT ck_pago_monto CHECK (monto > 0),
  CONSTRAINT ck_pago_1 CHECK (tipo = 'Cobro' OR id_cancelacion IS NOT NULL),
  CONSTRAINT fk_pago_id_factura FOREIGN KEY (id_factura) REFERENCES factura(id_factura) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_pago_id_metodo FOREIGN KEY (id_metodo) REFERENCES metodo_pago(id_metodo) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_pago_id_turno FOREIGN KEY (id_turno) REFERENCES turno_caja(id_turno) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_pago_id_cancelacion FOREIGN KEY (id_cancelacion) REFERENCES cancelacion(id_cancelacion) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

-- Mantenimiento: Tipos de tarea de limpieza o mantenimiento.
CREATE TABLE tipo_tarea (
  id_tipo_tarea INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(40) NOT NULL,
  bloquea_habitacion BOOLEAN NOT NULL DEFAULT FALSE,
  CONSTRAINT pk_tipo_tarea PRIMARY KEY (id_tipo_tarea),
  CONSTRAINT uq_tipo_tarea_nombre UNIQUE (nombre)
) ENGINE=InnoDB;

-- Mantenimiento: Estados de una tarea.
CREATE TABLE estado_tarea (
  id_estado_tarea INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(20) NOT NULL,
  CONSTRAINT pk_estado_tarea PRIMARY KEY (id_estado_tarea),
  CONSTRAINT uq_estado_tarea_nombre UNIQUE (nombre)
) ENGINE=InnoDB;

-- Mantenimiento: Órdenes de limpieza y mantenimiento por habitación.
CREATE TABLE tarea_habitacion (
  id_tarea INT NOT NULL AUTO_INCREMENT,
  id_habitacion INT NOT NULL,
  id_tipo_tarea INT NOT NULL,
  id_estado_tarea INT NOT NULL,
  id_usuario_reporta INT NOT NULL,
  id_usuario_asignado INT NULL,
  prioridad VARCHAR(5) NOT NULL DEFAULT 'Media',
  descripcion VARCHAR(255) NOT NULL,
  fecha_reporte DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  fecha_inicio DATETIME NULL,
  fecha_fin DATETIME NULL,
  costo DECIMAL(10,2) NOT NULL DEFAULT 0,
  CONSTRAINT pk_tarea_habitacion PRIMARY KEY (id_tarea),
  CONSTRAINT ck_tarea_habitacion_prioridad CHECK (prioridad IN ('Baja','Media','Alta')),
  CONSTRAINT ck_tarea_habitacion_costo CHECK (costo >= 0),
  CONSTRAINT fk_tarea_habitacion_id_habitacion FOREIGN KEY (id_habitacion) REFERENCES habitacion(id_habitacion) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_tarea_habitacion_id_tipo_tarea FOREIGN KEY (id_tipo_tarea) REFERENCES tipo_tarea(id_tipo_tarea) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_tarea_habitacion_id_estado_tarea FOREIGN KEY (id_estado_tarea) REFERENCES estado_tarea(id_estado_tarea) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_tarea_habitacion_id_usuario_reporta FOREIGN KEY (id_usuario_reporta) REFERENCES usuario(id_usuario) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_tarea_habitacion_id_usuario_asignado FOREIGN KEY (id_usuario_asignado) REFERENCES usuario(id_usuario) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

-- Índices para las búsquedas y reportes más frecuentes
CREATE INDEX ix_reservacion_fechas ON reservacion (fecha_entrada, fecha_salida);
CREATE INDEX ix_res_salon_fecha ON reservacion_salon (id_salon, fecha_evento);
CREATE INDEX ix_factura_fecha ON factura (fecha_emision);
CREATE INDEX ix_pago_fecha ON pago (fecha_pago);
CREATE INDEX ix_cliente_apellido ON cliente (apellido, nombre);
CREATE INDEX ix_tarea_estado ON tarea_habitacion (id_estado_tarea, prioridad);
CREATE INDEX ix_bitacora_fecha ON bitacora (fecha_hora);

-- =====================================================================
-- Reglas de negocio que no caben en un CHECK (triggers)
-- =====================================================================
DELIMITER $$

-- RF-07: impedir dobles reservas de una habitación en fechas traslapadas
CREATE TRIGGER trg_res_hab_traslape BEFORE INSERT ON reservacion_habitacion
FOR EACH ROW
BEGIN
  DECLARE v_ent DATE; DECLARE v_sal DATE; DECLARE v_n INT;
  SELECT fecha_entrada, fecha_salida INTO v_ent, v_sal
    FROM reservacion WHERE id_reservacion = NEW.id_reservacion;
  SELECT COUNT(*) INTO v_n
    FROM reservacion_habitacion rh
    JOIN reservacion r ON r.id_reservacion = rh.id_reservacion
    JOIN estado_reservacion e ON e.id_estado_res = r.id_estado_res
   WHERE rh.id_habitacion = NEW.id_habitacion
     AND e.nombre NOT IN ('Cancelada', 'No se presentó')
     AND r.fecha_entrada < v_sal AND r.fecha_salida > v_ent;
  IF v_n > 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'La habitación ya está reservada en esas fechas.';
  END IF;
END$$

-- RF-12 y RF-14: impedir traslapes de horario en un salón y exceder su capacidad
CREATE TRIGGER trg_res_salon_validar BEFORE INSERT ON reservacion_salon
FOR EACH ROW
BEGIN
  DECLARE v_n INT; DECLARE v_cap INT;
  SELECT capacidad INTO v_cap FROM salon WHERE id_salon = NEW.id_salon;
  IF NEW.num_invitados > v_cap THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Los invitados superan la capacidad del salón.';
  END IF;
  SELECT COUNT(*) INTO v_n
    FROM reservacion_salon rs
    JOIN estado_reservacion e ON e.id_estado_res = rs.id_estado_res
   WHERE rs.id_salon = NEW.id_salon AND rs.fecha_evento = NEW.fecha_evento
     AND e.nombre NOT IN ('Cancelada', 'No se presentó')
     AND rs.hora_inicio < NEW.hora_fin AND rs.hora_fin > NEW.hora_inicio;
  IF v_n > 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'El salón ya está reservado en ese horario.';
  END IF;
END$$

-- RNF-13: las facturas no se eliminan, solo se anulan
CREATE TRIGGER trg_factura_no_borrar BEFORE DELETE ON factura
FOR EACH ROW
BEGIN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Las facturas no se eliminan; deben anularse.';
END$$

-- RF-27: no se registran pagos en un turno cerrado
CREATE TRIGGER trg_pago_turno_abierto BEFORE INSERT ON pago
FOR EACH ROW
BEGIN
  IF (SELECT estado FROM turno_caja WHERE id_turno = NEW.id_turno) <> 'Abierto' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'El turno de caja está cerrado.';
  END IF;
END$$

-- RF-28: cierre de caja como transacción (todo o nada)
CREATE PROCEDURE sp_cerrar_turno(IN p_id_turno INT, IN p_contado DECIMAL(10,2), IN p_obs VARCHAR(255))
BEGIN
  DECLARE v_esperado DECIMAL(10,2); DECLARE v_id INT DEFAULT NULL;
  DECLARE EXIT HANDLER FOR SQLEXCEPTION BEGIN ROLLBACK; RESIGNAL; END;
  START TRANSACTION;
    SELECT id_turno INTO v_id FROM turno_caja
     WHERE id_turno = p_id_turno AND estado = 'Abierto' FOR UPDATE;
    IF v_id IS NULL THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'El turno no existe o ya está cerrado.';
    END IF;
    -- efectivo esperado = fondo inicial + cobros en efectivo - reembolsos en efectivo
    SELECT t.monto_inicial + COALESCE(SUM(CASE WHEN m.nombre = 'Efectivo'
               THEN CASE WHEN p.tipo = 'Cobro' THEN p.monto ELSE -p.monto END ELSE 0 END), 0)
      INTO v_esperado
      FROM turno_caja t
      LEFT JOIN pago p ON p.id_turno = t.id_turno
      LEFT JOIN metodo_pago m ON m.id_metodo = p.id_metodo
     WHERE t.id_turno = p_id_turno
     GROUP BY t.id_turno, t.monto_inicial;
    UPDATE turno_caja
       SET fecha_cierre = NOW(), efectivo_esperado = v_esperado,
           efectivo_contado = p_contado, diferencia = p_contado - v_esperado,
           observaciones = p_obs, estado = 'Cerrado'
     WHERE id_turno = p_id_turno;
  COMMIT;
END$$
DELIMITER ;

-- =====================================================================
-- Vistas para los reportes del gerente
-- =====================================================================
-- RF-17: noches vendidas y ocupación por mes (según fecha de entrada)
CREATE VIEW vw_ocupacion_mensual AS
SELECT DATE_FORMAT(r.fecha_entrada, '%Y-%m') AS mes,
       COUNT(DISTINCT r.id_reservacion) AS reservaciones,
       SUM(DATEDIFF(r.fecha_salida, r.fecha_entrada)) AS noches_vendidas,
       ROUND(100 * SUM(DATEDIFF(r.fecha_salida, r.fecha_entrada))
             / ((SELECT COUNT(*) FROM habitacion WHERE activo) * DAY(LAST_DAY(MIN(r.fecha_entrada)))), 1) AS ocupacion_pct
  FROM reservacion r
  JOIN reservacion_habitacion rh ON rh.id_reservacion = r.id_reservacion
  JOIN estado_reservacion e ON e.id_estado_res = r.id_estado_res
 WHERE e.nombre NOT IN ('Cancelada', 'No se presentó')
 GROUP BY DATE_FORMAT(r.fecha_entrada, '%Y-%m');

-- RF-18: ingresos facturados por mes y por tipo de línea
CREATE VIEW vw_ingresos_mensuales AS
SELECT DATE_FORMAT(f.fecha_emision, '%Y-%m') AS mes, d.tipo_linea,
       SUM(d.subtotal) AS ingreso_sin_impuestos
  FROM factura f JOIN factura_detalle d ON d.id_factura = f.id_factura
 WHERE f.estado = 'Emitida'
 GROUP BY DATE_FORMAT(f.fecha_emision, '%Y-%m'), d.tipo_linea;

-- RF-20: servicios más vendidos (huéspedes y eventos)
CREATE VIEW vw_servicios_mas_vendidos AS
SELECT s.nombre, c.nombre AS categoria, SUM(x.cantidad) AS unidades, SUM(x.subtotal) AS ingreso
  FROM (SELECT id_servicio, cantidad, subtotal FROM consumo_servicio
        UNION ALL
        SELECT id_servicio, cantidad, subtotal FROM reservacion_salon_servicio) x
  JOIN servicio s ON s.id_servicio = x.id_servicio
  JOIN categoria_servicio c ON c.id_categoria = s.id_categoria
 GROUP BY s.id_servicio, s.nombre, c.nombre;

-- RF-19: eventos, ingresos y montos retenidos por cancelación
CREATE VIEW vw_eventos_resumen AS
SELECT rs.codigo, sa.nombre AS salon, te.nombre AS tipo_evento, rs.fecha_evento, e.nombre AS estado,
       rs.subtotal_salon + COALESCE((SELECT SUM(subtotal) FROM reservacion_salon_servicio x
                                      WHERE x.id_res_salon = rs.id_res_salon), 0) AS monto_contratado,
       COALESCE(ca.monto_reembolso, 0) AS reembolsado, COALESCE(ca.monto_retenido, 0) AS retenido
  FROM reservacion_salon rs
  JOIN salon sa ON sa.id_salon = rs.id_salon
  JOIN tipo_evento te ON te.id_tipo_evento = rs.id_tipo_evento
  JOIN estado_reservacion e ON e.id_estado_res = rs.id_estado_res
  LEFT JOIN cancelacion ca ON ca.id_res_salon = rs.id_res_salon;

-- RF-29: cierres de caja con diferencias
CREATE VIEW vw_cierres_caja AS
SELECT t.id_turno, u.nombre_completo AS recepcionista, t.fecha_apertura, t.fecha_cierre,
       t.monto_inicial, t.efectivo_esperado, t.efectivo_contado, t.diferencia, t.estado
  FROM turno_caja t JOIN usuario u ON u.id_usuario = t.id_usuario;

-- RF-26: tareas de mantenimiento y su costo
CREATE VIEW vw_mantenimiento AS
SELECT h.numero AS habitacion, tt.nombre AS tipo, et.nombre AS estado, t.prioridad,
       t.fecha_reporte, t.fecha_fin,
       TIMESTAMPDIFF(MINUTE, t.fecha_reporte, t.fecha_fin) AS minutos_atencion, t.costo
  FROM tarea_habitacion t
  JOIN habitacion h ON h.id_habitacion = t.id_habitacion
  JOIN tipo_tarea tt ON tt.id_tipo_tarea = t.id_tipo_tarea
  JOIN estado_tarea et ON et.id_estado_tarea = t.id_estado_tarea;

-- =====================================================================
-- Datos de prueba
-- =====================================================================

INSERT INTO rol (nombre, descripcion) VALUES
 ('Administrador', 'Gerente: acceso completo, tarifas, usuarios, reportes y bitácora'),
 ('Recepcionista', 'Reservaciones, eventos, check-in, check-out, facturación y caja'),
 ('Mantenimiento', 'Solo sus tareas de limpieza y mantenimiento');
-- Contraseñas de prueba: gerente = Admin2026*, recepción = Recep2026*, mantenimiento (1 y 2) = Mant2026*
INSERT INTO usuario (id_rol, username, password_hash, nombre_completo, correo) VALUES
 (1, 'gerente', '$2b$10$QqHXE8QOXBnrxNzC7Dx9B.pqjBYNJ8FVPoddVqVczZH33YWLpjYRG', 'Óscar Ramón Matute Aguilar', 'gerencia@hotelvistamar.hn'),
 (2, 'recepcion1', '$2b$10$jEDVCnDJPSjMsGAXLoMfeeru.D9kymov2g8fOie/OBjpywBrDzFuC', 'Dunia Marisol Cálix Bonilla', 'recepcion@hotelvistamar.hn'),
 (2, 'recepcion2', '$2b$10$UapldROvp7zayCUW2QVMJ.silGLAZMY8gGzWTzdltM6fVfuhqzt1G', 'Wilmer Josué Andino Funes', NULL),
 (3, 'mantenimiento1', '$2b$10$WhKYaEGZo4ZZYlpHf7mT5u9F9bHT37gFTSaGoMX4uZCkRdDVZYSLu', 'Santos Reinaldo Euceda Lagos', NULL),
 (3, 'mantenimiento2', '$2b$10$WhKYaEGZo4ZZYlpHf7mT5u9F9bHT37gFTSaGoMX4uZCkRdDVZYSLu', 'Iris Yolany Padilla Turcios', NULL);

INSERT INTO tipo_documento (nombre) VALUES ('DNI'), ('Pasaporte'), ('Carné de residente');
INSERT INTO pais (nombre, codigo_iso) VALUES ('Honduras','HN'), ('El Salvador','SV'), ('Nicaragua','NI'),
 ('Guatemala','GT'), ('Costa Rica','CR'), ('Estados Unidos','US'), ('México','MX');
INSERT INTO cliente (id_tipo_doc, numero_documento, id_pais, nombre, apellido, telefono, correo, rtn) VALUES
 (1, '0601-1990-01234', 1, 'Glenda Carolina', 'Maradiaga Zúniga', '9876-5432', 'glenda.maradiaga@gmail.com', NULL),
 (1, '0801-1985-04567', 1, 'Nelson Armando', 'Godoy Velásquez', '3345-1122', NULL, '08011985045671'),
 (2, 'A01234567', 2, 'Roxana Elizabeth', 'Portillo Guevara', '+503 7012-3344', 'roxana.portillo@outlook.com', NULL),
 (1, '0615-1998-00321', 1, 'Elvin Alexander', 'Ramos Sevilla', '8899-0011', NULL, NULL),
 (1, '0601-1995-07788', 1, 'Yessenia Lizeth', 'Ordóñez Bustillo', '9512-3478', 'yessenia.ordonez@yahoo.com', NULL),
 (1, '0601-1979-00456', 1, 'Cooperativa', 'Mixta Choluteca Ltda.', '2782-0450', 'admin@coopcholuteca.hn', '06019000123456');

INSERT INTO tipo_habitacion (nombre, descripcion, capacidad_max, precio_base, recargo_checkin) VALUES
 ('Sencilla', '1 cama matrimonial, A/C, TV', 2, 900.00, 150.00),
 ('Doble', '2 camas matrimoniales, A/C, TV', 4, 1200.00, 200.00),
 ('Junior Suite', 'Cama king, sala pequeña, vista al jardín', 3, 1800.00, 300.00),
 ('Suite familiar', '2 habitaciones, 2 baños, cocineta', 6, 2500.00, 400.00);
INSERT INTO estado_habitacion (nombre) VALUES ('Disponible'), ('Ocupada'), ('Sucia'), ('En limpieza'), ('Mantenimiento');
INSERT INTO habitacion (id_tipo, id_estado_hab, numero, piso, observaciones) VALUES
 (1,1,'101',1,'Acceso para silla de ruedas'), (2,1,'102',1,NULL), (1,1,'103',1,NULL),
 (2,5,'104',1,NULL), (2,1,'105',1,NULL), (1,1,'106',1,NULL),
 (3,2,'201',2,'Vista al jardín'), (1,2,'202',2,NULL), (2,1,'203',2,NULL),
 (2,1,'204',2,NULL), (4,1,'205',2,'Cocineta equipada'), (3,1,'206',2,NULL);
INSERT INTO temporada (nombre, fecha_inicio, fecha_fin, ajuste_porcentaje) VALUES
 ('Temporada baja', '2026-09-01', '2026-10-31', -10.00),
 ('Navidad y Año Nuevo', '2026-12-20', '2027-01-02', 20.00),
 ('Semana Santa 2027', '2027-03-21', '2027-03-28', 25.00);

INSERT INTO canal_reserva (nombre) VALUES ('Teléfono'), ('WhatsApp'), ('Presencial'), ('Facebook'), ('Booking');
INSERT INTO estado_reservacion (nombre) VALUES ('Pendiente'), ('Confirmada'), ('En curso'), ('Finalizada'), ('Cancelada'), ('No se presentó');
INSERT INTO reservacion (codigo, id_cliente, id_canal, id_estado_res, id_usuario, fecha_entrada, fecha_salida, num_adultos, num_ninos, observaciones, fecha_registro) VALUES
 ('RV-2026-0001', 1, 2, 4, 2, '2026-11-20', '2026-11-23', 2, 0, NULL, '2026-11-15 10:20:00'),
 ('RV-2026-0002', 2, 1, 3, 2, '2026-11-28', '2026-12-01', 3, 1, 'Grupo de trabajo, factura con RTN', '2026-11-25 09:00:00'),
 ('RV-2026-0003', 3, 5, 2, 3, '2026-12-22', '2026-12-26', 2, 3, 'Cuna para bebé', '2026-11-27 18:45:00'),
 ('RV-2026-0004', 4, 3, 5, 2, '2026-12-05', '2026-12-07', 1, 0, NULL, '2026-11-20 14:10:00');
INSERT INTO reservacion_habitacion (id_reservacion, id_habitacion, id_temporada, precio_noche, subtotal_alojamiento, recargo_checkin, checkin_real, checkout_real) VALUES
 (1, 2, NULL, 1200.00, 3600.00, 200.00, '2026-11-20 13:00:00', '2026-11-23 11:00:00'),
 (2, 7, NULL, 1800.00, 5400.00, 0.00, '2026-11-28 15:30:00', NULL),
 (2, 8, NULL, 900.00, 2700.00, 0.00, '2026-11-28 15:35:00', NULL),
 (3, 11, 2, 3000.00, 12000.00, 0.00, NULL, NULL),
 (4, 3, NULL, 900.00, 1800.00, 0.00, NULL, NULL);

INSERT INTO categoria_servicio (nombre, aplica_a) VALUES ('Alimentos','Habitacion'), ('Lavandería','Habitacion'),
 ('Transporte','Habitacion'), ('Tours','Habitacion'), ('Decoración','Evento'), ('Catering','Evento'), ('Audiovisual','Evento');
INSERT INTO servicio (id_categoria, nombre, precio, unidad) VALUES
 (1, 'Desayuno buffet', 180.00, 'por persona'),
 (2, 'Lavandería por pieza', 60.00, 'por pieza'),
 (3, 'Traslado a la frontera El Guasaule', 800.00, 'por viaje'),
 (4, 'Tour Cedeño y Golfo de Fonseca', 1200.00, 'por persona'),
 (5, 'Decoración básica', 3500.00, 'por evento'),
 (5, 'Decoración premium', 8000.00, 'por evento'),
 (6, 'Menú plato fuerte', 350.00, 'por persona'),
 (6, 'Coffee break', 120.00, 'por persona'),
 (7, 'Proyector y sonido', 1500.00, 'por evento');
INSERT INTO consumo_servicio (id_res_hab, id_servicio, id_usuario, cantidad, precio_unitario, subtotal, fecha_consumo) VALUES
 (1, 1, 2, 4, 180.00, 720.00, '2026-11-21 07:30:00'),
 (1, 2, 2, 3, 60.00, 180.00, '2026-11-22 09:00:00'),
 (2, 1, 2, 4, 180.00, 720.00, '2026-11-29 07:15:00');

INSERT INTO salon (nombre, capacidad, precio_hora, descripcion) VALUES
 ('Gran Salón Vista Mar', 200, 5000.00, 'Tarima, A/C central, 20 mesas redondas'),
 ('Sala Executive Boardroom', 30, 1500.00, 'Mesa de juntas, pantalla de 75 pulgadas');
INSERT INTO tipo_evento (nombre) VALUES ('Boda'), ('Quince años'), ('Conferencia'), ('Capacitación'), ('Graduación'), ('Cumpleaños');
INSERT INTO reservacion_salon (codigo, id_salon, id_cliente, id_tipo_evento, id_estado_res, id_usuario, fecha_evento, hora_inicio, hora_fin, num_invitados, precio_hora, subtotal_salon, anticipo_requerido, observaciones, fecha_registro) VALUES
 ('EV-2026-0001', 1, 5, 1, 2, 2, '2026-12-12', '16:00', '22:00', 150, 5000.00, 30000.00, 45250.00, 'Montaje imperial, menú de pollo', '2026-11-15 11:00:00'),
 ('EV-2026-0002', 2, 6, 4, 5, 3, '2026-12-15', '08:00', '12:00', 25, 1500.00, 6000.00, 5250.00, NULL, '2026-11-10 16:00:00');
INSERT INTO reservacion_salon_servicio (id_res_salon, id_servicio, cantidad, precio_unitario, subtotal) VALUES
 (1, 6, 1, 8000.00, 8000.00), (1, 7, 150, 350.00, 52500.00),
 (2, 8, 25, 120.00, 3000.00), (2, 9, 1, 1500.00, 1500.00);
INSERT INTO politica_cancelacion (aplica_a, dias_min_anticipacion, porcentaje_reembolso, descripcion) VALUES
 ('Habitacion', 3, 100.00, 'Cancelación con 3 días o más: reembolso total'),
 ('Habitacion', 1, 50.00, 'Cancelación con 1 o 2 días: reembolso del 50 %'),
 ('Habitacion', 0, 0.00, 'Cancelación el mismo día: sin reembolso'),
 ('Evento', 30, 90.00, 'Con 30 días o más: se devuelve el 90 % del anticipo'),
 ('Evento', 15, 50.00, 'Entre 15 y 29 días: se devuelve el 50 %'),
 ('Evento', 0, 0.00, 'Con menos de 15 días: sin reembolso');

INSERT INTO cai (numero_cai, prefijo, correlativo_inicial, correlativo_final, correlativo_actual, fecha_limite) VALUES
 ('3A7F21-9C04B2-E1D58A-6F3B90-7C2E41-5D', '000-001-01-', 1, 5000, 3, '2027-06-30');
INSERT INTO factura (id_cai, numero, id_cliente, id_reservacion, id_res_salon, id_usuario, tipo, fecha_emision, subtotal, isv, impuesto_turismo, total) VALUES
 (1, '000-001-01-00000001', 6, NULL, 2, 3, 'Anticipo', '2026-11-10 16:10:00', 5250.00, 787.50, 0.00, 6037.50),
 (1, '000-001-01-00000002', 5, NULL, 1, 2, 'Anticipo', '2026-11-15 11:10:00', 45250.00, 6787.50, 0.00, 52037.50),
 (1, '000-001-01-00000003', 1, 1, NULL, 2, 'Final', '2026-11-23 11:05:00', 4700.00, 705.00, 144.00, 5549.00);
INSERT INTO factura_detalle (id_factura, tipo_linea, concepto, cantidad, precio_unitario, subtotal) VALUES
 (1, 'Salon', 'Anticipo 50 % evento EV-2026-0002', 1, 5250.00, 5250.00),
 (2, 'Salon', 'Anticipo 50 % evento EV-2026-0001', 1, 45250.00, 45250.00),
 (3, 'Alojamiento', 'Hab. 102 Doble, 3 noches', 3, 1200.00, 3600.00),
 (3, 'Recargo', 'Check-in anticipado hab. 102', 1, 200.00, 200.00),
 (3, 'Servicio', 'Desayuno buffet', 4, 180.00, 720.00),
 (3, 'Servicio', 'Lavandería por pieza', 3, 60.00, 180.00);
INSERT INTO metodo_pago (nombre, requiere_referencia) VALUES ('Efectivo', FALSE), ('Tarjeta', TRUE), ('Transferencia', TRUE), ('Depósito', TRUE);

INSERT INTO cancelacion (id_reservacion, id_res_salon, id_politica, id_usuario, fecha_cancelacion, motivo, monto_pagado, monto_reembolso, monto_retenido) VALUES
 (4, NULL, 1, 2, '2026-11-25 10:00:00', 'Cambio de viaje', 0.00, 0.00, 0.00),
 (NULL, 2, 5, 3, '2026-11-26 15:20:00', 'La capacitación se pospuso', 6037.50, 3018.75, 3018.75);

-- Turnos y pagos: cada turno se abre, recibe sus pagos y luego se cierra con el procedimiento
INSERT INTO turno_caja (id_usuario, fecha_apertura, monto_inicial) VALUES (3, '2026-11-10 07:00:00', 2000.00);
INSERT INTO pago (id_factura, id_metodo, id_turno, id_cancelacion, tipo, monto, referencia, fecha_pago) VALUES
 (1, 2, 1, NULL, 'Cobro', 6037.50, 'VOUCHER 004512', '2026-11-10 16:12:00');
CALL sp_cerrar_turno(1, 2000.00, NULL);
INSERT INTO turno_caja (id_usuario, fecha_apertura, monto_inicial) VALUES (2, '2026-11-15 07:00:00', 2000.00);
INSERT INTO pago (id_factura, id_metodo, id_turno, id_cancelacion, tipo, monto, referencia, fecha_pago) VALUES
 (2, 3, 2, NULL, 'Cobro', 52037.50, 'BAC TRF 88120934', '2026-11-15 11:15:00');
CALL sp_cerrar_turno(2, 2000.00, NULL);
INSERT INTO turno_caja (id_usuario, fecha_apertura, monto_inicial) VALUES (2, '2026-11-23 07:00:00', 2000.00);
INSERT INTO pago (id_factura, id_metodo, id_turno, id_cancelacion, tipo, monto, referencia, fecha_pago) VALUES
 (3, 1, 3, NULL, 'Cobro', 5549.00, NULL, '2026-11-23 11:06:00');
CALL sp_cerrar_turno(3, 7500.00, 'Faltante de L 49.00 por cambio entregado de más');
INSERT INTO turno_caja (id_usuario, fecha_apertura, monto_inicial) VALUES (3, '2026-11-26 15:00:00', 2000.00);
INSERT INTO pago (id_factura, id_metodo, id_turno, id_cancelacion, tipo, monto, referencia, fecha_pago) VALUES
 (1, 3, 4, 2, 'Reembolso', 3018.75, 'BAC TRF 88177410', '2026-11-26 15:30:00');
CALL sp_cerrar_turno(4, 2000.00, NULL);
-- Horas reales de cierre de los turnos de prueba
UPDATE turno_caja SET fecha_cierre = DATE_ADD(fecha_apertura, INTERVAL 8 HOUR) WHERE id_turno <= 4;
INSERT INTO turno_caja (id_usuario, fecha_apertura, monto_inicial) VALUES (2, '2026-11-29 07:00:00', 2000.00);

INSERT INTO tipo_tarea (nombre, bloquea_habitacion) VALUES ('Limpieza de salida', FALSE), ('Limpieza diaria', FALSE),
 ('Mantenimiento correctivo', TRUE), ('Mantenimiento preventivo', TRUE);
INSERT INTO estado_tarea (nombre) VALUES ('Pendiente'), ('En proceso'), ('Terminada'), ('Cancelada');
INSERT INTO tarea_habitacion (id_habitacion, id_tipo_tarea, id_estado_tarea, id_usuario_reporta, id_usuario_asignado, prioridad, descripcion, fecha_reporte, fecha_inicio, fecha_fin, costo) VALUES
 (2, 1, 3, 2, 4, 'Media', 'Limpieza después del check-out de RV-2026-0001', '2026-11-23 11:05:00', '2026-11-23 11:30:00', '2026-11-23 12:10:00', 0.00),
 (4, 3, 2, 2, 4, 'Alta', 'El aire acondicionado no enfría', '2026-11-28 09:00:00', '2026-11-28 10:00:00', NULL, 0.00),
 (6, 4, 3, 1, 4, 'Baja', 'Cambio de filtros del A/C', '2026-11-18 08:00:00', '2026-11-18 08:30:00', '2026-11-18 09:15:00', 350.00),
 (8, 2, 1, 2, NULL, 'Media', 'Limpieza diaria del huésped', '2026-11-29 08:00:00', NULL, NULL, 0.00);

INSERT INTO bitacora (id_usuario, accion, tabla_afectada, id_registro, detalle, fecha_hora) VALUES
 (2, 'LOGIN', NULL, NULL, 'Inicio de sesión', '2026-11-25 10:00:00'),
 (2, 'CANCELAR', 'reservacion', 4, 'Cancelación RV-2026-0004', '2026-11-25 10:00:30'),
 (3, 'CANCELAR', 'reservacion_salon', 2, 'Cancelación EV-2026-0002 con reembolso de L 3,018.75', '2026-11-26 15:20:00'),
 (2, 'CIERRE_CAJA', 'turno_caja', 3, 'Diferencia de L -49.00', '2026-11-23 15:00:00');
