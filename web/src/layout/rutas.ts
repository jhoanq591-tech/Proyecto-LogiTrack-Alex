import { ArrowLeftRight, ChartColumn, LayoutDashboard, Package, ShieldCheck, Tags, Warehouse, type LucideIcon } from 'lucide-react';

export interface Endpoint {
  metodo: string;
  ruta: string;
}

export interface Ruta {
  path: string;
  titulo: string;
  icono: LucideIcon;
  soloAdmin: boolean;
  resumen: string;
  reglas: string[];
  endpoints: Endpoint[];
}

// Cada pantalla enseña las reglas y los endpoints reales del backend que representa.
export const RUTAS: Ruta[] = [
  {
    path: '/dashboard',
    titulo: 'Dashboard',
    icono: LayoutDashboard,
    soloAdmin: false,
    resumen: 'Vista general del inventario.',
    reglas: [
      'Totales de bodegas, productos y movimientos',
      'Stock de cada bodega frente a su capacidad',
      'Productos más movidos y con stock bajo (menos de 10)',
      'Los cinco últimos movimientos',
    ],
    endpoints: [{ metodo: 'GET', ruta: '/reportes/dashboard' }],
  },
  {
    path: '/categorias',
    titulo: 'Categorías',
    icono: Tags,
    soloAdmin: false,
    resumen: 'Agrupan los productos.',
    reglas: [
      'El nombre no se puede repetir (409)',
      'No se elimina una categoría con productos (409)',
      'Solo el ADMIN crea, edita y elimina',
    ],
    endpoints: [
      { metodo: 'GET', ruta: '/categorias' },
      { metodo: 'POST', ruta: '/categorias' },
      { metodo: 'PUT', ruta: '/categorias/{id}' },
      { metodo: 'DELETE', ruta: '/categorias/{id}' },
    ],
  },
  {
    path: '/bodegas',
    titulo: 'Bodegas',
    icono: Warehouse,
    soloAdmin: false,
    resumen: 'Lugares donde se guarda el inventario.',
    reglas: [
      'Cada bodega tiene una capacidad máxima',
      'No se elimina con inventario o movimientos (409)',
      'Solo el ADMIN crea, edita y elimina',
    ],
    endpoints: [
      { metodo: 'GET', ruta: '/bodegas' },
      { metodo: 'POST', ruta: '/bodegas' },
      { metodo: 'PUT', ruta: '/bodegas/{id}' },
      { metodo: 'DELETE', ruta: '/bodegas/{id}' },
    ],
  },
  {
    path: '/productos',
    titulo: 'Productos',
    icono: Package,
    soloAdmin: false,
    resumen: 'Catálogo con su stock total.',
    reglas: [
      'El stock se mantiene con los movimientos',
      'Conviene crear con stock 0 y registrar una ENTRADA',
      'No se elimina con inventario o movimientos (409)',
    ],
    endpoints: [
      { metodo: 'GET', ruta: '/productos' },
      { metodo: 'POST', ruta: '/productos' },
      { metodo: 'PUT', ruta: '/productos/{id}' },
      { metodo: 'DELETE', ruta: '/productos/{id}' },
    ],
  },
  {
    path: '/movimientos',
    titulo: 'Movimientos',
    icono: ArrowLeftRight,
    soloAdmin: false,
    resumen: 'La historia de la mercancía: el stock cambia solo con movimientos.',
    reglas: [
      'ENTRADA suma, SALIDA resta y TRANSFERENCIA mueve entre bodegas',
      'No se puede sacar más de lo que hay (400)',
      'No se supera la capacidad de la bodega (400)',
      'Todo o nada: si una línea falla no se guarda ninguna',
      'No se edita ni se borra: se anula (solo ADMIN)',
    ],
    endpoints: [
      { metodo: 'GET', ruta: '/movimientos' },
      { metodo: 'POST', ruta: '/movimientos' },
      { metodo: 'POST', ruta: '/movimientos/{id}/anular' },
    ],
  },
  {
    path: '/reportes',
    titulo: 'Reportes',
    icono: ChartColumn,
    soloAdmin: false,
    resumen: 'Consultas listas para decidir.',
    reglas: [
      'Stock bajo: menos de 10 unidades',
      'Movimientos entre dos fechas, ambas incluidas',
      'Resumen: stock por bodega y productos más movidos',
    ],
    endpoints: [
      { metodo: 'GET', ruta: '/reportes/stock-bajo' },
      { metodo: 'GET', ruta: '/reportes/movimientos' },
      { metodo: 'GET', ruta: '/reportes/resumen' },
    ],
  },
  {
    path: '/auditorias',
    titulo: 'Auditoría',
    icono: ShieldCheck,
    soloAdmin: true,
    resumen: 'Quién cambió qué y cuándo.',
    reglas: [
      'Se registra sola cada inserción, cambio y borrado',
      'Guarda el valor anterior y el nuevo',
      'Solo el ADMIN: el EMPLEADO recibe 403',
    ],
    endpoints: [{ metodo: 'GET', ruta: '/auditorias' }],
  },
];
