import { useSyncExternalStore } from 'react';

export interface Aviso {
  id: number;
  tipo: 'ok' | 'error';
  texto: string;
}

let avisos: Aviso[] = [];
let contador = 0;
const oyentes = new Set<() => void>();

const emitir = (): void => oyentes.forEach((oyente) => oyente());

export function quitarAviso(id: number): void {
  avisos = avisos.filter((aviso) => aviso.id !== id);
  emitir();
}

export function avisar(tipo: Aviso['tipo'], texto: string): void {
  contador += 1;
  const id = contador;
  avisos = [...avisos, { id, tipo, texto }];
  emitir();
  window.setTimeout(() => quitarAviso(id), 4200);
}

export function useAvisos(): Aviso[] {
  return useSyncExternalStore(
    (oyente) => {
      oyentes.add(oyente);
      return () => oyentes.delete(oyente);
    },
    () => avisos,
  );
}
