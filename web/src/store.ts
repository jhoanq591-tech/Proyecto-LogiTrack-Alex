import { useSyncExternalStore } from 'react';
import { claveInventario, crearEstadoInicial, type Estado } from './data/seed';
import type {
  ApiError,
  Auditoria,
  Bodega,
  Categoria,
  Detalle,
  Instantanea,
  Movimiento,
  Producto,
  Resultado,
  Rol,
  Sesion,
  TipoMovimiento,
  TipoOperacion,
} from './types';

// Almacén en memoria que imita las reglas del backend. Al recargar la página, los datos vuelven al inicio.

export const VIDA_TOKEN_MS = 15 * 60 * 1000;
const CLAVE_SESION = 'logitrack-demo-sesion';
export const STOCK_BAJO = 10;

interface Raiz {
  datos: Estado;
  sesion: Sesion | null;
}

function leerSesion(): Sesion | null {
  try {
    const texto = sessionStorage.getItem(CLAVE_SESION);
    return texto ? (JSON.parse(texto) as Sesion) : null;
  } catch {
    return null;
  }
}

function guardarSesion(sesion: Sesion | null): void {
  if (sesion) sessionStorage.setItem(CLAVE_SESION, JSON.stringify(sesion));
  else sessionStorage.removeItem(CLAVE_SESION);
}

let raiz: Raiz = { datos: crearEstadoInicial(), sesion: leerSesion() };
const oyentes = new Set<() => void>();

function publicar(cambio: Partial<Raiz>): void {
  raiz = { ...raiz, ...cambio };
  oyentes.forEach((oyente) => oyente());
}

export function useStore(): Raiz {
  return useSyncExternalStore(
    (oyente) => {
      oyentes.add(oyente);
      return () => oyentes.delete(oyente);
    },
    () => raiz,
  );
}

// ---------- utilidades ----------

const NOMBRES_HTTP: Record<number, string> = {
  400: 'Bad Request',
  401: 'Unauthorized',
  403: 'Forbidden',
  404: 'Not Found',
  409: 'Conflict',
};

function errorDe(status: number, message: string, path: string): ApiError {
  return {
    timestamp: new Date().toISOString().slice(0, -1),
    status,
    error: NOMBRES_HTTP[status] ?? 'Error',
    message,
    path,
  };
}

function fallo<T>(status: number, message: string, path: string): Resultado<T> {
  return { ok: false, error: errorDe(status, message, path) };
}

const exito = <T>(data: T): Resultado<T> => ({ ok: true, data });

/** Comprueba sesión vigente y rol, como lo hacen el filtro JWT y SecurityConfig. */
function autorizar(path: string, soloAdmin: boolean): ApiError | null {
  const { sesion } = raiz;
  if (!sesion) return errorDe(401, 'Se requiere autenticación', path);
  if (sesion.expiraEn <= Date.now()) return errorDe(401, 'El token ha expirado', path);
  if (soloAdmin && sesion.rol !== 'ADMIN') return errorDe(403, 'No tienes permisos para este recurso', path);
  return null;
}

const actor = (): string => raiz.sesion?.nombre ?? 'Anónimo';

function instantaneaProducto(producto: Producto): Instantanea {
  return { nombre: producto.nombre, categoriaId: producto.categoriaId, stock: producto.stock, precio: producto.precio };
}

function auditar(
  datos: Estado,
  operacion: TipoOperacion,
  entidad: string,
  entidadId: number,
  antes: Instantanea | null,
  despues: Instantanea | null,
): Estado {
  const registro: Auditoria = {
    id: datos.siguienteId.auditoria,
    operacion,
    fecha: new Date().toISOString(),
    usuario: actor(),
    entidad,
    entidadId,
    valoresAnteriores: antes,
    valoresNuevos: despues,
  };
  return {
    ...datos,
    auditorias: [registro, ...datos.auditorias],
    siguienteId: { ...datos.siguienteId, auditoria: datos.siguienteId.auditoria + 1 },
  };
}

function validarTexto(valor: string, campo: string, max: number): string | null {
  if (!valor.trim()) return `El ${campo} es obligatorio`;
  if (valor.trim().length > max) return `El ${campo} admite máximo ${max} caracteres`;
  return null;
}

