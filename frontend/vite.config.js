import { defineConfig, loadEnv } from 'vite';

export default defineConfig(({ mode }) => {
  const { ORDERS_DEV_GATEWAY = 'http://localhost:8380' } = loadEnv(mode, process.cwd(), 'ORDERS_DEV_');
  return {
    server: { port: 8088, strictPort: true, proxy: { '/api': ORDERS_DEV_GATEWAY } },
    esbuild: { jsx: 'automatic' },
  };
});
