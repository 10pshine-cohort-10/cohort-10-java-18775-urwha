import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  // Fixed port: the backend's CORS setting allows http://localhost:5173 by default
  server: { port: 5173, strictPort: true },
});