const unirErrores = (errores: Array<string | null>): string | null => {
  const reales = errores.filter((e): e is string => e !== null);
  return reales.length ? reales.join('; ') : null;
};

export const unidades = (datos: Estado, bodegaId: number, productoId: number): number =>
  datos.inventario[claveInventario(bodegaId, productoId)] ?? 0;

export const ocupacion = (datos: Estado, bodegaId: number): number =>
  Object.entries(datos.inventario).reduce((suma, [clave, cantidad]) => {
    return clave.startsWith(`${bodegaId}-`) ? suma + cantidad : suma;
  }, 0);

// ---------- sesión ----------

const formatoCorreo = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export function iniciarSesion(email: string, password: string): Resultado<Sesion> {
  const mensaje = unirErrores([
    !email.trim() ? 'El correo es obligatorio' : !formatoCorreo.test(email.trim()) ? 'El correo no tiene un formato válido' : null,
    !password ? 'La contraseña es obligatoria' : null,
  ]);
  if (mensaje) return fallo(400, mensaje, '/auth/login');
  const rol: Rol = email.toLowerCase().includes('empleado') ? 'EMPLEADO' : 'ADMIN';
  const nombre = rol === 'ADMIN' ? 'Administrador' : 'Empleado Demo';
  return abrirSesion(nombre, email.trim().toLowerCase(), rol);
}

export function registrarUsuario(nombre: string, email: string, password: string, rol: Rol): Resultado<Sesion> {
  const mensaje = unirErrores([
    validarTexto(nombre, 'nombre', 100),
    !email.trim() ? 'El correo es obligatorio' : !formatoCorreo.test(email.trim()) ? 'El correo no tiene un formato válido' : null,
    !password ? 'La contraseña es obligatoria' : password.length < 8 || password.length > 72 ? 'La contraseña debe tener entre 8 y 72 caracteres' : null,
  ]);
  if (mensaje) return fallo(400, mensaje, '/auth/register');
  return abrirSesion(nombre.trim(), email.trim().toLowerCase(), rol);
}

function abrirSesion(nombre: string, email: string, rol: Rol): Resultado<Sesion> {
  const sesion: Sesion = { nombre, email, rol, expiraEn: Date.now() + VIDA_TOKEN_MS };
  guardarSesion(sesion);
  publicar({ sesion });
  return exito(sesion);
}

/** POST /auth/refresh: el refresh token rota y se emite un token de acceso nuevo. */
export function renovarToken(): void {
  if (!raiz.sesion) return;
  const sesion = { ...raiz.sesion, expiraEn: Date.now() + VIDA_TOKEN_MS };
  guardarSesion(sesion);
  publicar({ sesion });
}

export function cerrarSesion(): void {
  guardarSesion(null);
  publicar({ sesion: null });
}

// ---------- categorías ----------

export function guardarCategoria(id: number | null, nombre: string, descripcion: string): Resultado<Categoria> {
  const path = id ? `/categorias/${id}` : '/categorias';
  const denegado = autorizar(path, true);
  if (denegado) return { ok: false, error: denegado };
  const mensaje = unirErrores([
    validarTexto(nombre, 'nombre', 80),
    descripcion.length > 255 ? 'La descripción admite máximo 255 caracteres' : null,
  ]);
  if (mensaje) return fallo(400, mensaje, path);
  const limpio = nombre.trim();
  const { datos } = raiz;
  if (datos.categorias.some((c) => c.id !== id && c.nombre.toLowerCase() === limpio.toLowerCase())) {
    return fallo(409, `Ya existe una categoría con el nombre '${limpio}'`, path);
  }
  if (id === null) {
    const nueva: Categoria = { id: datos.siguienteId.categoria, nombre: limpio, descripcion: descripcion.trim() };
    let siguiente: Estado = {
      ...datos,
      categorias: [...datos.categorias, nueva],
      siguienteId: { ...datos.siguienteId, categoria: nueva.id + 1 },
    };
    siguiente = auditar(siguiente, 'INSERT', 'Categoria', nueva.id, null, { nombre: nueva.nombre, descripcion: nueva.descripcion });
    publicar({ datos: siguiente });
    return exito(nueva);
  }
  const actual = datos.categorias.find((c) => c.id === id);
  if (!actual) return fallo(404, `Categoría no encontrada con id ${id}`, path);
  const editada: Categoria = { ...actual, nombre: limpio, descripcion: descripcion.trim() };
  const siguiente = auditar(
    { ...datos, categorias: datos.categorias.map((c) => (c.id === id ? editada : c)) },
    'UPDATE',
    'Categoria',
    id,
    { nombre: actual.nombre, descripcion: actual.descripcion },
    { nombre: editada.nombre, descripcion: editada.descripcion },
  );
  publicar({ datos: siguiente });
  return exito(editada);
}

