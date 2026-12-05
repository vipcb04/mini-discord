import { useState } from "react";
import { useAuthStore } from "../stores/authStore";
import {
  avatarBgColor,
  STATUS_META,
  useEngagementUiStore,
  type PresenceStatus,
} from "../stores/engagementUiStore";
import { LogOutIcon, SettingsIcon } from "./Icons";

interface UserPanelProps {
  activeChannelId: string | null;
  onOpenProfile: () => void;
  onSignOut: () => void;
}

const SELECTABLE_STATUSES: PresenceStatus[] = ["ONLINE", "IDLE", "DO_NOT_DISTURB", "OFFLINE"];

export function UserPanel({ activeChannelId, onOpenProfile, onSignOut }: UserPanelProps) {
  const user = useAuthStore((s) => s.user);
  const myStatus = useEngagementUiStore((s) => s.myStatus);
  const setMyStatus = useEngagementUiStore((s) => s.setMyStatus);
  const [menuOpen, setMenuOpen] = useState(false);

  const meta = STATUS_META[myStatus];
  const initial = (user?.displayName || "?").slice(0, 1).toUpperCase();

  return (
    <div className="relative mx-2 mb-2 flex h-[54px] shrink-0 items-center justify-between gap-1.5 rounded-xl border border-white/[0.06] bg-[var(--bg-canvas)] px-2 shadow-lg">
      {menuOpen && (
        <div className="animate-modal absolute bottom-14 left-0 z-40 w-56 rounded-xl border border-white/10 bg-[#111214] p-1.5 shadow-2xl">
          <p className="px-2 py-1 text-[10px] font-bold uppercase tracking-wider text-[#949ba4]">
            Trạng thái hoạt động
          </p>
          {SELECTABLE_STATUSES.map((statusKey) => {
            const item = STATUS_META[statusKey];
            const active = myStatus === statusKey;
            return (
              <button
                className={`flex w-full items-start gap-2.5 rounded-lg px-2 py-1.5 text-left transition ${
                  active ? "bg-[var(--accent)] text-white" : "text-slate-200 hover:bg-white/10"
                }`}
                key={statusKey}
                onClick={() => {
                  void setMyStatus(statusKey, activeChannelId);
                  setMenuOpen(false);
                }}
                type="button"
              >
                <span className={`mt-1.5 h-2.5 w-2.5 shrink-0 rounded-full ${item.dotClass}`} />
                <span className="min-w-0 flex-1">
                  <span className="block text-xs font-semibold">{item.label}</span>
                  <span className={`block text-[10px] ${active ? "text-white/80" : "text-[#949ba4]"}`}>
                    {item.desc}
                  </span>
                </span>
              </button>
            );
          })}
        </div>
      )}

      <button
        className="flex min-w-0 flex-1 items-center gap-2 rounded-lg px-1.5 py-1 text-left transition hover:bg-white/[0.06]"
        onClick={() => setMenuOpen((prev) => !prev)}
        title="Bấm để đổi trạng thái (Online / Idle / DND)"
        type="button"
      >
        <div className="relative shrink-0">
          {user?.avatarUrl ? (
            <img
              alt={user.displayName}
              className="h-8 w-8 rounded-full object-cover"
              src={user.avatarUrl}
            />
          ) : (
            <span
              className={`grid h-8 w-8 place-items-center rounded-full text-xs font-bold text-white ${avatarBgColor(
                user?.userId ?? "me",
              )}`}
            >
              {initial}
            </span>
          )}
          <span
            className={`absolute -bottom-0.5 -right-0.5 h-3 w-3 rounded-full border-2 border-[var(--bg-canvas)] ${meta.dotClass}`}
          />
        </div>
        <div className="min-w-0 flex-1">
          <p className="truncate text-[13px] font-semibold leading-tight text-white">
            {user?.displayName ?? "Người dùng"}
          </p>
          <p className="truncate text-[11px] leading-tight text-[#949ba4]">{meta.label}</p>
        </div>
      </button>

      <div className="flex shrink-0 items-center gap-0.5">
        <button
          aria-label="Cài đặt hồ sơ và giao diện"
          className="grid h-8 w-8 place-items-center rounded-lg text-[#b5bac1] transition hover:bg-white/10 hover:text-white"
          onClick={onOpenProfile}
          title="Cài đặt Hồ sơ & Giao diện"
          type="button"
        >
          <SettingsIcon size={16} />
        </button>
        <button
          aria-label="Đăng xuất"
          className="grid h-8 w-8 place-items-center rounded-lg text-[#b5bac1] transition hover:bg-[#f23f43]/15 hover:text-[#f23f43]"
          onClick={onSignOut}
          title="Đăng xuất"
          type="button"
        >
          <LogOutIcon size={15} />
        </button>
      </div>
    </div>
  );
}
