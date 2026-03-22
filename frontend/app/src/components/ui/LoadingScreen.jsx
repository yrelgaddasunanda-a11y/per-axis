export default function LoadingScreen({ isVisible = true }) {
  return (
    <div
      className={`fixed inset-0 bg-white z-50 flex flex-col items-center justify-center transition-opacity duration-300 ${
        isVisible ? 'opacity-100' : 'opacity-0 pointer-events-none'
      }`}
      aria-hidden={!isVisible}
      role="status"
      aria-label="Loading"
    >
      {/* Logo */}
      <div className="flex items-center gap-3 mb-2">
        <div className="w-10 h-10 rounded-2xl bg-gradient-brand flex items-center justify-center text-white font-black text-xl select-none">
          P
        </div>
        <span
          className="text-2xl font-bold text-surface-900 select-none"
          style={{ fontFamily: "'Plus Jakarta Sans', sans-serif" }}
        >
          Per<span className="text-brand-500">-axis</span>
        </span>
      </div>

      {/* Spinner */}
      <div className="mt-6 w-8 h-8 rounded-full border-4 border-surface-100 border-t-brand-600 animate-spin" />
    </div>
  )
}
