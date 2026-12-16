import { useEffect, useState } from 'react';

/** Hora actual refrescada cada `cadaMs`, para cuentas atrás. */
export function useAhora(cadaMs = 1000): number {
  const [ahora, setAhora] = useState(() => Date.now());
  useEffect(() => {
    const id = window.setInterval(() => setAhora(Date.now()), cadaMs);
    return () => window.clearInterval(id);
  }, [cadaMs]);
  return ahora;
}

/** Simula la carga inicial de datos para mostrar el estado "cargando". */
export function useCarga(ms = 650): boolean {
  const [cargando, setCargando] = useState(true);
  useEffect(() => {
    const id = window.setTimeout(() => setCargando(false), ms);
    return () => window.clearTimeout(id);
  }, [ms]);
  return cargando;
}
