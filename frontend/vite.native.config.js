import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import legacy from '@vitejs/plugin-legacy';

// V9.0: the React Native screens for phones and tablets, built for the browser with react-native-web -> static/m (served at /m/).
export default defineConfig({
  root: 'native',
  base: '/m/',
  publicDir: false,
  resolve: { alias: { 'react-native': 'react-native-web' }, extensions: ['.web.jsx', '.web.js', '.mjs', '.js', '.jsx', '.json'] },
  plugins: [react(), legacy({ targets: ['edge >= 79', 'chrome >= 61', 'android >= 6', 'safari >= 11'] })],
  build: { outDir: '../../src/main/resources/static/m', emptyOutDir: true, chunkSizeWarningLimit: 500 },
  server: { port: 5174, fs: { allow: ['..'] }, proxy: { '/api': 'http://localhost:8093', '/brand': 'http://localhost:8093' } },
});
