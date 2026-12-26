import react from '@vitejs/plugin-react';
import { defineConfig } from 'vitest/config';

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    strictPort: true,
    // The browser only talks to this server, which passes API calls on to Spring Boot
    proxy: { '/api': process.env.API_URL ?? 'http://localhost:8081' },
  },
  test: { environment: 'jsdom', globals: true },
});
