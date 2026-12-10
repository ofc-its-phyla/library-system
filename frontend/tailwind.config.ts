import type { Config } from 'tailwindcss';

// Design tokens from CLAUDE.md section 13. Use these names, never raw hex in components.
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        primary: '#0F4C5C',
        accent: '#E09F3E',
        free: '#2E9E5B',
        filling: '#E0A800',
        full: '#C8423B',
        surface: '#FFFFFF',
        panel: '#EEF4F5',
      },
      borderRadius: {
        DEFAULT: '8px',
      },
      fontFamily: {
        // Inter if installed on the machine, else the system UI font. No CDN: the app runs on the LAN.
        sans: ['Inter', 'system-ui', 'Segoe UI', 'Roboto', 'sans-serif'],
      },
    },
  },
  plugins: [],
} satisfies Config;
