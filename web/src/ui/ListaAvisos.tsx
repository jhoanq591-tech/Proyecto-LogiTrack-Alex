import { AnimatePresence, motion } from 'motion/react';
import { CircleAlert, CircleCheck } from 'lucide-react';
import { useAvisos } from './avisos';

export function ListaAvisos() {
  const avisos = useAvisos();
  return (
    <div className="toasts" role="status" aria-live="polite">
      <AnimatePresence>
        {avisos.map((aviso) => (
          <motion.div
            key={aviso.id}
            className={`toast ${aviso.tipo}`}
            layout
            initial={{ opacity: 0, x: 40, scale: 0.96 }}
            animate={{ opacity: 1, x: 0, scale: 1 }}
            exit={{ opacity: 0, x: 40 }}
            transition={{ type: 'spring', stiffness: 420, damping: 32 }}
          >
            {aviso.tipo === 'ok' ? <CircleCheck size={18} /> : <CircleAlert size={18} />}
            <span>{aviso.texto}</span>
          </motion.div>
        ))}
      </AnimatePresence>
    </div>
  );
}
