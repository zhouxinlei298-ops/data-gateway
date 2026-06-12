import { mergeConfig } from 'vite'
import eslint from 'vite-plugin-eslint'
import baseConfig from './vite.config.base'

import defaultSettings from '../src/config/setting.config';

export default mergeConfig(
  {
    mode: 'development',
    server: {
      open: true,
      port: defaultSettings.devPort,
      host: '0.0.0.0',
      fs: {
        strict: true,
      },
      proxy: {
        '/api': {
          target: 'http://127.0.0.1:8090',
          ws: false,
          changeOrigin: true,
          rewrite: (path) => path.replace(new RegExp(`^/api`), "")
        },
      },
    },
    plugins: [
      eslint({
        cache: false,
        include: ['src/**/*.ts', 'src/**/*.tsx', 'src/**/*.vue'],
        exclude: ['node_modules'],
      }),
    ],
  },
  baseConfig
)
