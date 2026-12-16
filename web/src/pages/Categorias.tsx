import { useState, type FormEvent } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import { Pencil, Plus, Tag, Trash2 } from 'lucide-react';
import { eliminarCategoria, guardarCategoria, useStore } from '../store';
import type { ApiError, Categoria } from '../types';
import { avisar } from '../ui/avisos';
import { useCarga } from '../ui/hooks';
import { Modal } from '../ui/Modal';
import { ErrorApi, Esqueleto, Vacio } from '../ui/piezas';
import { Confirmar } from './comun';

const COLORES = ['t-pink', 't-lilac', 't-green', 't-amber', 't-blue'];

function Formulario({ categoria, onCerrar }: { categoria: Categoria | null; onCerrar: () => void }) {
  const [nombre, setNombre] = useState(categoria?.nombre ?? '');
  const [descripcion, setDescripcion] = useState(categoria?.descripcion ?? '');
  const [error, setError] = useState<ApiError | null>(null);

  const enviar = (evento: FormEvent): void => {
    evento.preventDefault();
    const resultado = guardarCategoria(categoria?.id ?? null, nombre, descripcion);
    if (resultado.ok) {
      avisar('ok', categoria ? 'Categoría actualizada' : 'Categoría creada');
      onCerrar();
    } else {
      setError(resultado.error);
    }
  };

  return (
    <Modal titulo={categoria ? 'Editar categoría' : 'Nueva categoría'} onCerrar={onCerrar}>
      <form className="stack" onSubmit={enviar} noValidate>
        <div className="field">
          <label htmlFor="cat-nombre">Nombre</label>
          <input id="cat-nombre" value={nombre} onChange={(e) => setNombre(e.target.value)} autoFocus />
        </div>
        <div className="field">
          <label htmlFor="cat-desc">Descripción</label>
          <textarea id="cat-desc" value={descripcion} onChange={(e) => setDescripcion(e.target.value)} />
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

export function Categorias() {
  const { datos, sesion } = useStore();
  const cargando = useCarga();
  const esAdmin = sesion?.rol === 'ADMIN';
  const [editando, setEditando] = useState<Categoria | 'nueva' | null>(null);
  const [borrando, setBorrando] = useState<Categoria | null>(null);

  if (cargando) return <Esqueleto filas={3} />;

  return (
    <div>
      {esAdmin && (
        <div className="toolbar">
          <button type="button" className="btn" onClick={() => setEditando('nueva')}>
            <Plus size={17} /> Nueva categoría
          </button>
        </div>
      )}

      {datos.categorias.length === 0 ? (
        <div className="card">
          <Vacio texto="Aún no hay categorías." />
        </div>
      ) : (
        <div className="grid cols-3">
          <AnimatePresence>
            {datos.categorias.map((categoria, indice) => {
              const total = datos.productos.filter((p) => p.categoriaId === categoria.id).length;
              return (
                <motion.div
                  key={categoria.id}
                  layout
                  className={`tile ${COLORES[indice % COLORES.length]}`}
                  initial={{ opacity: 0, scale: 0.92, y: 16 }}
                  animate={{ opacity: 1, scale: 1, y: 0 }}
                  exit={{ opacity: 0, scale: 0.9 }}
                  transition={{ delay: indice * 0.05, type: 'spring', stiffness: 300, damping: 26 }}
                  whileHover={{ y: -4 }}
                >
                  <span className="icon">
                    <Tag size={20} />
                  </span>
                  <span className="label" style={{ fontSize: 17 }}>
                    {categoria.nombre}
                  </span>
                  <span className="desc">{categoria.descripcion || 'Sin descripción'}</span>
                  <span className="hint">
                    <b className="num">{total}</b> {total === 1 ? 'producto' : 'productos'}
                  </span>
                  {esAdmin && (
                    <span className="actions">
                      <button type="button" className="btn ghost icon-only" aria-label={`Editar ${categoria.nombre}`} onClick={() => setEditando(categoria)}>
                        <Pencil size={15} />
                      </button>
                      <button type="button" className="btn danger soft icon-only" aria-label={`Eliminar ${categoria.nombre}`} onClick={() => setBorrando(categoria)}>
                        <Trash2 size={15} />
                      </button>
                    </span>
                  )}
                </motion.div>
              );
            })}
          </AnimatePresence>
        </div>
      )}

      <AnimatePresence>
        {editando && <Formulario key="form" categoria={editando === 'nueva' ? null : editando} onCerrar={() => setEditando(null)} />}
        {borrando && (
          <Confirmar
            key="borrar"
            titulo="Eliminar categoría"
            texto={`¿Eliminar la categoría «${borrando.nombre}»?`}
            textoBoton="Eliminar"
            mensajeOk="Categoría eliminada"
            accion={() => eliminarCategoria(borrando.id)}
            onCerrar={() => setBorrando(null)}
          />
        )}
      </AnimatePresence>
    </div>
  );
}
