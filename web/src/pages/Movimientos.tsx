import { useEffect, useRef, useState, type FormEvent } from 'react';
import { AnimatePresence, motion, useReducedMotion } from 'motion/react';
import { Ban, CircleCheck, Plus, Trash2 } from 'lucide-react';
import { anularMovimiento, crearMovimiento, useStore } from '../store';
import type { ApiError, Detalle, Movimiento, TipoMovimiento } from '../types';
import { formatoFechaHora } from '../format';
import { avisar } from '../ui/avisos';
import { useCarga } from '../ui/hooks';
import { Modal } from '../ui/Modal';
import { ErrorApi, Esqueleto, Vacio } from '../ui/piezas';
import { InsigniaTipo, RutaMovimiento, nombreBodega, ordenarMovimientos, resumenDetalles } from './comun';

const TIPOS: TipoMovimiento[] = ['ENTRADA', 'SALIDA', 'TRANSFERENCIA'];

interface Viaje {
  tipo: TipoMovimiento;
  origen: string | null;
  destino: string | null;
  unidades: number;
}

/** Cajas que viajan de una bodega a otra para mostrar el efecto del movimiento. */
function Recorrido({ viaje, onTermina }: { viaje: Viaje; onTermina: () => void }) {
  const reducir = useReducedMotion();
  const cajas = Math.min(6, Math.max(1, viaje.unidades));
  // La pantalla se vuelve a renderizar cada segundo (cuenta atrás del token): el temporizador no debe reiniciarse.
  const termina = useRef(onTermina);
  termina.current = onTermina;

  useEffect(() => {
    const id = window.setTimeout(() => termina.current(), reducir ? 900 : 2300);
    return () => window.clearTimeout(id);
  }, [reducir]);

  return (
    <div className="mover" role="status">
      <div className="mover-pista">
        <div className={`nodo${viaje.origen ? '' : ' vacio'}`}>{viaje.origen ?? 'Exterior'}</div>
        {!reducir &&
          Array.from({ length: cajas }, (_, i) => (
            <motion.span
              key={i}
              className="caja"
              initial={{ left: '18%', opacity: 0, scale: 0.6 }}
              animate={{ left: ['18%', '72%'], opacity: [0, 1, 1, 0], scale: [0.6, 1, 1, 0.7] }}
              transition={{ duration: 1.2, delay: 0.15 + i * 0.16, ease: 'easeInOut' }}
            />
          ))}
        <div className={`nodo${viaje.destino ? '' : ' vacio'}`}>{viaje.destino ?? 'Exterior'}</div>
      </div>
      <motion.div
        initial={{ opacity: 0, y: 8 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ delay: reducir ? 0 : 1.4 }}
        style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 700, color: 'var(--green)' }}
      >
        <CircleCheck size={20} /> {viaje.tipo} registrada: {viaje.unidades} {viaje.unidades === 1 ? 'unidad' : 'unidades'}
      </motion.div>
    </div>
  );
}

