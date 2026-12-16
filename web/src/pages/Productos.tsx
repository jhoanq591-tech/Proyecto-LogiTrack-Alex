import { useState, type FormEvent } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import { Package, Pencil, Plus, Trash2 } from 'lucide-react';
import { STOCK_BAJO, eliminarProducto, guardarProducto, useStore } from '../store';
import type { ApiError, Producto } from '../types';
import { formatoMoneda, formatoNumero } from '../format';
import { avisar } from '../ui/avisos';
import { useCarga } from '../ui/hooks';
import { Modal } from '../ui/Modal';
import { ErrorApi, Esqueleto, Vacio } from '../ui/piezas';
import { Confirmar, nombreCategoria } from './comun';

const numeroOVacio = (texto: string): number => (texto.trim() === '' ? Number.NaN : Number(texto));

function Formulario({ producto, onCerrar }: { producto: Producto | null; onCerrar: () => void }) {
  const { datos } = useStore();
  const [nombre, setNombre] = useState(producto?.nombre ?? '');
  const [categoriaId, setCategoriaId] = useState(producto ? String(producto.categoriaId) : '');
  const [stock, setStock] = useState(producto ? String(producto.stock) : '0');
  const [precio, setPrecio] = useState(producto ? String(producto.precio) : '');
  const [error, setError] = useState<ApiError | null>(null);

  const enviar = (evento: FormEvent): void => {
    evento.preventDefault();
    const resultado = guardarProducto(producto?.id ?? null, {
      nombre,
      categoriaId: categoriaId === '' ? null : Number(categoriaId),
      stock: numeroOVacio(stock),
      precio: numeroOVacio(precio),
    });
    if (resultado.ok) {
      avisar('ok', producto ? 'Producto actualizado' : 'Producto creado');
      onCerrar();
    } else {
      setError(resultado.error);
    }
  };

  return (
    <Modal titulo={producto ? 'Editar producto' : 'Nuevo producto'} onCerrar={onCerrar}>
      <form className="stack" onSubmit={enviar} noValidate>
        <div className="form-grid">
          <div className="field full">
            <label htmlFor="prod-nombre">Nombre</label>
            <input id="prod-nombre" value={nombre} onChange={(e) => setNombre(e.target.value)} autoFocus />
          </div>
          <div className="field full">
            <label htmlFor="prod-cat">Categoría</label>
            <select id="prod-cat" value={categoriaId} onChange={(e) => setCategoriaId(e.target.value)}>
              <option value="">Selecciona una categoría</option>
              {datos.categorias.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.nombre}
                </option>
              ))}
            </select>
          </div>
          <div className="field">
            <label htmlFor="prod-stock">Stock</label>
            <input id="prod-stock" type="number" min={0} value={stock} onChange={(e) => setStock(e.target.value)} />
            {!producto && <span className="help">Lo recomendado es 0 y registrar la mercancía con una ENTRADA.</span>}
          </div>
          <div className="field">
            <label htmlFor="prod-precio">Precio (COP)</label>
            <input id="prod-precio" type="number" min={0} step="0.01" value={precio} onChange={(e) => setPrecio(e.target.value)} />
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

export function Productos() {
  const { datos, sesion } = useStore();
  const cargando = useCarga();
  const esAdmin = sesion?.rol === 'ADMIN';
  const [editando, setEditando] = useState<Producto | 'nuevo' | null>(null);
  const [borrando, setBorrando] = useState<Producto | null>(null);

  if (cargando) return <Esqueleto filas={6} />;

  const enBodegas = (productoId: number): number =>
    Object.entries(datos.inventario).reduce((suma, [clave, cantidad]) => (clave.endsWith(`-${productoId}`) ? suma + cantidad : suma), 0);

  return (
    <div>
      {esAdmin && (
        <div className="toolbar">
          <button type="button" className="btn" onClick={() => setEditando('nuevo')}>
            <Plus size={17} /> Nuevo producto
          </button>
        </div>
      )}

      <section className="card">
        {datos.productos.length === 0 ? (
          <Vacio texto="Aún no hay productos." />
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Producto</th>
                  <th>Categoría</th>
                  <th>Stock</th>
                  <th>Precio</th>
                  {esAdmin && <th className="acciones">Acciones</th>}
                </tr>
              </thead>
              <tbody>
                <AnimatePresence initial={false}>
                  {datos.productos.map((producto) => {
                    const ubicadas = enBodegas(producto.id);
                    return (
                      <motion.tr
                        key={producto.id}
                        layout
                        initial={{ opacity: 0, backgroundColor: '#efeafe' }}
                        animate={{ opacity: 1, backgroundColor: 'rgba(255,255,255,0)' }}
                        exit={{ opacity: 0 }}
                        transition={{ duration: 0.6 }}
                      >
                        <td>
                          <span className="row-name">
                            <span className="chip-icon" style={{ background: 'var(--violet-soft)', color: 'var(--violet)' }}>
                              <Package size={17} />
                            </span>
                            {producto.nombre}
                          </span>
                        </td>
                        <td>
                          <span className="badge b-admin">{nombreCategoria(datos, producto.categoriaId)}</span>
                        </td>
                        <td>
                          <span style={{ display: 'inline-flex', alignItems: 'center', gap: 8 }}>
                            <b className="num">{formatoNumero(producto.stock)}</b>
                            {producto.stock < STOCK_BAJO && <span className="badge b-low">Bajo</span>}
                          </span>
                          {ubicadas !== producto.stock && (
                            <div className="muted" style={{ fontSize: 11.5 }}>
                              {formatoNumero(ubicadas)} ubicadas en bodegas
                            </div>
                          )}
                        </td>
                        <td className="num">{formatoMoneda(producto.precio)}</td>
                        {esAdmin && (
                          <td className="acciones">
                            <button type="button" className="btn ghost icon-only" aria-label={`Editar ${producto.nombre}`} onClick={() => setEditando(producto)}>
                              <Pencil size={15} />
                            </button>
                            <button type="button" className="btn danger soft icon-only" aria-label={`Eliminar ${producto.nombre}`} onClick={() => setBorrando(producto)}>
                              <Trash2 size={15} />
                            </button>
                          </td>
                        )}
                      </motion.tr>
                    );
                  })}
                </AnimatePresence>
              </tbody>
            </table>
          </div>
        )}
      </section>

      <AnimatePresence>
        {editando && <Formulario key="form" producto={editando === 'nuevo' ? null : editando} onCerrar={() => setEditando(null)} />}
        {borrando && (
          <Confirmar
            key="borrar"
            titulo="Eliminar producto"
            texto={`¿Eliminar el producto «${borrando.nombre}»?`}
            textoBoton="Eliminar"
            mensajeOk="Producto eliminado"
            accion={() => eliminarProducto(borrando.id)}
            onCerrar={() => setBorrando(null)}
          />
        )}
      </AnimatePresence>
    </div>
  );
}