export function eliminarCategoria(id: number): Resultado<null> {
  const path = `/categorias/${id}`;
  const denegado = autorizar(path, true);
  if (denegado) return { ok: false, error: denegado };
  const { datos } = raiz;
  const actual = datos.categorias.find((c) => c.id === id);
  if (!actual) return fallo(404, `Categoría no encontrada con id ${id}`, path);
  if (datos.productos.some((p) => p.categoriaId === id)) {
    return fallo(409, 'La categoría tiene productos asociados y no puede eliminarse', path);
  }
  const siguiente = auditar(
    { ...datos, categorias: datos.categorias.filter((c) => c.id !== id) },
    'DELETE',
    'Categoria',
    id,
    { nombre: actual.nombre, descripcion: actual.descripcion },
    null,
  );
  publicar({ datos: siguiente });
  return exito(null);
}

// ---------- bodegas ----------

export interface DatosBodega {
  nombre: string;
  ubicacion: string;
  capacidad: number;
  encargado: string;
}

export function guardarBodega(id: number | null, valores: DatosBodega): Resultado<Bodega> {
  const path = id ? `/bodegas/${id}` : '/bodegas';
  const denegado = autorizar(path, true);
  if (denegado) return { ok: false, error: denegado };
  const mensaje = unirErrores([
    validarTexto(valores.nombre, 'nombre', 100),
    validarTexto(valores.ubicacion, 'ubicación', 150),
    !Number.isFinite(valores.capacidad) || valores.capacidad < 1 ? 'La capacidad debe ser mayor a 0' : null,
    validarTexto(valores.encargado, 'encargado', 100),
  ]);
  if (mensaje) return fallo(400, mensaje, path);
  const { datos } = raiz;
  const limpio = {
    nombre: valores.nombre.trim(),
    ubicacion: valores.ubicacion.trim(),
    capacidad: Math.trunc(valores.capacidad),
    encargado: valores.encargado.trim(),
  };
  if (id === null) {
    const nueva: Bodega = { id: datos.siguienteId.bodega, ...limpio };
    let siguiente: Estado = {
      ...datos,
      bodegas: [...datos.bodegas, nueva],
      siguienteId: { ...datos.siguienteId, bodega: nueva.id + 1 },
    };
    siguiente = auditar(siguiente, 'INSERT', 'Bodega', nueva.id, null, { ...limpio });
    publicar({ datos: siguiente });
    return exito(nueva);
  }
  const actual = datos.bodegas.find((b) => b.id === id);
  if (!actual) return fallo(404, `Bodega no encontrada con id ${id}`, path);
  const editada: Bodega = { ...actual, ...limpio };
  const { id: _omitido, ...antes } = actual;
  void _omitido;
  const siguiente = auditar(
    { ...datos, bodegas: datos.bodegas.map((b) => (b.id === id ? editada : b)) },
    'UPDATE',
    'Bodega',
    id,
    antes,
    { ...limpio },
  );
  publicar({ datos: siguiente });
  return exito(editada);
}

