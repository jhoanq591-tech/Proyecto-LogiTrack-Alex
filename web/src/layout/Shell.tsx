import { AnimatePresence, motion } from 'motion/react';
import { Boxes, KeyRound, Lock, LogOut, RefreshCw } from 'lucide-react';
import { NavLink, Navigate, Route, Routes, useLocation } from 'react-router-dom';
import { Auditorias } from '../pages/Auditorias';
import { Bodegas } from '../pages/Bodegas';
import { Categorias } from '../pages/Categorias';
import { Dashboard } from '../pages/Dashboard';
import { Movimientos } from '../pages/Movimientos';
import { Productos } from '../pages/Productos';
import { Reportes } from '../pages/Reportes';
import { cerrarSesion, renovarToken, useStore } from '../store';
import type { ApiError, Sesion } from '../types';
import { iniciales, mmss } from '../format';
import { avisar } from '../ui/avisos';
import { useAhora } from '../ui/hooks';
import { Modal } from '../ui/Modal';
import { ErrorApi } from '../ui/piezas';
import { Anillo } from './Anillo';
import { RUTAS } from './rutas';

function tarjetaSesion(sesion: Sesion, restante: number) {
  return (
    <section className="panel-card" aria-label="Sesión">
      <div className="sesion-row">
        <Anillo restanteMs={restante} />
        <div>
          <b>{sesion.nombre}</b>
          <div className="muted" style={{ fontSize: 12, wordBreak: 'break-all' }}>
            {sesion.email}
          </div>
        </div>
      </div>
      <div className="sesion-row" style={{ marginBottom: 12 }}>
        <span className={`badge b-${sesion.rol.toLowerCase()}`}>
          <KeyRound size={12} /> {sesion.rol}
        </span>
        <span className="muted" style={{ fontSize: 12 }}>
          Token de acceso: vence en {mmss(restante)}
        </span>
      </div>
      <button
        type="button"
        className="btn ghost small"
        onClick={() => {
          renovarToken();
          avisar('ok', 'Token renovado con el refresh token');
        }}
      >
        <RefreshCw size={14} /> Renovar token
      </button>
    </section>
  );
}

function Prohibido({ path }: { path: string }) {
  const error: ApiError = {
    timestamp: new Date().toISOString().slice(0, -1),
    status: 403,
    error: 'Forbidden',
    message: 'No tienes permisos para este recurso',
    path,
  };
  return (
    <div className="card" style={{ maxWidth: 640 }}>
      <div className="card-head">
        <h2>Acceso restringido</h2>
      </div>
      <p className="muted" style={{ marginBottom: 14 }}>
        Esta sección es solo para administradores. Un empleado recibe esta respuesta del servidor.
      </p>
      <ErrorApi error={error} />
    </div>
  );
}

export function Shell() {
  const { sesion } = useStore();
  const ubicacion = useLocation();
  const ahora = useAhora();

  if (!sesion) return null;
  const restante = sesion.expiraEn - ahora;
  const vencida = restante <= 0;
  const ruta = RUTAS.find((r) => ubicacion.pathname.startsWith(r.path)) ?? RUTAS[0];
  const vencimiento: ApiError = {
    timestamp: new Date().toISOString().slice(0, -1),
    status: 401,
    error: 'Unauthorized',
    message: 'El token ha expirado',
    path: ubicacion.pathname,
  };

  return (
    <div className="app">
      <nav className="rail" aria-label="Módulos">
        <div className="logo" aria-hidden="true">
          <Boxes size={24} />
        </div>
        {RUTAS.map((r) => {
          const Icono = r.icono;
          const bloqueada = r.soloAdmin && sesion.rol !== 'ADMIN';
          return (
            <NavLink key={r.path} to={r.path} aria-label={r.titulo}>
              <Icono size={21} />
              {bloqueada && (
                <span className="lock" aria-hidden="true">
                  <Lock size={9} />
                </span>
              )}
              <span className="tip">{r.titulo}</span>
            </NavLink>
          );
        })}
        <span className="spacer" />
        <button type="button" className="rail-btn" onClick={cerrarSesion} aria-label="Cerrar sesión">
          <LogOut size={20} />
          <span className="tip">Cerrar sesión</span>
        </button>
      </nav>

      <aside className="panel" aria-label="Información de la pantalla">
        <section className="panel-card">
          <h2>{ruta.titulo}</h2>
          <p className="lead">{ruta.resumen}</p>
          <h3>Reglas del sistema</h3>
          <ul>
            {ruta.reglas.map((regla) => (
              <li key={regla}>{regla}</li>
            ))}
          </ul>
          <h3>Endpoints</h3>
          <ul>
            {ruta.endpoints.map((e) => (
              <li key={e.metodo + e.ruta} className="ep">
                <span className="endpoint">
                  <b>{e.metodo}</b>
                  {e.ruta}
                </span>
              </li>
            ))}
          </ul>
        </section>
        {tarjetaSesion(sesion, Math.max(0, restante))}
        <p className="credito">
          Estilo inspirado en «Admin File Manager Page Design» de Haris UX UI (CC BY 4.0).
        </p>
      </aside>

      <div className="main">
        <header className="topbar">
          <h1>{ruta.titulo}</h1>
          <span className="grow" />
          <span className="pill demo">Demostración visual · datos de ejemplo</span>
          <span className="solo-movil">
            <Anillo restanteMs={Math.max(0, restante)} tamano={44} />
          </span>
          <span className={`badge b-${sesion.rol.toLowerCase()}`}>{sesion.rol}</span>
          <span className="avatar" title={sesion.nombre} aria-label={sesion.nombre}>
            {iniciales(sesion.nombre)}
          </span>
        </header>
        <main className="content">
          <AnimatePresence mode="wait">
            <motion.div
              key={ubicacion.pathname}
              initial={{ opacity: 0, y: 14 }}
              animate={{ opacity: 1, y: 0 }}
              exit={{ opacity: 0, y: -8 }}
              transition={{ duration: 0.22, ease: 'easeOut' }}
            >
              <Routes location={ubicacion}>
                <Route path="/dashboard" element={<Dashboard />} />
                <Route path="/categorias" element={<Categorias />} />
                <Route path="/bodegas" element={<Bodegas />} />
                <Route path="/productos" element={<Productos />} />
                <Route path="/movimientos" element={<Movimientos />} />
                <Route path="/reportes" element={<Reportes />} />
                <Route
                  path="/auditorias"
                  element={sesion.rol === 'ADMIN' ? <Auditorias /> : <Prohibido path="/auditorias" />}
                />
                <Route path="*" element={<Navigate to="/dashboard" replace />} />
              </Routes>
            </motion.div>
          </AnimatePresence>
        </main>
      </div>

      <AnimatePresence>
        {vencida && (
          <Modal titulo="Sesión vencida" onCerrar={() => undefined}>
            <p className="muted">
              El token de acceso dura 15 minutos. Se puede pedir uno nuevo con el refresh token o iniciar sesión otra vez.
            </p>
            <ErrorApi error={vencimiento} />
            <div className="modal-actions">
              <button type="button" className="btn ghost" onClick={cerrarSesion}>
                Iniciar sesión
              </button>
              <button
                type="button"
                className="btn"
                onClick={() => {
                  renovarToken();
                  avisar('ok', 'Token renovado con el refresh token');
                }}
              >
                <RefreshCw size={16} /> Renovar token
              </button>
            </div>
          </Modal>
        )}
      </AnimatePresence>
    </div>
  );
}
