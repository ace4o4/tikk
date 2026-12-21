import { defineConfig } from 'vite';
import { resolve } from 'node:path';

export default defineConfig({
  base: process.env.BASE_PATH ?? (process.env.VERCEL ? '/' : '/tikk/'),
  build: {
    outDir: 'dist',
    emptyOutDir: true,
    rollupOptions: {
      input: {
        main: resolve(__dirname, 'index.html'),
        privacy: resolve(__dirname, 'privacy/index.html'),
        changelog: resolve(__dirname, 'changelog/index.html')
      }
    }
  }
});

