/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        hsbc: { red: '#DB0011', dark: '#A5000C', navy: '#0A1E3C', ink: '#1A1A1A' },
        surface: '#F5F6F7',
      },
      fontFamily: { sans: ['Roboto', 'Inter', 'system-ui', 'sans-serif'], mono: ['IBM Plex Mono', 'Menlo', 'monospace'] },
      boxShadow: { card: '0 1px 2px rgba(10,30,60,.06), 0 8px 24px rgba(10,30,60,.06)' },
    },
  },
  plugins: [],
}
