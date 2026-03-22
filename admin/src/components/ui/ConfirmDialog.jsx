import { ExclamationTriangleIcon } from '@heroicons/react/24/outline'

export default function ConfirmDialog({ isOpen, title, message, confirmLabel = 'Confirm', confirmClass = 'btn-danger', onConfirm, onCancel }) {
  if (!isOpen) return null
  return (
    <>
      <div className="fixed inset-0 z-50 bg-black/50 backdrop-blur-sm" onClick={onCancel} />
      <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
        <div className="bg-white dark:bg-surface-800 rounded-2xl p-6 max-w-sm w-full shadow-2xl border border-surface-100 dark:border-surface-700 animate-fade-in">
          <div className="flex items-start gap-4">
            <div className="p-2 rounded-xl bg-red-50 dark:bg-red-900/20 flex-shrink-0">
              <ExclamationTriangleIcon className="w-6 h-6 text-red-500" />
            </div>
            <div>
              <h3 className="font-semibold text-surface-900 dark:text-white mb-1">{title}</h3>
              <p className="text-sm text-surface-500 dark:text-surface-400">{message}</p>
            </div>
          </div>
          <div className="flex gap-3 mt-6 justify-end">
            <button onClick={onCancel} className="btn-secondary">Cancel</button>
            <button onClick={onConfirm} className={confirmClass}>{confirmLabel}</button>
          </div>
        </div>
      </div>
    </>
  )
}
