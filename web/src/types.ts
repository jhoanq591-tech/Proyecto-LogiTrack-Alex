// Mismas formas que los DTO del backend (dto/response y dto/request).

export type Rol = 'ADMIN' | 'EMPLEADO';
export type TipoMovimiento = 'ENTRADA' | 'SALIDA' | 'TRANSFERENCIA';
export type TipoOperacion = 'INSERT' | 'UPDATE' | 'DELETE';

export interface Categoria {
  id: number;
  nombre: string;
  descripcion: string;
}

export interface Bodega {
  id: number;
  nombre: string;
  ubicacion: string;
  capacidad: number;
  encargado: string;
}

export interface Producto {
  id: number;
  nombre: string;
  categoriaId: number;
  stock: number;
  precio: number;
}

export interface Detalle {
  productoId: number;
  cantidad: number;
}

export interface Movimiento {
  id: number;
  fecha: string;
  tipo: TipoMovimiento;
  usuario: string;
  bodegaOrigenId: number | null;
  bodegaDestinoId: number | null;
  detalles: Detalle[];
  anulado: boolean;
  fechaAnulacion: string | null;
  anuladoPor: string | null;
  motivoAnulacion: string | null;
}

export type Instantanea = Record<string, unknown>;

export interface Auditoria {
  id: number;
  operacion: TipoOperacion;
  fecha: string;
  usuario: string;
  entidad: string;
  entidadId: number;
  valoresAnteriores: Instantanea | null;
  valoresNuevos: Instantanea | null;
}

/** Formato uniforme de error (ErrorResponseDto). */
export interface ApiError {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
}

export interface Sesion {
  nombre: string;
  email: string;
  rol: Rol;
  /** Instante (ms) en que vence el token de acceso. */
  expiraEn: number;
}

export type Resultado<T> = { ok: true; data: T } | { ok: false; error: ApiError };
