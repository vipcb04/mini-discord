import type { PropsWithChildren } from "react";

interface DialogProps extends PropsWithChildren {
  title: string;
  onClose: () => void;
}

export function Dialog({ title, onClose, children }: DialogProps) {
  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4"
      role="presentation"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) onClose();
      }}
    >
      <section
        aria-labelledby="dialog-title"
        aria-modal="true"
        className="w-full max-w-lg rounded-xl border border-white/10 bg-[#2b2d31] p-6 shadow-2xl"
        role="dialog"
      >
        <div className="mb-5 flex items-center justify-between">
          <h2 className="text-xl font-bold text-white" id="dialog-title">{title}</h2>
          <button aria-label="Đóng" className="text-2xl text-muted hover:text-white" onClick={onClose}>
            ×
          </button>
        </div>
        {children}
      </section>
    </div>
  );
}
