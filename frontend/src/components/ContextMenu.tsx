import { useEffect, useRef } from "react";

export interface ContextMenuItem {
  label: string;
  danger?: boolean;
  dividerBefore?: boolean;
  onClick: () => void;
}

interface ContextMenuProps {
  x: number;
  y: number;
  items: ContextMenuItem[];
  onClose: () => void;
}

export function ContextMenu({ x, y, items, onClose }: ContextMenuProps) {
  const menuRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") onClose();
    };
    const onMouseDown = (e: MouseEvent) => {
      if (menuRef.current && !menuRef.current.contains(e.target as Node)) {
        onClose();
      }
    };
    window.addEventListener("keydown", onKeyDown);
    window.addEventListener("mousedown", onMouseDown);
    return () => {
      window.removeEventListener("keydown", onKeyDown);
      window.removeEventListener("mousedown", onMouseDown);
    };
  }, [onClose]);

  const safeX = Math.min(x, window.innerWidth - 210);
  const safeY = Math.min(y, window.innerHeight - items.length * 36 - 24);

  return (
    <div
      className="animate-modal fixed z-[100] min-w-[196px] rounded-lg border border-white/10 bg-[#111214] p-1.5 shadow-2xl"
      ref={menuRef}
      style={{ left: Math.max(8, safeX), top: Math.max(8, safeY) }}
    >
      {items.map((item, idx) => (
        <div key={`${item.label}-${idx}`}>
          {item.dividerBefore && <div className="my-1 h-px bg-white/[0.08]" />}
          <button
            className={`flex w-full items-center justify-between rounded-md px-2.5 py-1.5 text-left text-[13px] font-medium transition ${
              item.danger
                ? "text-[#f23f43] hover:bg-[#f23f43] hover:text-white"
                : "text-[#dbdee1] hover:bg-[#5865f2] hover:text-white"
            }`}
            onClick={() => {
              item.onClick();
              onClose();
            }}
            type="button"
          >
            <span>{item.label}</span>
          </button>
        </div>
      ))}
    </div>
  );
}
