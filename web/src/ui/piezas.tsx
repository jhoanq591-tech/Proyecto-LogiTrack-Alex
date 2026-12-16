import { useEffect, useRef, type ReactNode } from 'react';
import { animate, motion, useReducedMotion } from 'motion/react';
import { CircleAlert, Inbox } from 'lucide-react';
import { formatoNumero } from '../format';
import type { ApiError } from '../types';

interface CountUpProps {
  valor: number;
  formato?: (valor: number) => string;
}

/** Número que sube desde 0 al aparecer. */
export function CountUp({ valor, formato = formatoNumero }: CountUpProps) {
  const nodo = useRef<HTMLSpanElement>(null);
  const reducir = useReducedMotion();

  useEffect(() => {
    const elemento = nodo.current;
    if (!elemento) return;
    if (reducir) {
      elemento.textContent = formato(valor);
      return;
    }
    const control = animate(0, valor, {
      duration: 0.9,
      ease: 'easeOut',
      onUpdate: (actual) => {
        elemento.textContent = formato(Math.round(actual));
      },
    });
    return () => control.stop();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [valor, reducir]);

  return (
    <span ref={nodo} className="num">
      {formato(valor)}
    </span>
  );
}

interface BarraProps {
  porcentaje: number;
  tono?: 'warn' | 'danger';
  etiqueta?: string;
}

export function Barra({ porcentaje, tono, etiqueta }: BarraProps) {
  const limitado = Math.min(100, Math.max(0, porcentaje));
  return (
    <div
      className={`bar ${tono ?? ''}`}
      role="progressbar"
      aria-label={etiqueta}
      aria-valuenow={Math.round(limitado)}
      aria-valuemin={0}
      aria-valuemax={100}
    >
      <motion.span
        initial={{ width: 0 }}
        animate={{ width: `${limitado}%` }}
        transition={{ duration: 0.9, ease: [0.22, 1, 0.36, 1] }}
      />
    </div>
  );
}

/** Muestra un error con la misma forma que ErrorResponseDto del backend. */
export function ErrorApi({ error }: { error: ApiError }) {
  return (
    <motion.div
      className="api-error"
      role="alert"
      initial={{ opacity: 0, y: -6 }}
      animate={{ opacity: 1, y: 0, x: [0, -6, 6, -4, 4, 0] }}
      transition={{ duration: 0.45 }}
    >
      <div className="head">
        <CircleAlert size={18} />
        {error.status} {error.error}
      </div>
      <div>{error.message}</div>
      <pre>{JSON.stringify(error, null, 2)}</pre>
    </motion.div>
  );
}

export function Vacio({ icono, texto }: { icono?: ReactNode; texto: string }) {
  return (
    <div className="empty">
      {icono ?? <Inbox size={30} />}
      <span>{texto}</span>
    </div>
  );
}

export function Esqueleto({ filas = 4 }: { filas?: number }) {
  return (
    <div className="stack" aria-hidden="true">
      {Array.from({ length: filas }, (_, i) => (
        <div key={i} className="skeleton" style={{ height: 44 }} />
      ))}
    </div>
  );
}

/** Aparición escalonada: cada elemento entra un poco después del anterior. */
export function Entrada({ indice = 0, className, children }: { indice?: number; className?: string; children: ReactNode }) {
  return (
    <motion.div
      className={className}
      initial={{ opacity: 0, y: 18 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ delay: indice * 0.07, duration: 0.4, ease: [0.22, 1, 0.36, 1] }}
    >
      {children}
    </motion.div>
  );
}
