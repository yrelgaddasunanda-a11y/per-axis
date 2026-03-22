/** @type {import('tailwindcss').Config} */
module.exports = {
  content: ['./app/**/*.{js,jsx,ts,tsx}', './components/**/*.{js,jsx,ts,tsx}', './lib/**/*.{js,jsx}'],
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        brand:   { 50:'#eef2ff',100:'#e0e7ff',200:'#c7d2fe',300:'#a5b4fc',400:'#818cf8',500:'#6366f1',600:'#4f46e5',700:'#4338ca',800:'#3730a3',900:'#312e81',950:'#1e1b4b' },
        gold:    { 50:'#fffbeb',100:'#fef3c7',200:'#fde68a',300:'#fcd34d',400:'#fbbf24',500:'#f59e0b',600:'#d97706',700:'#b45309' },
        surface: { 0:'#ffffff',50:'#f8fafc',100:'#f1f5f9',200:'#e2e8f0',300:'#cbd5e1',400:'#94a3b8',500:'#64748b',600:'#475569',700:'#334155',800:'#1e293b',900:'#0f172a',950:'#060d1a' },
        success: { light:'#d1fae5', DEFAULT:'#10b981', dark:'#065f46' },
        warning: { light:'#fef3c7', DEFAULT:'#f59e0b', dark:'#92400e' },
        danger:  { light:'#fee2e2', DEFAULT:'#ef4444', dark:'#7f1d1d' },
        info:    { light:'#dbeafe', DEFAULT:'#3b82f6', dark:'#1e3a8a' },
      },
      fontFamily: {
        display: ['"Plus Jakarta Sans"', 'sans-serif'],
        sans:    ['"DM Sans"', 'ui-sans-serif', 'system-ui'],
        mono:    ['"JetBrains Mono"', 'ui-monospace', 'monospace'],
      },
      fontSize: { '2xs': ['0.625rem', { lineHeight: '0.875rem' }] },
      borderRadius: { '4xl': '2rem', '5xl': '2.5rem' },
      boxShadow: {
        'glow':          '0 0 20px rgba(99,102,241,0.35)',
        'glow-gold':     '0 0 20px rgba(245,158,11,0.35)',
        'glow-sm':       '0 0 10px rgba(99,102,241,0.2)',
        'card':          '0 1px 3px rgba(0,0,0,0.08), 0 1px 2px rgba(0,0,0,0.06)',
        'card-hover':    '0 8px 30px rgba(0,0,0,0.12)',
        'card-premium':  '0 4px 24px rgba(99,102,241,0.1), 0 1px 3px rgba(0,0,0,0.08)',
        'modal':         '0 25px 60px rgba(0,0,0,0.35)',
      },
      backgroundImage: {
        'mesh-brand':     'radial-gradient(at 40% 20%, hsla(240,100%,74%,0.15) 0px, transparent 50%), radial-gradient(at 80% 0%, hsla(258,100%,56%,0.1) 0px, transparent 50%)',
        'gradient-brand': 'linear-gradient(135deg, #4f46e5 0%, #7c3aed 100%)',
        'gradient-gold':  'linear-gradient(135deg, #d97706 0%, #f59e0b 100%)',
        'shimmer':        'linear-gradient(90deg, transparent 25%, rgba(255,255,255,0.08) 50%, transparent 75%)',
      },
      animation: {
        'fade-in':   'fadeIn 0.3s ease-out',
        'fade-up':   'fadeUp 0.4s ease-out',
        'scale-in':  'scaleIn 0.2s ease-out',
        'shimmer':   'shimmer 2s infinite linear',
        'float':     'float 3s ease-in-out infinite',
        'bounce-sm': 'bounceSm 0.5s ease',
        'slide-up':  'slideUp 0.4s ease-out',
      },
      keyframes: {
        fadeIn:   { from:{ opacity:'0' }, to:{ opacity:'1' } },
        fadeUp:   { from:{ opacity:'0', transform:'translateY(12px)' }, to:{ opacity:'1', transform:'translateY(0)' } },
        scaleIn:  { from:{ opacity:'0', transform:'scale(0.95)' }, to:{ opacity:'1', transform:'scale(1)' } },
        shimmer:  { '0%':{ backgroundPosition:'-200% 0' }, '100%':{ backgroundPosition:'200% 0' } },
        float:    { '0%,100%':{ transform:'translateY(0)' }, '50%':{ transform:'translateY(-6px)' } },
        bounceSm: { '0%,100%':{ transform:'translateY(0)' }, '50%':{ transform:'translateY(-4px)' } },
        slideUp:  { from:{ opacity:'0', transform:'translateY(16px)' }, to:{ opacity:'1', transform:'translateY(0)' } },
      },
    },
  },
  plugins: [],
}
