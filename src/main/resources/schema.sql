-- LogiTrack: esquema MySQL. Idempotente (se ejecuta en cada arranque).

CREATE TABLE IF NOT EXISTS usuarios (
    id        BIGINT       NOT NULL AUTO_INCREMENT,
    nombre    VARCHAR(100) NOT NULL,
    email     VARCHAR(120) NOT NULL,
    password  VARCHAR(100) NOT NULL,
    rol       VARCHAR(20)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_usuarios_email (email),
    CONSTRAINT ck_usuarios_rol CHECK (rol IN ('ADMIN', 'EMPLEADO'))
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS bodegas (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    nombre     VARCHAR(100) NOT NULL,
    ubicacion  VARCHAR(150) NOT NULL,
    capacidad  INT          NOT NULL,
    encargado  VARCHAR(100) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT ck_bodegas_capacidad CHECK (capacidad > 0)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS categorias (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    nombre       VARCHAR(80)  NOT NULL,
    descripcion  VARCHAR(255) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_categorias_nombre (nombre)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS productos (
    id            BIGINT         NOT NULL AUTO_INCREMENT,
    nombre        VARCHAR(120)   NOT NULL,
    categoria_id  BIGINT         NOT NULL,
    stock         INT            NOT NULL DEFAULT 0,
    precio        DECIMAL(12, 2) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_productos_stock (stock),
    CONSTRAINT fk_productos_categoria FOREIGN KEY (categoria_id) REFERENCES categorias (id),
    CONSTRAINT ck_productos_stock CHECK (stock >= 0),
    CONSTRAINT ck_productos_precio CHECK (precio >= 0)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS inventario_bodega (
    id           BIGINT NOT NULL AUTO_INCREMENT,
    bodega_id    BIGINT NOT NULL,
    producto_id  BIGINT NOT NULL,
    cantidad     INT    NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_inventario_bodega_producto (bodega_id, producto_id),
    CONSTRAINT fk_inventario_bodega FOREIGN KEY (bodega_id) REFERENCES bodegas (id),
    CONSTRAINT fk_inventario_producto FOREIGN KEY (producto_id) REFERENCES productos (id),
    CONSTRAINT ck_inventario_cantidad CHECK (cantidad >= 0)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS movimientos (
    id                 BIGINT      NOT NULL AUTO_INCREMENT,
    fecha              DATETIME    NOT NULL,
    tipo               VARCHAR(20) NOT NULL,
    usuario_id         BIGINT      NOT NULL,
    bodega_origen_id   BIGINT      NULL,
    bodega_destino_id  BIGINT      NULL,
    anulado            TINYINT(1)  NOT NULL DEFAULT 0,
    fecha_anulacion    DATETIME    NULL,
    anulado_por_id     BIGINT      NULL,
    motivo_anulacion   VARCHAR(255) NULL,
    PRIMARY KEY (id),
    KEY idx_movimientos_fecha (fecha),
    CONSTRAINT fk_movimientos_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id),
    CONSTRAINT fk_movimientos_origen FOREIGN KEY (bodega_origen_id) REFERENCES bodegas (id),
    CONSTRAINT fk_movimientos_destino FOREIGN KEY (bodega_destino_id) REFERENCES bodegas (id),
    CONSTRAINT fk_movimientos_anulado_por FOREIGN KEY (anulado_por_id) REFERENCES usuarios (id),
    CONSTRAINT ck_movimientos_tipo CHECK (tipo IN ('ENTRADA', 'SALIDA', 'TRANSFERENCIA'))
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS detalle_movimiento (
    id             BIGINT NOT NULL AUTO_INCREMENT,
    movimiento_id  BIGINT NOT NULL,
    producto_id    BIGINT NOT NULL,
    cantidad       INT    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_detalle_movimiento FOREIGN KEY (movimiento_id) REFERENCES movimientos (id),
    CONSTRAINT fk_detalle_producto FOREIGN KEY (producto_id) REFERENCES productos (id),
    CONSTRAINT ck_detalle_cantidad CHECK (cantidad > 0)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS auditorias (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    operacion           VARCHAR(10)  NOT NULL,
    fecha               DATETIME     NOT NULL,
    usuario             VARCHAR(120) NOT NULL,
    entidad             VARCHAR(60)  NOT NULL,
    entidad_id          BIGINT       NULL,
    valores_anteriores  TEXT         NULL,
    valores_nuevos      TEXT         NULL,
    PRIMARY KEY (id),
    KEY idx_auditorias_usuario (usuario),
    KEY idx_auditorias_operacion (operacion),
    CONSTRAINT ck_auditorias_operacion CHECK (operacion IN ('INSERT', 'UPDATE', 'DELETE'))
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS refresh_tokens (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    token_hash  CHAR(64)    NOT NULL,
    usuario_id  BIGINT      NOT NULL,
    expira_en   DATETIME    NOT NULL,
    revocado    TINYINT(1)  NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_refresh_tokens_hash (token_hash),
    KEY idx_refresh_tokens_usuario (usuario_id),
    CONSTRAINT fk_refresh_tokens_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE
) ENGINE = InnoDB;
