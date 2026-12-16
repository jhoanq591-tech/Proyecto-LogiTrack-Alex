import { useEffect, useRef, type ReactNode } from 'react';
import { motion } from 'motion/react';
import { X } from 'lucide-react';

interface Props {
  titulo: string;
  onCerrar: () => void;
  ancho?: boolean;
  children: ReactNode;
}

export function Modal({ titulo, onCerrar, ancho, children }: Props) {
  const caja = useRef<HTMLDivElement>(null);
  // Referencia estable: así el foco no se reinicia cuando el padre se vuelve a renderizar.
  const cerrar = useRef(onCerrar);
  cerrar.current = onCerrar;

  useEffect(() => {
    const anterior = document.activeElement as HTMLElement | null;
    caja.current?.focus();
    const alTeclear = (evento: KeyboardEvent): void => {
      if (evento.key === 'Escape') cerrar.current();
    };
    document.addEventListener('keydown', alTeclear);
    return () => {
      document.removeEventListener('keydown', alTeclear);
      anterior?.focus();
    };
  }, []);

  return (
    <motion.div
      className="overlay"
      initial={{ opacity: 0 }}
      animate={{ opacity: 1 }}
      exit={{ opacity: 0 }}
      onMouseDown={(evento) => {
        if (evento.target === evento.currentTarget) cerrar.current();
      }}
    >
      <motion.div
        ref={caja}
        className={`modal${ancho ? ' wide' : ''}`}
        role="dialog"
        aria-modal="true"
        aria-label={titulo}
        tabIndex={-1}
        initial={{ opacity: 0, y: 24, scale: 0.96 }}
        animate={{ opacity: 1, y: 0, scale: 1 }}
        exit={{ opacity: 0, y: 16, scale: 0.97 }}
        transition={{ type: 'spring', stiffness: 380, damping: 30 }}
      >
        <div className="modal-head">
          <h2>{titulo}</h2>
          <button type="button" className="btn ghost icon-only" onClick={onCerrar} aria-label="Cerrar">
            <X size={18} />
          </button>
        </div>
        {children}
      </motion.div>
    </motion.div>
  );
}