export function eliminarBodega(id: number): Resultado<null> {
  const path = `/bodegas/${id}`;
  const denegado = autorizar(path, true);
  if (denegado) return { ok: false, error: denegado };
  const { datos } = raiz;
  const actual = datos.bodegas.find((b) => b.id === id);
  if (!actual) return fallo(404, `Bodega no encontrada con id ${id}`, path);
  const conMovimientos = datos.movimientos.some((m) => m.bodegaOrigenId === id || m.bodegaDestinoId === id);
  if (ocupacion(datos, id) > 0 || conMovimientos) {
    return fallo(409, 'La bodega tiene inventario o movimientos asociados y no puede eliminarse', path);
  }
  const { id: _omitido, ...antes } = actual;
  void _omitido;
  const siguiente = auditar({ ...datos, bodegas: datos.bodegas.filter((b) => b.id !== id) }, 'DELETE', 'Bodega', id, antes, null);
  publicar({ datos: siguiente });
  return exito(null);
}

// ---------- productos ----------

export interface DatosProducto {
  nombre: string;
  categoriaId: number | null;
  stock: number;
  precio: number;
}

export function guardarProducto(id: number | null, valores: DatosProducto): Resultado<Producto> {
  const path = id ? `/productos/${id}` : '/productos';
  const denegado = autorizar(path, true);
  if (denegado) return { ok: false, error: denegado };
  const mensaje = unirErrores([
    validarTexto(valores.nombre, 'nombre', 120),
    valores.categoriaId === null ? 'La categoría es obligatoria' : null,
    !Number.isFinite(valores.stock) ? 'El stock es obligatorio' : valores.stock < 0 ? 'El stock no puede ser negativo' : null,
    !Number.isFinite(valores.precio) ? 'El precio es obligatorio' : valores.precio < 0 ? 'El precio no puede ser negativo' : null,
  ]);
  if (mensaje) return fallo(400, mensaje, path);
  const { datos } = raiz;
  if (!datos.categorias.some((c) => c.id === valores.categoriaId)) {
    return fallo(404, `Categoría no encontrada con id ${valores.categoriaId}`, path);
  }
  const limpio = {
    nombre: valores.nombre.trim(),
    categoriaId: valores.categoriaId as number,
    stock: Math.trunc(valores.stock),
    precio: valores.precio,
  };
  if (id === null) {
    const nuevo: Producto = { id: datos.siguienteId.producto, ...limpio };
    let siguiente: Estado = {
      ...datos,
      productos: [...datos.productos, nuevo],
      siguienteId: { ...datos.siguienteId, producto: nuevo.id + 1 },
    };
    siguiente = auditar(siguiente, 'INSERT', 'Producto', nuevo.id, null, instantaneaProducto(nuevo));
    publicar({ datos: siguiente });
    return exito(nuevo);
  }
  const actual = datos.productos.find((p) => p.id === id);
  if (!actual) return fallo(404, `Producto no encontrado con id ${id}`, path);
  const editado: Producto = { ...actual, ...limpio };
  const siguiente = auditar(
    { ...datos, productos: datos.productos.map((p) => (p.id === id ? editado : p)) },
    'UPDATE',
    'Producto',
    id,
    instantaneaProducto(actual),
    instantaneaProducto(editado),
  );
  publicar({ datos: siguiente });
  return exito(editado);
}

export function eliminarProducto(id: number): Resultado<null> {
  const path = `/productos/${id}`;
  const denegado = autorizar(path, true);
  if (denegado) return { ok: false, error: denegado };
  const { datos } = raiz;
  const actual = datos.productos.find((p) => p.id === id);
  if (!actual) return fallo(404, `Producto no encontrado con id ${id}`, path);
  const conInventario = Object.entries(datos.inventario).some(([clave, cantidad]) => clave.endsWith(`-${id}`) && cantidad > 0);
  const conMovimientos = datos.movimientos.some((m) => m.detalles.some((d) => d.productoId === id));
  if (conInventario || conMovimientos) {
    return fallo(409, 'El producto tiene inventario o movimientos asociados y no puede eliminarse', path);
  }
  const siguiente = auditar(
    { ...datos, productos: datos.productos.filter((p) => p.id !== id) },
    'DELETE',
    'Producto',
    id,
    instantaneaProducto(actual),
    null,
  );
  publicar({ datos: siguiente });
  return exito(null);
}

// ---------- movimientos ----------

export interface DatosMovimiento {
  tipo: TipoMovimiento;
  bodegaOrigenId: number | null;
  bodegaDestinoId: number | null;
  detalles: Detalle[];
}

