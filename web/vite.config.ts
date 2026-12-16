import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Rutas relativas: la web funciona igual en GitHub Pages (subcarpeta del repositorio) y en local.
export default defineConfig({
  base: './',
  plugins: [react()],
});
