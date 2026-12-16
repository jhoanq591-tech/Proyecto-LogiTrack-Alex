import { useMemo, useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import { ChevronDown } from 'lucide-react';
import { useStore } from '../store';
import type { ApiError, Auditoria, Instantanea, TipoOperacion } from '../types';
import { formatoFechaHora } from '../format';
import { useCarga } from '../ui/hooks';
import { ErrorApi, Esqueleto, Vacio } from '../ui/piezas';

const OPERACIONES: TipoOperacion[] = ['INSERT', 'UPDATE', 'DELETE'];
const TAMANO_PAGINA = 50;

const mostrar = (valor: unknown): string => {
  if (valor === undefined || valor === null) return '—';
  return typeof valor === 'string' ? valor : JSON.stringify(valor);
};

function Cambios({ antes, despues }: { antes: Instantanea | null; despues: Instantanea | null }) {
  const claves = [...new Set([...Object.keys(antes ?? {}), ...Object.keys(despues ?? {})])];
  return (
    <div className="diff" role="table" aria-label="Valores anteriores y nuevos">
      <div className="line muted" role="row">
        <span role="columnheader">Campo</span>
        <span role="columnheader">Antes</span>
        <span role="columnheader">Después</span>
      </div>
      {claves.map((clave) => {
        const a = antes?.[clave];
        const d = despues?.[clave];
        const cambio = mostrar(a) !== mostrar(d);
        return (
          <div key={clave} className={`line${cambio ? ' cambio' : ''}`} role="row">
            <b role="cell">{clave}</b>
            <span role="cell" className={cambio && antes ? 'antes' : ''}>
              {mostrar(a)}
            </span>
            <span role="cell" className={cambio && despues ? 'despues' : ''}>
              {mostrar(d)}
            </span>
          </div>
        );
      })}
    </div>
  );
}

function Fila({ registro }: { registro: Auditoria }) {
  const [abierta, setAbierta] = useState(false);
  return (
    <div className="audit-row">
      <button type="button" className="audit-head" aria-expanded={abierta} onClick={() => setAbierta(!abierta)}>
        <span className={`badge b-${registro.operacion.toLowerCase()}`}>{registro.operacion}</span>
        <span className="grow">
          <b>{registro.entidad}</b> <span className="muted num">#{registro.entidadId}</span>
        </span>
        <span className="muted">{registro.usuario}</span>
        <span className="muted num">{formatoFechaHora(registro.fecha)}</span>
        <motion.span animate={{ rotate: abierta ? 180 : 0 }} style={{ display: 'grid' }}>
          <ChevronDown size={18} />
        </motion.span>
      </button>
      <AnimatePresence initial={false}>
        {abierta && (
          <motion.div
            className="diff-panel"
            initial={{ height: 0, opacity: 0 }}
            animate={{ height: 'auto', opacity: 1 }}
            exit={{ height: 0, opacity: 0 }}
            transition={{ duration: 0.25 }}
          >
            <div className="audit-body">
              <Cambios antes={registro.valoresAnteriores} despues={registro.valoresNuevos} />
            </div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
}

export function Auditorias() {
  const { datos } = useStore();
  const cargando = useCarga();
  const [usuario, setUsuario] = useState('');
  const [operacion, setOperacion] = useState('');
  const [entidad, setEntidad] = useState('');
  const [desde, setDesde] = useState('');
  const [hasta, setHasta] = useState('');

  const usuarios = useMemo(() => [...new Set(datos.auditorias.map((a) => a.usuario))], [datos.auditorias]);
  const entidades = useMemo(() => [...new Set(datos.auditorias.map((a) => a.entidad))], [datos.auditorias]);

  const rangoInvalido = desde !== '' && hasta !== '' && desde > hasta;
  const error: ApiError | null = rangoInvalido
    ? {
        timestamp: new Date().toISOString().slice(0, -1),
        status: 400,
        error: 'Bad Request',
        message: "La fecha 'desde' no puede ser posterior a 'hasta'",
        path: '/auditorias',
      }
    : null;

  const visibles = useMemo(() => {
    if (rangoInvalido) return [];
    const inferior = desde ? new Date(`${desde}T00:00:00`).getTime() : -Infinity;
    const superior = hasta ? new Date(`${hasta}T23:59:59`).getTime() : Infinity;
    return [...datos.auditorias]
      .sort((a, b) => b.fecha.localeCompare(a.fecha) || b.id - a.id)
      .filter((a) => {
        const instante = new Date(a.fecha).getTime();
        return (
          (usuario === '' || a.usuario === usuario) &&
          (operacion === '' || a.operacion === operacion) &&
          (entidad === '' || a.entidad === entidad) &&
          instante >= inferior &&
          instante <= superior
        );
      });
  }, [datos.auditorias, usuario, operacion, entidad, desde, hasta, rangoInvalido]);

  if (cargando) return <Esqueleto filas={6} />;

  return (
    <div className="stack">
      <section className="card">
        <div className="filters">
          <div className="field">
            <label htmlFor="a-usuario">Usuario</label>
            <select id="a-usuario" value={usuario} onChange={(e) => setUsuario(e.target.value)}>
              <option value="">Todos</option>
              {usuarios.map((u) => (
                <option key={u}>{u}</option>
              ))}
            </select>
          </div>
          <div className="field">
            <label htmlFor="a-op">Operación</label>
            <select id="a-op" value={operacion} onChange={(e) => setOperacion(e.target.value)}>
              <option value="">Todas</option>
              {OPERACIONES.map((o) => (
                <option key={o}>{o}</option>
              ))}
            </select>
          </div>
          <div className="field">
            <label htmlFor="a-ent">Entidad</label>
            <select id="a-ent" value={entidad} onChange={(e) => setEntidad(e.target.value)}>
              <option value="">Todas</option>
              {entidades.map((e) => (
                <option key={e}>{e}</option>
              ))}
            </select>
          </div>
          <div className="field">
            <label htmlFor="a-desde">Desde</label>
            <input id="a-desde" type="date" value={desde} onChange={(e) => setDesde(e.target.value)} />
          </div>
          <div className="field">
            <label htmlFor="a-hasta">Hasta</label>
            <input id="a-hasta" type="date" value={hasta} onChange={(e) => setHasta(e.target.value)} />
          </div>
        </div>
        {error && (
          <div style={{ marginTop: 14 }}>
            <ErrorApi error={error} />
          </div>
        )}
      </section>

      <section className="card">
        <div className="card-head">
          <h2>Registro de cambios</h2>
          <span className="muted">
            {visibles.length} registros · máximo {TAMANO_PAGINA} por página
          </span>
        </div>
        {visibles.length === 0 ? (
          <Vacio texto="No hay registros con esos filtros." />
        ) : (
          visibles.slice(0, TAMANO_PAGINA).map((registro) => <Fila key={registro.id} registro={registro} />)
        )}
      </section>
    </div>
  );
}
