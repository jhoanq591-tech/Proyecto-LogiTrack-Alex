import { useState } from 'react';
import { ArrowRight } from 'lucide-react';
import type { Estado } from '../data/seed';
import type { ApiError, Movimiento, Resultado, TipoMovimiento } from '../types';
import { avisar } from '../ui/avisos';
import { Modal } from '../ui/Modal';
import { ErrorApi } from '../ui/piezas';

export const nombreBodega = (datos: Estado, id: number | null): string =>
  id === null ? '—' : (datos.bodegas.find((b) => b.id === id)?.nombre ?? `#${id}`);

export const nombreProducto = (datos: Estado, id: number): string =>
  datos.productos.find((p) => p.id === id)?.nombre ?? `#${id}`;

export const nombreCategoria = (datos: Estado, id: number): string =>
  datos.categorias.find((c) => c.id === id)?.nombre ?? `#${id}`;

export const ordenarMovimientos = (movimientos: Movimiento[]): Movimiento[] =>
  [...movimientos].sort((a, b) => b.fecha.localeCompare(a.fecha) || b.id - a.id);

export const resumenDetalles = (datos: Estado, movimiento: Movimiento): string =>
  movimiento.detalles.map((d) => `${nombreProducto(datos, d.productoId)} ×${d.cantidad}`).join(', ');

export function InsigniaTipo({ tipo }: { tipo: TipoMovimiento }) {
  return <span className={`badge b-${tipo.toLowerCase()}`}>{tipo}</span>;
}

export function RutaMovimiento({ datos, movimiento }: { datos: Estado; movimiento: Movimiento }) {
  if (movimiento.tipo === 'ENTRADA') return <span>{nombreBodega(datos, movimiento.bodegaDestinoId)}</span>;
  if (movimiento.tipo === 'SALIDA') return <span>{nombreBodega(datos, movimiento.bodegaOrigenId)}</span>;
  return (
    <span className="ruta-mov">
      {nombreBodega(datos, movimiento.bodegaOrigenId)} <ArrowRight size={14} aria-label="a" />{' '}
      {nombreBodega(datos, movimiento.bodegaDestinoId)}
    </span>
  );
}

interface ConfirmarProps {
  titulo: string;
  texto: string;
  textoBoton: string;
  mensajeOk: string;
  accion: () => Resultado<unknown>;
  onCerrar: () => void;
}

/** Confirmación de una acción destructiva; muestra el error del servidor si la regla de negocio la rechaza. */
export function Confirmar({ titulo, texto, textoBoton, mensajeOk, accion, onCerrar }: ConfirmarProps) {
  const [error, setError] = useState<ApiError | null>(null);

  const confirmar = (): void => {
    const resultado = accion();
    if (resultado.ok) {
      avisar('ok', mensajeOk);
      onCerrar();
    } else {
      setError(resultado.error);
    }
  };

  return (
    <Modal titulo={titulo} onCerrar={onCerrar}>
      <p>{texto}</p>
      {error && <ErrorApi error={error} />}
      <div className="modal-actions">
        <button type="button" className="btn ghost" onClick={onCerrar}>
          Cancelar
        </button>
        <button type="button" className="btn danger" onClick={confirmar}>
          {textoBoton}
        </button>
      </div>
    </Modal>
  );
}
