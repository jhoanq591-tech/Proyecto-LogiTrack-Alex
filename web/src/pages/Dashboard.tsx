import { useMemo } from 'react';
import { TriangleAlert, ArrowLeftRight, Package, Warehouse } from 'lucide-react';
import { STOCK_BAJO, ocupacion, useStore } from '../store';
import { formatoFechaHora, formatoNumero } from '../format';
import { useCarga } from '../ui/hooks';
import { Barra, CountUp, Entrada, Esqueleto, Vacio } from '../ui/piezas';
import { InsigniaTipo, RutaMovimiento, ordenarMovimientos } from './comun';

export function Dashboard() {
  const { datos } = useStore();
  const cargando = useCarga();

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
    return [...acumulado.entries()]
      .map(([productoId, valor]) => ({ productoId, ...valor }))
      .sort((a, b) => b.unidades - a.unidades)
      .slice(0, 5);
  }, [datos.movimientos]);

  const bajos = datos.productos.filter((p) => p.stock < STOCK_BAJO);
  const ultimos = ordenarMovimientos(datos.movimientos).slice(0, 5);
  const generado = new Date().toLocaleTimeString('es-CO', { hour: '2-digit', minute: '2-digit' });

  if (cargando) {
    return (
      <div className="stack">
        <div className="grid cols-4">
          {[0, 1, 2, 3].map((i) => (
            <div key={i} className="skeleton" style={{ height: 130, borderRadius: 18 }} />
          ))}
        </div>
        <Esqueleto filas={5} />
      </div>
    );
  }

  const tarjetas = [
    { clase: 't-lilac', icono: <Warehouse size={20} />, valor: datos.bodegas.length, etiqueta: 'Bodegas', nota: 'registradas' },
    { clase: 't-blue', icono: <Package size={20} />, valor: datos.productos.length, etiqueta: 'Productos', nota: 'en el catálogo' },
    { clase: 't-green', icono: <ArrowLeftRight size={20} />, valor: datos.movimientos.length, etiqueta: 'Movimientos', nota: 'registrados' },
    { clase: 't-amber', icono: <TriangleAlert size={20} />, valor: bajos.length, etiqueta: 'Stock bajo', nota: `menos de ${STOCK_BAJO} unidades` },
  ];

  return (
    <div className="stack">
      <div className="grid cols-4">
        {tarjetas.map((t, i) => (
          <Entrada key={t.etiqueta} indice={i}>
            <div className={`tile ${t.clase}`}>
              <span className="icon">{t.icono}</span>
              <span className="value">
                <CountUp valor={t.valor} />
              </span>
              <span className="label">{t.etiqueta}</span>
              <span className="hint">{t.nota}</span>
            </div>
          </Entrada>
        ))}
      </div>

      <div className="grid cols-2">
        <Entrada indice={4}>
          <section className="card" aria-label="Stock por bodega">
            <div className="card-head">
              <h2>Stock por bodega</h2>
              <span className="muted">Generado a las {generado}</span>
            </div>
            <div className="stack">
              {datos.bodegas.map((bodega) => {
                const stock = ocupacion(datos, bodega.id);
                const pct = (stock / bodega.capacidad) * 100;
                return (
                  <div key={bodega.id} className="bodega-card">
                    <div className="top">
                      <span className="chip-icon" style={{ background: 'var(--violet-soft)', color: 'var(--violet)' }}>
                        <Warehouse size={18} />
                      </span>
                      <b>{bodega.nombre}</b>
                      <span className="badge b-admin num">{pct.toFixed(pct < 10 ? 1 : 0)} %</span>
                    </div>
                    <Barra porcentaje={pct} etiqueta={`Ocupación de ${bodega.nombre}`} tono={pct > 90 ? 'danger' : pct > 75 ? 'warn' : undefined} />
                    <div className="meta">
                      <span>
                        <b className="num">{formatoNumero(stock)}</b> unidades
                      </span>
                      <span>
                        capacidad <b className="num">{formatoNumero(bodega.capacidad)}</b>
                      </span>
                    </div>
                  </div>
                );
              })}
            </div>
          </section>
        </Entrada>

        <div className="stack">
          <Entrada indice={5}>
            <section className="card" aria-label="Productos más movidos">
              <div className="card-head">
                <h2>Productos más movidos</h2>
              </div>
              {masMovidos.length === 0 ? (
                <Vacio texto="Todavía no hay movimientos." />
              ) : (
                masMovidos.map((p) => {
                  const max = masMovidos[0]?.unidades ?? 1;
                  return (
                    <div key={p.productoId} className="list-row">
                      <div className="grow">
                        <div className="nombre">{datos.productos.find((x) => x.id === p.productoId)?.nombre}</div>
                        <Barra porcentaje={(p.unidades / max) * 100} etiqueta="Unidades movidas" />
                      </div>
                      <div style={{ textAlign: 'right' }}>
                        <b className="num">{formatoNumero(p.unidades)}</b>
                        <div className="muted" style={{ fontSize: 12 }}>
                          {p.movimientos} mov.
                        </div>
                      </div>
                    </div>
                  );
                })
              )}
            </section>
          </Entrada>

          <Entrada indice={6}>
            <section className="card" aria-label="Productos con stock bajo">
              <div className="card-head">
                <h2>Stock bajo</h2>
                <span className="badge b-low">{bajos.length}</span>
              </div>
              {bajos.length === 0 ? (
                <Vacio texto="Ningún producto por debajo del mínimo." />
              ) : (
                bajos.map((p) => (
                  <div key={p.id} className="list-row">
                    <span className="nombre grow">{p.nombre}</span>
                    <span className="badge b-low num">{p.stock} uds.</span>
                  </div>
                ))
              )}
            </section>
          </Entrada>
        </div>
      </div>

      <Entrada indice={7}>
        <section className="card" aria-label="Últimos movimientos">
          <div className="card-head">
            <h2>Últimos movimientos</h2>
          </div>
          {ultimos.length === 0 ? (
            <Vacio texto="Todavía no hay movimientos." />
          ) : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Fecha</th>
                    <th>Tipo</th>
                    <th>Bodega</th>
                    <th>Usuario</th>
                    <th>Estado</th>
                  </tr>
                </thead>
                <tbody>
                  {ultimos.map((m) => (
                    <tr key={m.id} className={m.anulado ? 'is-anulado' : ''}>
                      <td className="num">{formatoFechaHora(m.fecha)}</td>
                      <td>
                        <InsigniaTipo tipo={m.tipo} />
                      </td>
                      <td>
                        <RutaMovimiento datos={datos} movimiento={m} />
                      </td>
                      <td>{m.usuario}</td>
                      <td>{m.anulado ? <span className="badge b-anulado">Anulado</span> : <span className="badge b-ok">Vigente</span>}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      </Entrada>
    </div>
  );
}
