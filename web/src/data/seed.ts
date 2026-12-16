import type { Auditoria, Bodega, Categoria, Movimiento, Producto } from '../types';

// Datos inventados solo para la demostración visual. No hay conexión con el backend.

export interface Estado {
  categorias: Categoria[];
  bodegas: Bodega[];
  productos: Producto[];
  /** Unidades por bodega y producto, con clave "bodegaId-productoId". */
  inventario: Record<string, number>;
  movimientos: Movimiento[];
  auditorias: Auditoria[];
  siguienteId: { categoria: number; bodega: number; producto: number; movimiento: number; auditoria: number };
}

const haceDias = (dias: number, hora = 10): string => {
  const fecha = new Date();
  fecha.setDate(fecha.getDate() - dias);
  fecha.setHours(hora, 15, 0, 0);
  return fecha.toISOString();
};

export const claveInventario = (bodegaId: number, productoId: number): string => `${bodegaId}-${productoId}`;

export function crearEstadoInicial(): Estado {
  const categorias: Categoria[] = [
    { id: 1, nombre: 'Tecnología', descripcion: 'Computación, periféricos y accesorios' },
    { id: 2, nombre: 'Alimentos', descripcion: 'Productos no perecederos' },
    { id: 3, nombre: 'Papelería', descripcion: 'Insumos de oficina' },
    { id: 4, nombre: 'Ferretería', descripcion: 'Herramientas y medición' },
  ];

  const bodegas: Bodega[] = [
    { id: 1, nombre: 'Bodega Central', ubicacion: 'Zona Industrial, Calle 13 #45-20', capacidad: 5000, encargado: 'Laura Gómez' },
    { id: 2, nombre: 'Bodega Norte', ubicacion: 'Autopista Norte km 7', capacidad: 3000, encargado: 'Camilo Rojas' },
    { id: 3, nombre: 'Bodega Sur', ubicacion: 'Av. Boyacá #60-12 Sur', capacidad: 2500, encargado: 'Marta Peña' },
    { id: 4, nombre: 'Bodega Este', ubicacion: 'Vía La Calera km 2', capacidad: 2000, encargado: 'Julián Torres' },
  ];

  const productos: Producto[] = [
    { id: 1, nombre: 'Laptop 15 pulgadas', categoriaId: 1, stock: 25, precio: 2499900 },
    { id: 2, nombre: 'Mouse inalámbrico', categoriaId: 1, stock: 12, precio: 59900 },
    { id: 3, nombre: 'Cable HDMI 2 m', categoriaId: 1, stock: 6, precio: 24900 },
    { id: 4, nombre: 'Arroz 500 g', categoriaId: 2, stock: 300, precio: 3200 },
    { id: 5, nombre: 'Resma papel carta', categoriaId: 3, stock: 50, precio: 18500 },
    { id: 6, nombre: 'Taladro percutor', categoriaId: 4, stock: 7, precio: 189000 },
    { id: 7, nombre: 'Cinta métrica 5 m', categoriaId: 4, stock: 18, precio: 12900 },
    { id: 8, nombre: 'Teclado mecánico', categoriaId: 1, stock: 9, precio: 229000 },
  ];

  const inventario: Record<string, number> = {
    [claveInventario(1, 1)]: 20,
    [claveInventario(2, 1)]: 5,
    [claveInventario(1, 2)]: 8,
    [claveInventario(3, 2)]: 4,
    [claveInventario(1, 3)]: 6,
    [claveInventario(1, 4)]: 200,
    [claveInventario(2, 4)]: 100,
    [claveInventario(1, 5)]: 10,
    [claveInventario(3, 5)]: 40,
    [claveInventario(2, 6)]: 7,
    [claveInventario(4, 7)]: 18,
    [claveInventario(3, 8)]: 9,
  };

  const movimientos: Movimiento[] = [
    { id: 1, fecha: haceDias(9), tipo: 'ENTRADA', usuario: 'Administrador', bodegaOrigenId: null, bodegaDestinoId: 1,
      detalles: [{ productoId: 1, cantidad: 25 }, { productoId: 4, cantidad: 300 }], anulado: false,
      fechaAnulacion: null, anuladoPor: null, motivoAnulacion: null },
    { id: 2, fecha: haceDias(7, 11), tipo: 'TRANSFERENCIA', usuario: 'Administrador', bodegaOrigenId: 1, bodegaDestinoId: 2,
      detalles: [{ productoId: 1, cantidad: 5 }, { productoId: 4, cantidad: 100 }], anulado: false,
      fechaAnulacion: null, anuladoPor: null, motivoAnulacion: null },
    { id: 3, fecha: haceDias(5, 9), tipo: 'SALIDA', usuario: 'Empleado Demo', bodegaOrigenId: 1, bodegaDestinoId: null,
      detalles: [{ productoId: 5, cantidad: 12 }], anulado: true, fechaAnulacion: haceDias(5, 15),
      anuladoPor: 'Administrador', motivoAnulacion: 'Se registró por error en la bodega equivocada' },
    { id: 4, fecha: haceDias(3, 14), tipo: 'ENTRADA', usuario: 'Empleado Demo', bodegaOrigenId: null, bodegaDestinoId: 3,
      detalles: [{ productoId: 5, cantidad: 40 }, { productoId: 8, cantidad: 9 }], anulado: false,
      fechaAnulacion: null, anuladoPor: null, motivoAnulacion: null },
    { id: 5, fecha: haceDias(2, 16), tipo: 'TRANSFERENCIA', usuario: 'Administrador', bodegaOrigenId: 1, bodegaDestinoId: 3,
      detalles: [{ productoId: 2, cantidad: 4 }], anulado: false, fechaAnulacion: null, anuladoPor: null,
      motivoAnulacion: null },
    { id: 6, fecha: haceDias(1, 10), tipo: 'ENTRADA', usuario: 'Administrador', bodegaOrigenId: null, bodegaDestinoId: 4,
      detalles: [{ productoId: 7, cantidad: 18 }], anulado: false, fechaAnulacion: null, anuladoPor: null,
      motivoAnulacion: null },
  ];

  const auditorias: Auditoria[] = [
    { id: 1, operacion: 'INSERT', fecha: haceDias(9), usuario: 'Administrador', entidad: 'Movimiento', entidadId: 1,
      valoresAnteriores: null, valoresNuevos: { tipo: 'ENTRADA', bodegaDestinoId: 1, anulado: false } },
    { id: 2, operacion: 'UPDATE', fecha: haceDias(9), usuario: 'Administrador', entidad: 'Producto', entidadId: 1,
      valoresAnteriores: { nombre: 'Laptop 15 pulgadas', stock: 0 }, valoresNuevos: { nombre: 'Laptop 15 pulgadas', stock: 25 } },
    { id: 3, operacion: 'UPDATE', fecha: haceDias(5, 15), usuario: 'Administrador', entidad: 'Movimiento', entidadId: 3,
      valoresAnteriores: { anulado: false, motivoAnulacion: null },
      valoresNuevos: { anulado: true, motivoAnulacion: 'Se registró por error en la bodega equivocada' } },
    { id: 4, operacion: 'INSERT', fecha: haceDias(3, 14), usuario: 'Empleado Demo', entidad: 'Movimiento', entidadId: 4,
      valoresAnteriores: null, valoresNuevos: { tipo: 'ENTRADA', bodegaDestinoId: 3, anulado: false } },
    { id: 5, operacion: 'INSERT', fecha: haceDias(1, 10), usuario: 'Administrador', entidad: 'Movimiento', entidadId: 6,
      valoresAnteriores: null, valoresNuevos: { tipo: 'ENTRADA', bodegaDestinoId: 4, anulado: false } },
  ];

  return {
    categorias,
    bodegas,
    productos,
    inventario,
    movimientos,
    auditorias,
    siguienteId: { categoria: 5, bodega: 5, producto: 9, movimiento: 7, auditoria: 6 },
  };
}
