/** @type {import('tailwindcss').Config} */
export default {
  darkMode: 'class',
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        navy: {
          900: '#0F172A',
          950: '#0B1728',
        },
        cyber: {
          dark: '#060B16',
          darkBgStart: '#060B16',
          darkBgEnd: '#0B1426',
          slate: '#0E1729',
          cardDark: '#101B30',
          cardElevatedDark: '#162440',
          borderDark: '#1E2F4C',
          lightBgStart: '#F6F9FC',
          lightBgEnd: '#EEF4FB',
          lightBorder: '#DCE6F2',
          navy: '#0F172A',
          blue: '#2563EB',
          cyan: '#0284C7',
          cyanGlow: '#38BDF8',
          indigo: '#4F46E5',
          safe: '#10B981',
          danger: '#EF4444',
          warning: '#F59E0B',
        },
      },
      fontFamily: {
        sans: ['Inter', 'Segoe UI', 'system-ui', '-apple-system', 'sans-serif'],
        mono: ['JetBrains Mono', 'Fira Code', 'Consolas', 'monospace'],
      },
      boxShadow: {
        saas: '0 1px 2px rgba(15, 23, 42, 0.04), 0 6px 16px -4px rgba(15, 23, 42, 0.05)',
        'saas-hover': '0 4px 12px rgba(15, 23, 42, 0.06), 0 12px 24px -6px rgba(2, 132, 199, 0.08)',
      },
    },
  },
  plugins: [],
};