function FormularioMovimiento({ onCerrar }: { onCerrar: () => void }) {
  const { datos } = useStore();
  const [tipo, setTipo] = useState<TipoMovimiento>('ENTRADA');
  const [origen, setOrigen] = useState('');
  const [destino, setDestino] = useState('');
  const [lineas, setLineas] = useState<Array<{ productoId: string; cantidad: string }>>([{ productoId: '', cantidad: '' }]);
  const [error, setError] = useState<ApiError | null>(null);
  const [viaje, setViaje] = useState<Viaje | null>(null);

  const pideOrigen = tipo !== 'ENTRADA';
  const pideDestino = tipo !== 'SALIDA';

  const enviar = (evento: FormEvent): void => {
    evento.preventDefault();
    const detalles: Detalle[] = lineas.map((l) => ({
      productoId: l.productoId === '' ? 0 : Number(l.productoId),
      cantidad: l.cantidad.trim() === '' ? Number.NaN : Number(l.cantidad),
    }));
    const resultado = crearMovimiento({
      tipo,
      bodegaOrigenId: pideOrigen && origen !== '' ? Number(origen) : null,
      bodegaDestinoId: pideDestino && destino !== '' ? Number(destino) : null,
      detalles,
    });
    if (!resultado.ok) {
      setError(resultado.error);
      return;
    }
    setError(null);
    const m = resultado.data;
    setViaje({
      tipo: m.tipo,
      origen: m.bodegaOrigenId === null ? null : nombreBodega(datos, m.bodegaOrigenId),
      destino: m.bodegaDestinoId === null ? null : nombreBodega(datos, m.bodegaDestinoId),
      unidades: m.detalles.reduce((suma, d) => suma + d.cantidad, 0),
    });
  };

  const terminar = (): void => {
    avisar('ok', 'Movimiento registrado');
    onCerrar();
  };

  const cambiarLinea = (indice: number, campo: 'productoId' | 'cantidad', valor: string): void =>
    setLineas(lineas.map((l, i) => (i === indice ? { ...l, [campo]: valor } : l)));

  return (
    <Modal titulo={viaje ? 'Movimiento en curso' : 'Nuevo movimiento'} onCerrar={viaje ? terminar : onCerrar} ancho>
      {viaje ? (
        <Recorrido viaje={viaje} onTermina={terminar} />
      ) : (
        <form className="stack" onSubmit={enviar} noValidate>
          <div className="segmented" role="group" aria-label="Tipo de movimiento">
            {TIPOS.map((t) => (
              <button key={t} type="button" aria-pressed={tipo === t} onClick={() => setTipo(t)}>
                {t}
              </button>
            ))}
          </div>

          <div className="form-grid">
            {pideOrigen && (
              <div className="field">
                <label htmlFor="mov-origen">Bodega de origen</label>
                <select id="mov-origen" value={origen} onChange={(e) => setOrigen(e.target.value)}>
                  <option value="">Selecciona</option>
                  {datos.bodegas.map((b) => (
                    <option key={b.id} value={b.id}>
                      {b.nombre}
                    </option>
                  ))}
                </select>
              </div>
            )}
            {pideDestino && (
              <div className="field">
                <label htmlFor="mov-destino">Bodega de destino</label>
                <select id="mov-destino" value={destino} onChange={(e) => setDestino(e.target.value)}>
                  <option value="">Selecciona</option>
                  {datos.bodegas.map((b) => (
                    <option key={b.id} value={b.id}>
                      {b.nombre}
                    </option>
                  ))}
                </select>
              </div>
            )}
          </div>

          <div className="stack" style={{ gap: 10 }}>
            <b>Productos</b>
            {lineas.map((linea, indice) => (
              <div key={indice} className="line-item">
                <select aria-label={`Producto ${indice + 1}`} value={linea.productoId} onChange={(e) => cambiarLinea(indice, 'productoId', e.target.value)}>
                  <option value="">Selecciona un producto</option>
                  {datos.productos.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.nombre}
                    </option>
                  ))}
                </select>
                <input
                  aria-label={`Cantidad ${indice + 1}`}
                  type="number"
                  min={1}
                  placeholder="Cantidad"
                  value={linea.cantidad}
                  onChange={(e) => cambiarLinea(indice, 'cantidad', e.target.value)}
                />
                <button
                  type="button"
                  className="btn danger soft icon-only"
                  aria-label={`Quitar producto ${indice + 1}`}
                  disabled={lineas.length === 1}
                  onClick={() => setLineas(lineas.filter((_, i) => i !== indice))}
                >
                  <Trash2 size={15} />
                </button>
              </div>
            ))}
            <div>
              <button type="button" className="btn ghost small" onClick={() => setLineas([...lineas, { productoId: '', cantidad: '' }])}>
                <Plus size={14} /> Agregar producto
              </button>
            </div>
          </div>

          {error && <ErrorApi error={error} />}

          <div className="modal-actions">
            <button type="button" className="btn ghost" onClick={onCerrar}>
              Cancelar
            </button>
            <button type="submit" className="btn">
              Registrar movimiento
            </button>
          </div>
        </form>
      )}
    </Modal>
  );
}

function FormularioAnulacion({ movimiento, onCerrar }: { movimiento: Movimiento; onCerrar: () => void }) {
  const [motivo, setMotivo] = useState('');
  const [error, setError] = useState<ApiError | null>(null);

  const enviar = (evento: FormEvent): void => {
    evento.preventDefault();
    const resultado = anularMovimiento(movimiento.id, motivo);
    if (resultado.ok) {
      avisar('ok', `Movimiento ${movimiento.id} anulado y stock revertido`);
      onCerrar();
    } else {
      setError(resultado.error);
    }
  };

  return (
    <Modal titulo={`Anular movimiento ${movimiento.id}`} onCerrar={onCerrar}>
      <form className="stack" onSubmit={enviar} noValidate>
        <p className="muted">El movimiento no se borra: queda marcado como anulado y las unidades vuelven a su lugar.</p>
        <div className="field">
          <label htmlFor="anular-motivo">Motivo de la anulación</label>
          <textarea id="anular-motivo" value={motivo} onChange={(e) => setMotivo(e.target.value)} autoFocus />
        </div>
        {error && <ErrorApi error={error} />}
        <div className="modal-actions">
          <button type="button" className="btn ghost" onClick={onCerrar}>
            Cancelar
          </button>
          <button type="submit" className="btn danger">
            Anular movimiento
          </button>
        </div>
      </form>
    </Modal>
  );
}

