import { createContext, useCallback, useContext, useState } from 'react';

const ToastContext = createContext(() => {});

/** const toast = useToast(); toast('Payment recorded'); */
export const useToast = () => useContext(ToastContext);

/** Shows a short confirmation in the corner for a few seconds. A new message replaces the old one. */
export function ToastProvider({ children }) {
  const [message, setMessage] = useState(null);

  const toast = useCallback((text) => {
    const id = crypto.randomUUID();
    setMessage({ id, text });
    setTimeout(() => setMessage((current) => (current?.id === id ? null : current)), 4000);
  }, []);

  return (
    <ToastContext value={toast}>
      {children}
      <div className="toasts" role="status">
        {message && <div key={message.id} className="toast">{message.text}</div>}
      </div>
    </ToastContext>
  );
}