function agrupar(detalles: Detalle[]): Map<number, number> {
  const porProducto = new Map<number, number>();
  detalles.forEach((d) => porProducto.set(d.productoId, (porProducto.get(d.productoId) ?? 0) + d.cantidad));
  return porProducto;
}

/** Aplica (signo 1) o revierte (signo -1) el efecto de un movimiento sobre inventario y stock. */
function aplicarEfecto(datos: Estado, movimiento: Pick<Movimiento, 'tipo' | 'bodegaOrigenId' | 'bodegaDestinoId' | 'detalles'>, signo: 1 | -1) {
  const inventario = { ...datos.inventario };
  const totales = new Map<number, number>();
  agrupar(movimiento.detalles).forEach((cantidad, productoId) => {
    if (movimiento.bodegaOrigenId !== null) {
      const clave = claveInventario(movimiento.bodegaOrigenId, productoId);
      inventario[clave] = (inventario[clave] ?? 0) - signo * cantidad;
    }
    if (movimiento.bodegaDestinoId !== null) {
      const clave = claveInventario(movimiento.bodegaDestinoId, productoId);
      inventario[clave] = (inventario[clave] ?? 0) + signo * cantidad;
    }
    if (movimiento.tipo === 'ENTRADA') totales.set(productoId, signo * cantidad);
    if (movimiento.tipo === 'SALIDA') totales.set(productoId, -signo * cantidad);
  });
  let siguiente: Estado = { ...datos, inventario };
  totales.forEach((delta, productoId) => {
    const antes = siguiente.productos.find((p) => p.id === productoId);
    if (!antes) return;
    const despues = { ...antes, stock: antes.stock + delta };
    siguiente = auditar(
      { ...siguiente, productos: siguiente.productos.map((p) => (p.id === productoId ? despues : p)) },
      'UPDATE',
      'Producto',
      productoId,
      instantaneaProducto(antes),
      instantaneaProducto(despues),
    );
  });
  return siguiente;
}

export function crearMovimiento(valores: DatosMovimiento): Resultado<Movimiento> {
  const path = '/movimientos';
  const denegado = autorizar(path, false);
  if (denegado) return { ok: false, error: denegado };
  const { datos } = raiz;
  const { tipo, bodegaOrigenId, bodegaDestinoId, detalles } = valores;

  const mensaje = unirErrores([
    detalles.length === 0 ? 'Debe incluir al menos un producto' : null,
    detalles.some((d) => !Number.isInteger(d.cantidad) || d.cantidad < 1) ? 'La cantidad debe ser mayor a 0' : null,
    detalles.some((d) => !d.productoId) ? 'El producto es obligatorio' : null,
    tipo === 'ENTRADA' && bodegaDestinoId === null ? 'La bodega de destino es obligatoria en una ENTRADA' : null,
    tipo === 'SALIDA' && bodegaOrigenId === null ? 'La bodega de origen es obligatoria en una SALIDA' : null,
    tipo === 'TRANSFERENCIA' && (bodegaOrigenId === null || bodegaDestinoId === null)
      ? 'La TRANSFERENCIA requiere bodega de origen y de destino'
      : null,
    tipo === 'TRANSFERENCIA' && bodegaOrigenId !== null && bodegaOrigenId === bodegaDestinoId
      ? 'La bodega de origen y la de destino deben ser distintas'
      : null,
  ]);
  if (mensaje) return fallo(400, mensaje, path);

  const nombreBodega = (id: number): string => datos.bodegas.find((b) => b.id === id)?.nombre ?? `#${id}`;
  const porProducto = agrupar(detalles);

  for (const productoId of porProducto.keys()) {
    if (!datos.productos.some((p) => p.id === productoId)) return fallo(404, `Producto no encontrado con id ${productoId}`, path);
  }
  for (const id of [bodegaOrigenId, bodegaDestinoId]) {
    if (id !== null && !datos.bodegas.some((b) => b.id === id)) return fallo(404, `Bodega no encontrada con id ${id}`, path);
  }

  if (bodegaOrigenId !== null && tipo !== 'ENTRADA') {
    for (const [productoId, cantidad] of porProducto) {
      const disponible = unidades(datos, bodegaOrigenId, productoId);
      if (disponible < cantidad) {
        const nombre = datos.productos.find((p) => p.id === productoId)?.nombre ?? `#${productoId}`;
        return fallo(400, `Stock insuficiente de '${nombre}' en ${nombreBodega(bodegaOrigenId)}: disponible ${disponible}, solicitado ${cantidad}`, path);
      }
    }
  }
  if (bodegaDestinoId !== null && tipo !== 'SALIDA') {
    const bodega = datos.bodegas.find((b) => b.id === bodegaDestinoId);
    const requerido = [...porProducto.values()].reduce((suma, c) => suma + c, 0);
    const libre = (bodega?.capacidad ?? 0) - ocupacion(datos, bodegaDestinoId);
    if (requerido > libre) {
      return fallo(400, `La capacidad de ${nombreBodega(bodegaDestinoId)} se excede: espacio libre ${libre}, requerido ${requerido}`, path);
    }
  }

  const movimiento: Movimiento = {
    id: datos.siguienteId.movimiento,
    fecha: new Date().toISOString(),
    tipo,
    usuario: actor(),
    bodegaOrigenId: tipo === 'ENTRADA' ? null : bodegaOrigenId,
    bodegaDestinoId: tipo === 'SALIDA' ? null : bodegaDestinoId,
    detalles: detalles.map((d) => ({ ...d })),
    anulado: false,
    fechaAnulacion: null,
    anuladoPor: null,
    motivoAnulacion: null,
  };
  let siguiente: Estado = {
    ...datos,
    movimientos: [movimiento, ...datos.movimientos],
    siguienteId: { ...datos.siguienteId, movimiento: movimiento.id + 1 },
  };
  siguiente = auditar(siguiente, 'INSERT', 'Movimiento', movimiento.id, null, {
    tipo,
    bodegaOrigenId: movimiento.bodegaOrigenId,
    bodegaDestinoId: movimiento.bodegaDestinoId,
    anulado: false,
  });
  siguiente = aplicarEfecto(siguiente, movimiento, 1);
  publicar({ datos: siguiente });
  return exito(movimiento);
}

