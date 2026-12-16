import { useMemo, useState } from 'react';
import { motion } from 'motion/react';
import { Search } from 'lucide-react';
import { STOCK_BAJO, ocupacion, useStore } from '../store';
import type { ApiError, Movimiento } from '../types';
import { aFechaIso, formatoFechaHora, formatoNumero } from '../format';
import { useCarga } from '../ui/hooks';
import { Barra, CountUp, ErrorApi, Esqueleto, Vacio } from '../ui/piezas';
import { InsigniaTipo, RutaMovimiento, nombreCategoria, ordenarMovimientos, resumenDetalles } from './comun';

type Pestana = 'stock' | 'fechas' | 'resumen';

const PESTANAS: Array<{ id: Pestana; texto: string }> = [
  { id: 'stock', texto: 'Stock bajo' },
  { id: 'fechas', texto: 'Movimientos por fechas' },
  { id: 'resumen', texto: 'Resumen' },
];

function StockBajo() {
  const { datos } = useStore();
  const bajos = datos.productos.filter((p) => p.stock < STOCK_BAJO).sort((a, b) => a.stock - b.stock);
  return (
    <section className="card">
      <div className="card-head">
        <h2>Productos con menos de {STOCK_BAJO} unidades</h2>
        <span className="badge b-low">{bajos.length}</span>
      </div>
      {bajos.length === 0 ? (
        <Vacio texto="Ningún producto está por debajo del mínimo." />
      ) : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Producto</th>
                <th>Categoría</th>
                <th>Stock</th>
              </tr>
            </thead>
            <tbody>
              {bajos.map((p) => (
                <tr key={p.id}>
                  <td>
                    <b>{p.nombre}</b>
                  </td>
                  <td>
                    <span className="badge b-admin">{nombreCategoria(datos, p.categoriaId)}</span>
                  </td>
                  <td>
                    <span className="badge b-low num">{p.stock} uds.</span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}

function PorFechas() {
  const { datos } = useStore();
  const hoy = new Date();
  const inicio = new Date();
  inicio.setDate(hoy.getDate() - 30);
  const [desde, setDesde] = useState(aFechaIso(inicio));
  const [hasta, setHasta] = useState(aFechaIso(hoy));
  const [consulta, setConsulta] = useState({ desde: aFechaIso(inicio), hasta: aFechaIso(hoy) });
  const [error, setError] = useState<ApiError | null>(null);

  const consultar = (): void => {
    if (desde > hasta) {
      setError({
        timestamp: new Date().toISOString().slice(0, -1),
        status: 400,
        error: 'Bad Request',
        message: "La fecha 'desde' no puede ser posterior a 'hasta'",
        path: '/reportes/movimientos',
      });
      return;
    }
    setError(null);
    setConsulta({ desde, hasta });
  };

  const resultado: Movimiento[] = useMemo(() => {
    const limiteInferior = new Date(`${consulta.desde}T00:00:00`).getTime();
    const limiteSuperior = new Date(`${consulta.hasta}T23:59:59`).getTime();
    return ordenarMovimientos(datos.movimientos).filter((m) => {
      const instante = new Date(m.fecha).getTime();
      return instante >= limiteInferior && instante <= limiteSuperior;
    });
  }, [datos.movimientos, consulta]);

  const porTipo = (tipo: Movimiento['tipo']): number => resultado.filter((m) => m.tipo === tipo).length;

  return (
    <div className="stack">
      <section className="card">
        <div className="filters">
          <div className="field">
            <label htmlFor="r-desde">Desde</label>
            <input id="r-desde" type="date" value={desde} onChange={(e) => setDesde(e.target.value)} />
          </div>
          <div className="field">
            <label htmlFor="r-hasta">Hasta</label>
            <input id="r-hasta" type="date" value={hasta} onChange={(e) => setHasta(e.target.value)} />
          </div>
          <button type="button" className="btn" onClick={consultar}>
            <Search size={16} /> Consultar
          </button>
        </div>
        {error && (
          <div style={{ marginTop: 14 }}>
            <ErrorApi error={error} />
          </div>
        )}
      </section>

      <div className="grid cols-3">
        {(['ENTRADA', 'SALIDA', 'TRANSFERENCIA'] as const).map((tipo) => (
          <div key={tipo} className={`tile ${tipo === 'ENTRADA' ? 't-green' : tipo === 'SALIDA' ? 't-pink' : 't-blue'}`}>
            <span className="value">
              <CountUp valor={porTipo(tipo)} />
            </span>
            <span className="label">{tipo === 'TRANSFERENCIA' ? 'Transferencias' : `${tipo[0]}${tipo.slice(1).toLowerCase()}s`}</span>
          </div>
        ))}
      </div>

      <section className="card">
        <div className="card-head">
          <h2>Movimientos del periodo</h2>
          <span className="muted">{resultado.length} resultados</span>
        </div>
        {resultado.length === 0 ? (
          <Vacio texto="No hay movimientos en ese rango de fechas." />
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
                  <th>Estado</th>
                </tr>
              </thead>
              <tbody>
                {resultado.map((m) => (
                  <tr key={m.id} className={m.anulado ? 'is-anulado' : ''}>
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
                    <td>{resumenDetalles(datos, m)}</td>
                    <td>{m.anulado ? <span className="badge b-anulado">Anulado</span> : <span className="badge b-ok">Vigente</span>}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}

function Resumen() {
  const { datos } = useStore();
  const masMovidos = useMemo(() => {
    const acumulado = new Map<number, { unidades: number; movimientos: number }>();
    datos.movimientos
      .filter((m) => !m.anulado)
      .forEach((m) =>
        m.detalles.forEach((d) => {
          const actual = acumulado.get(d.productoId) ?? { unidades: 0, movimientos: 0 };
          acumulado.set(d.productoId, { unidades: actual.unidades + d.cantidad, movimientos: actual.movimientos + 1 });
        }),
      );
    return [...acumulado.entries()].map(([productoId, v]) => ({ productoId, ...v })).sort((a, b) => b.unidades - a.unidades);
  }, [datos.movimientos]);

  return (
    <div className="grid cols-2">
      <section className="card">
        <div className="card-head">
          <h2>Stock por bodega</h2>
        </div>
        <div className="stack">
          {datos.bodegas.map((b) => {
            const stock = ocupacion(datos, b.id);
            const pct = (stock / b.capacidad) * 100;
            return (
              <div key={b.id} className="stack" style={{ gap: 6 }}>
                <div className="meta">
                  <b>{b.nombre}</b>
                  <span>
                    <b className="num">{formatoNumero(stock)}</b> / <span className="num">{formatoNumero(b.capacidad)}</span>
                  </span>
                </div>
                <Barra porcentaje={pct} etiqueta={`Ocupación de ${b.nombre}`} tono={pct > 90 ? 'danger' : pct > 75 ? 'warn' : undefined} />
              </div>
            );
          })}
        </div>
      </section>

      <section className="card">
        <div className="card-head">
          <h2>Productos más movidos</h2>
        </div>
        {masMovidos.length === 0 ? (
          <Vacio texto="Todavía no hay movimientos." />
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Producto</th>
                  <th>Unidades</th>
                  <th>Movimientos</th>
                </tr>
              </thead>
              <tbody>
                {masMovidos.map((p) => (
                  <tr key={p.productoId}>
                    <td>{datos.productos.find((x) => x.id === p.productoId)?.nombre}</td>
                    <td className="num">
                      <b>{formatoNumero(p.unidades)}</b>
                    </td>
                    <td className="num">{p.movimientos}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}

export function Reportes() {
  const cargando = useCarga();
  const [pestana, setPestana] = useState<Pestana>('stock');

  if (cargando) return <Esqueleto filas={5} />;

  return (
    <div>
      <div className="tabs" role="tablist" aria-label="Reportes">
        {PESTANAS.map((p) => (
          <button key={p.id} type="button" role="tab" aria-selected={pestana === p.id} onClick={() => setPestana(p.id)}>
            {pestana === p.id && <motion.span layoutId="pastilla-reporte" className="pastilla" transition={{ type: 'spring', stiffness: 400, damping: 32 }} />}
            <span>{p.texto}</span>
          </button>
        ))}
      </div>
      <motion.div key={pestana} initial={{ opacity: 0, y: 10 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.25 }}>
        {pestana === 'stock' && <StockBajo />}
        {pestana === 'fechas' && <PorFechas />}
        {pestana === 'resumen' && <Resumen />}
      </motion.div>
    </div>
  );
}
