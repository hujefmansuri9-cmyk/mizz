/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        canvas: '#090D16',
        panel: '#111827',
        elevated: '#1E293B',
        accent: '#818CF8'
      }
    }
  },
  plugins: []
};
