import { defineConfig } from 'vite';

export default defineConfig({
  server: { port: 8088, strictPort: true, proxy: { '/api': 'http://localhost:8380' } },
  esbuild: { jsx: 'automatic' },
});
