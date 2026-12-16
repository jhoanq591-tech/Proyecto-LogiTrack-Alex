import { useState, type FormEvent } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import { MapPin, Pencil, Plus, Trash2, User, Warehouse } from 'lucide-react';
import { eliminarBodega, guardarBodega, ocupacion, useStore } from '../store';
import type { ApiError, Bodega } from '../types';
import { formatoNumero } from '../format';
import { avisar } from '../ui/avisos';
import { useCarga } from '../ui/hooks';
import { Modal } from '../ui/Modal';
import { Barra, ErrorApi, Esqueleto, Vacio } from '../ui/piezas';
import { Confirmar } from './comun';

function numeroOVacio(texto: string): number {
  return texto.trim() === '' ? Number.NaN : Number(texto);
}

function Formulario({ bodega, onCerrar }: { bodega: Bodega | null; onCerrar: () => void }) {
  const [nombre, setNombre] = useState(bodega?.nombre ?? '');
  const [ubicacion, setUbicacion] = useState(bodega?.ubicacion ?? '');
  const [capacidad, setCapacidad] = useState(bodega ? String(bodega.capacidad) : '');
  const [encargado, setEncargado] = useState(bodega?.encargado ?? '');
  const [error, setError] = useState<ApiError | null>(null);

  const enviar = (evento: FormEvent): void => {
    evento.preventDefault();
    const resultado = guardarBodega(bodega?.id ?? null, {
      nombre,
      ubicacion,
      capacidad: numeroOVacio(capacidad),
      encargado,
    });
    if (resultado.ok) {
      avisar('ok', bodega ? 'Bodega actualizada' : 'Bodega creada');
      onCerrar();
    } else {
      setError(resultado.error);
    }
  };

  return (
    <Modal titulo={bodega ? 'Editar bodega' : 'Nueva bodega'} onCerrar={onCerrar}>
      <form className="stack" onSubmit={enviar} noValidate>
        <div className="form-grid">
          <div className="field full">
            <label htmlFor="bod-nombre">Nombre</label>
            <input id="bod-nombre" value={nombre} onChange={(e) => setNombre(e.target.value)} autoFocus />
          </div>
          <div className="field full">
            <label htmlFor="bod-ubi">Ubicación</label>
            <input id="bod-ubi" value={ubicacion} onChange={(e) => setUbicacion(e.target.value)} />
          </div>
          <div className="field">
            <label htmlFor="bod-cap">Capacidad (unidades)</label>
            <input id="bod-cap" type="number" min={1} value={capacidad} onChange={(e) => setCapacidad(e.target.value)} />
          </div>
          <div className="field">
            <label htmlFor="bod-enc">Encargado</label>
            <input id="bod-enc" value={encargado} onChange={(e) => setEncargado(e.target.value)} />
          </div>
        </div>
        {error && <ErrorApi error={error} />}
        <div className="modal-actions">
          <button type="button" className="btn ghost" onClick={onCerrar}>
            Cancelar
          </button>
          <button type="submit" className="btn">
            Guardar
          </button>
        </div>
      </form>
    </Modal>
  );
}

export function Bodegas() {
  const { datos, sesion } = useStore();
  const cargando = useCarga();
  const esAdmin = sesion?.rol === 'ADMIN';
  const [editando, setEditando] = useState<Bodega | 'nueva' | null>(null);
  const [borrando, setBorrando] = useState<Bodega | null>(null);

  if (cargando) return <Esqueleto filas={3} />;

  return (
    <div>
      {esAdmin && (
        <div className="toolbar">
          <button type="button" className="btn" onClick={() => setEditando('nueva')}>
            <Plus size={17} /> Nueva bodega
          </button>
        </div>
      )}

      {datos.bodegas.length === 0 ? (
        <div className="card">
          <Vacio texto="Aún no hay bodegas." />
        </div>
      ) : (
        <div className="grid cols-2">
          <AnimatePresence>
            {datos.bodegas.map((bodega, indice) => {
              const stock = ocupacion(datos, bodega.id);
              const pct = (stock / bodega.capacidad) * 100;
              return (
                <motion.article
                  key={bodega.id}
                  layout
                  className="card"
                  initial={{ opacity: 0, y: 18 }}
                  animate={{ opacity: 1, y: 0 }}
                  exit={{ opacity: 0, scale: 0.95 }}
                  transition={{ delay: indice * 0.06, type: 'spring', stiffness: 280, damping: 26 }}
                  whileHover={{ y: -3 }}
                >
                  <div className="card-head">
                    <span className="chip-icon" style={{ background: 'var(--violet-soft)', color: 'var(--violet)' }}>
                      <Warehouse size={18} />
                    </span>
                    <h2>{bodega.nombre}</h2>
                    {esAdmin && (
                      <span style={{ display: 'flex', gap: 6 }}>
                        <button type="button" className="btn ghost icon-only" aria-label={`Editar ${bodega.nombre}`} onClick={() => setEditando(bodega)}>
                          <Pencil size={15} />
                        </button>
                        <button type="button" className="btn danger soft icon-only" aria-label={`Eliminar ${bodega.nombre}`} onClick={() => setBorrando(bodega)}>
                          <Trash2 size={15} />
                        </button>
                      </span>
                    )}
                  </div>
                  <div className="stack" style={{ gap: 8 }}>
                    <div className="muted" style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                      <MapPin size={15} /> {bodega.ubicacion}
                    </div>
                    <div className="muted" style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                      <User size={15} /> Encargado: {bodega.encargado}
                    </div>
                    <Barra porcentaje={pct} etiqueta={`Ocupación de ${bodega.nombre}`} tono={pct > 90 ? 'danger' : pct > 75 ? 'warn' : undefined} />
                    <div className="meta">
                      <span>
                        <b className="num">{formatoNumero(stock)}</b> de <b className="num">{formatoNumero(bodega.capacidad)}</b> unidades
                      </span>
                      <span className="num">{pct.toFixed(pct < 10 ? 1 : 0)} %</span>
                    </div>
                  </div>
                </motion.article>
              );
            })}
          </AnimatePresence>
        </div>
      )}

      <AnimatePresence>
        {editando && <Formulario key="form" bodega={editando === 'nueva' ? null : editando} onCerrar={() => setEditando(null)} />}
        {borrando && (
          <Confirmar
            key="borrar"
            titulo="Eliminar bodega"
            texto={`¿Eliminar la bodega «${borrando.nombre}»?`}
            textoBoton="Eliminar"
            mensajeOk="Bodega eliminada"
            accion={() => eliminarBodega(borrando.id)}
            onCerrar={() => setBorrando(null)}
          />
        )}
      </AnimatePresence>
    </div>
  );
}