export function anularMovimiento(id: number, motivo: string): Resultado<Movimiento> {
  const path = `/movimientos/${id}/anular`;
  const denegado = autorizar(path, true);
  if (denegado) return { ok: false, error: denegado };
  const mensaje = validarTexto(motivo, 'motivo de la anulación', 255);
  if (mensaje) return fallo(400, mensaje, path);
  const { datos } = raiz;
  const actual = datos.movimientos.find((m) => m.id === id);
  if (!actual) return fallo(404, `Movimiento no encontrado con id ${id}`, path);
  if (actual.anulado) return fallo(409, `El movimiento ${id} ya fue anulado`, path);

  // Revertir puede dejar una bodega sin unidades suficientes si ya salieron: se valida como el backend.
  const inverso = { ...actual };
  const destino = actual.bodegaDestinoId;
  if (destino !== null && actual.tipo !== 'SALIDA') {
    for (const [productoId, cantidad] of agrupar(actual.detalles)) {
      if (unidades(datos, destino, productoId) < cantidad) {
        const nombre = datos.productos.find((p) => p.id === productoId)?.nombre ?? `#${productoId}`;
        return fallo(409, `No se puede anular: ya no hay ${cantidad} unidades de '${nombre}' en la bodega de destino`, path);
      }
    }
  }

  const anulado: Movimiento = {
    ...actual,
    anulado: true,
    fechaAnulacion: new Date().toISOString(),
    anuladoPor: actor(),
    motivoAnulacion: motivo.trim(),
  };
  let siguiente: Estado = { ...datos, movimientos: datos.movimientos.map((m) => (m.id === id ? anulado : m)) };
  siguiente = auditar(
    siguiente,
    'UPDATE',
    'Movimiento',
    id,
    { anulado: false, motivoAnulacion: null },
    { anulado: true, motivoAnulacion: anulado.motivoAnulacion },
  );
  siguiente = aplicarEfecto(siguiente, inverso, -1);
  publicar({ datos: siguiente });
  return exito(anulado);
}