export function Movimientos() {
  const { datos, sesion } = useStore();
  const cargando = useCarga();
  const esAdmin = sesion?.rol === 'ADMIN';
  const [tipo, setTipo] = useState('');
  const [bodegaId, setBodegaId] = useState('');
  const [productoId, setProductoId] = useState('');
  const [creando, setCreando] = useState(false);
  const [anulando, setAnulando] = useState<Movimiento | null>(null);

  if (cargando) return <Esqueleto filas={6} />;

  const visibles = ordenarMovimientos(datos.movimientos).filter(
    (m) =>
      (tipo === '' || m.tipo === tipo) &&
      (bodegaId === '' || m.bodegaOrigenId === Number(bodegaId) || m.bodegaDestinoId === Number(bodegaId)) &&
      (productoId === '' || m.detalles.some((d) => d.productoId === Number(productoId))),
  );

  return (
    <div>
      <div className="toolbar">
        <div className="field">
          <label htmlFor="f-tipo">Tipo</label>
          <select id="f-tipo" value={tipo} onChange={(e) => setTipo(e.target.value)}>
            <option value="">Todos</option>
            {TIPOS.map((t) => (
              <option key={t}>{t}</option>
            ))}
          </select>
        </div>
        <div className="field">
          <label htmlFor="f-bodega">Bodega</label>
          <select id="f-bodega" value={bodegaId} onChange={(e) => setBodegaId(e.target.value)}>
            <option value="">Todas</option>
            {datos.bodegas.map((b) => (
              <option key={b.id} value={b.id}>
                {b.nombre}
              </option>
            ))}
          </select>
        </div>
        <div className="field">
          <label htmlFor="f-producto">Producto</label>
          <select id="f-producto" value={productoId} onChange={(e) => setProductoId(e.target.value)}>
            <option value="">Todos</option>
            {datos.productos.map((p) => (
              <option key={p.id} value={p.id}>
                {p.nombre}
              </option>
            ))}
          </select>
        </div>
        <span className="grow" />
        <button type="button" className="btn" onClick={() => setCreando(true)}>
          <Plus size={17} /> Nuevo movimiento
        </button>
      </div>

      <section className="card">
        {visibles.length === 0 ? (
          <Vacio texto="No hay movimientos con esos filtros." />
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>N.º</th>
                  <th>Fecha</th>
                  <th>Tipo</th>
                  <th>Bodega</th>
                  <th>Productos</th>
                  <th>Usuario</th>
                  <th>Estado</th>
                  {esAdmin && <th className="acciones">Acciones</th>}
                </tr>
              </thead>
              <tbody>
                <AnimatePresence initial={false}>
                  {visibles.map((m) => (
                    <motion.tr
                      key={m.id}
                      layout
                      className={m.anulado ? 'is-anulado' : ''}
                      initial={{ opacity: 0, backgroundColor: '#efeafe' }}
                      animate={{ opacity: 1, backgroundColor: 'rgba(255,255,255,0)' }}
                      transition={{ duration: 0.7 }}
                    >
                      <td className="num">
                        <b>{m.id}</b>
                      </td>
                      <td className="num">{formatoFechaHora(m.fecha)}</td>
                      <td>
                        <InsigniaTipo tipo={m.tipo} />
                      </td>
                      <td>
                        <RutaMovimiento datos={datos} movimiento={m} />
                      </td>
                      <td style={{ maxWidth: 260 }}>{resumenDetalles(datos, m)}</td>
                      <td>{m.usuario}</td>
                      <td>
                        {m.anulado ? (
                          <span className="badge b-anulado" title={`${m.motivoAnulacion ?? ''} · ${m.anuladoPor ?? ''}`}>
                            Anulado
                          </span>
                        ) : (
                          <span className="badge b-ok">Vigente</span>
                        )}
                        {m.anulado && m.motivoAnulacion && (
                          <div className="muted" style={{ fontSize: 11.5, maxWidth: 220 }}>
                            {m.motivoAnulacion}
                          </div>
                        )}
                      </td>
                      {esAdmin && (
                        <td className="acciones">
                          {!m.anulado && (
                            <button type="button" className="btn danger soft small" onClick={() => setAnulando(m)}>
                              <Ban size={14} /> Anular
                            </button>
                          )}
                        </td>
                      )}
                    </motion.tr>
                  ))}
                </AnimatePresence>
              </tbody>
            </table>
          </div>
        )}
      </section>

      <AnimatePresence>
        {creando && <FormularioMovimiento key="nuevo" onCerrar={() => setCreando(false)} />}
        {anulando && <FormularioAnulacion key="anular" movimiento={anulando} onCerrar={() => setAnulando(null)} />}
      </AnimatePresence>
    </div>
  );
}
