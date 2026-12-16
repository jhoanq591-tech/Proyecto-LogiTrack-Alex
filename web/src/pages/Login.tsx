import { useState, type FormEvent } from 'react';
import { motion } from 'motion/react';
import { ArrowLeftRight, Boxes, ClipboardCheck, LogIn, ShieldCheck, UserPlus } from 'lucide-react';
import { iniciarSesion, registrarUsuario } from '../store';
import type { ApiError, Rol } from '../types';
import { ErrorApi } from '../ui/piezas';

const CARACTERISTICAS = [
  { icono: ArrowLeftRight, texto: 'Entradas, salidas y transferencias' },
  { icono: ClipboardCheck, texto: 'Auditoría automática de cada cambio' },
  { icono: ShieldCheck, texto: 'Roles ADMIN y EMPLEADO con token JWT' },
];

export function Login() {
  const [modo, setModo] = useState<'ingreso' | 'registro'>('ingreso');
  const [nombre, setNombre] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [rol, setRol] = useState<Rol>('EMPLEADO');
  const [error, setError] = useState<ApiError | null>(null);

  const enviar = (evento: FormEvent): void => {
    evento.preventDefault();
    const resultado =
      modo === 'ingreso' ? iniciarSesion(email, password) : registrarUsuario(nombre, email, password, rol);
    setError(resultado.ok ? null : resultado.error);
  };

  return (
    <div className="login">
      <section className="login-art" aria-hidden="true">
        <motion.span
          className="orb"
          style={{ width: 360, height: 360, right: -110, top: -90 }}
          animate={{ y: [0, 18, 0], scale: [1, 1.05, 1] }}
          transition={{ duration: 9, repeat: Infinity, ease: 'easeInOut' }}
        />
        <motion.span
          className="orb"
          style={{ width: 220, height: 220, left: -70, bottom: 120 }}
          animate={{ y: [0, -14, 0] }}
          transition={{ duration: 7, repeat: Infinity, ease: 'easeInOut' }}
        />
        <div style={{ position: 'relative' }}>
          <Boxes size={34} />
          <h1 style={{ marginTop: 28 }}>Inventario claro, bodega por bodega.</h1>
          <p>LogiTrack controla el stock de varias bodegas y deja registro de quién cambió qué y cuándo.</p>
        </div>
        <div className="features">
          {CARACTERISTICAS.map(({ icono: Icono, texto }, indice) => (
            <motion.div
              key={texto}
              initial={{ opacity: 0, x: -20 }}
              animate={{ opacity: 1, x: 0 }}
              transition={{ delay: 0.2 + indice * 0.12 }}
            >
              <Icono size={18} />
              {texto}
            </motion.div>
          ))}
        </div>
      </section>

      <section className="login-form">
        <motion.form
          className="card"
          onSubmit={enviar}
          noValidate
          initial={{ opacity: 0, y: 24 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ type: 'spring', stiffness: 220, damping: 24 }}
        >
          <div>
            <h2>{modo === 'ingreso' ? 'Iniciar sesión' : 'Crear cuenta'}</h2>
            <p className="muted">{modo === 'ingreso' ? 'Ingresa con tu correo y contraseña.' : 'Completa tus datos para registrarte.'}</p>
          </div>

          {modo === 'registro' && (
            <div className="field">
              <label htmlFor="nombre">Nombre</label>
              <input id="nombre" value={nombre} onChange={(e) => setNombre(e.target.value)} autoComplete="name" />
            </div>
          )}
          <div className="field">
            <label htmlFor="correo">Correo</label>
            <input id="correo" type="email" value={email} onChange={(e) => setEmail(e.target.value)} autoComplete="email" />
          </div>
          <div className="field">
            <label htmlFor="clave">Contraseña</label>
            <input
              id="clave"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              autoComplete={modo === 'ingreso' ? 'current-password' : 'new-password'}
            />
            {modo === 'registro' && <span className="help">Entre 8 y 72 caracteres.</span>}
          </div>
          {modo === 'registro' && (
            <div className="field">
              <label htmlFor="rol">Rol</label>
              <select id="rol" value={rol} onChange={(e) => setRol(e.target.value as Rol)}>
                <option value="EMPLEADO">EMPLEADO</option>
                <option value="ADMIN">ADMIN</option>
              </select>
            </div>
          )}

          {error && <ErrorApi error={error} />}

          <button type="submit" className="btn" style={{ justifyContent: 'center' }}>
            {modo === 'ingreso' ? <LogIn size={17} /> : <UserPlus size={17} />}
            {modo === 'ingreso' ? 'Entrar' : 'Registrarme'}
          </button>

          <p className="demo-note">
            Demostración sin servidor: entra cualquier correo y contraseña. Un correo que contenga «empleado» entra
            como EMPLEADO; cualquier otro, como ADMIN.
          </p>

          <p className="credito" style={{ textAlign: 'center' }}>
            Estilo inspirado en «Admin File Manager Page Design» de Haris UX UI (CC BY 4.0).
          </p>

          <p className="muted" style={{ textAlign: 'center' }}>
            {modo === 'ingreso' ? '¿No tienes cuenta? ' : '¿Ya tienes cuenta? '}
            <button
              type="button"
              className="link-btn"
              onClick={() => {
                setError(null);
                setModo(modo === 'ingreso' ? 'registro' : 'ingreso');
              }}
            >
              {modo === 'ingreso' ? 'Regístrate' : 'Inicia sesión'}
            </button>
          </p>
        </motion.form>
      </section>
    </div>
  );
}
