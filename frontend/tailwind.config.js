/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        primary: {
          50: '#f0f4ff',
          100: '#dbe4ff',
          500: '#4A90D9',
          600: '#357ABD',
          700: '#2563eb',
        },
        accent: {
          500: '#FF8C00',
          600: '#FF6200',
        }
      }
    },
  },
  plugins: [],
}
