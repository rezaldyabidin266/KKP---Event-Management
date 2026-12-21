import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useRef,
  useState,
  type ReactNode,
} from 'react';
import { createPortal } from 'react-dom';

type ToastKind = 'success' | 'error';
type Toast = { id: number; message: string; kind: ToastKind };
type Notify = (message: string, kind?: ToastKind) => void;
const ToastContext = createContext<Notify | null>(null);

function ToastItem({ toast, dismiss }: { toast: Toast; dismiss: (id: number) => void }) {
  const [hovered, setHovered] = useState(false);
  const [focused, setFocused] = useState(false);
  useEffect(() => {
    if (hovered || focused) return;
    const timer = window.setTimeout(() => dismiss(toast.id), 6500);
    return () => window.clearTimeout(timer);
  }, [toast.id, dismiss, hovered, focused]);

  return (
    <div
      className={`toast toast-${toast.kind}`}
      role={toast.kind === 'error' ? 'alert' : 'status'}
      aria-atomic="true"
      onMouseEnter={() => setHovered(true)}
      onMouseLeave={() => setHovered(false)}
      onFocus={() => setFocused(true)}
      onBlur={(event) => {
        if (!event.currentTarget.contains(event.relatedTarget)) setFocused(false);
      }}
    >
      <span className="toast-icon" aria-hidden="true">
        {toast.kind === 'success' ? '✓' : '!'}
      </span>
      <div className="toast-content">
        <strong>{toast.kind === 'success' ? 'Berhasil' : 'Terjadi kesalahan'}</strong>
        <p>{toast.message}</p>
      </div>
      <button
        className="toast-close"
        type="button"
        aria-label="Tutup notifikasi"
        onClick={() => dismiss(toast.id)}
      >
        ×
      </button>
    </div>
  );
}

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([]);
  const nextId = useRef(0);
  const dismiss = useCallback(
    (id: number) => setToasts((items) => items.filter((item) => item.id !== id)),
    [],
  );
  const notify = useCallback<Notify>((message, kind = 'error') => {
    if (!message.trim()) return;
    const toast = { id: ++nextId.current, message, kind };
    setToasts((items) => [
      ...items.filter((item) => item.message !== message || item.kind !== kind).slice(-3),
      toast,
    ]);
  }, []);
  return (
    <ToastContext.Provider value={notify}>
      {children}
      {createPortal(
        <section className="toast-region" aria-label="Notifikasi">
          {toasts.map((toast) => (
            <ToastItem key={toast.id} toast={toast} dismiss={dismiss} />
          ))}
        </section>,
        document.body,
      )}
    </ToastContext.Provider>
  );
}

export function useToast() {
  const notify = useContext(ToastContext);
  if (!notify) throw new Error('useToast memerlukan ToastProvider');
  return notify;
}
