import type { ServerMembership } from "../types/workspace";
import { PlusIcon } from "./Icons";

interface ServerRailProps {
  servers: ServerMembership[];
  selectedId: string | null;
  dmActive: boolean;
  unreadByServer: Record<string, number>;
  unreadDmTotal: number;
  loading: boolean;
  error: string | null;
  onSelectDm: () => void;
  onSelect: (serverId: string) => void;
  onCreate: () => void;
  onJoin: () => void;
  onReload: () => void;
}

const formatBadge = (count: number): string => (count > 99 ? "99+" : String(count));

const initialsOf = (name: string): string => {
  const words = name.trim().split(/\s+/).filter(Boolean);
  if (words.length === 0) return "?";
  if (words.length === 1) return words[0].slice(0, 2).toUpperCase();
  return `${words[0][0]}${words[1][0]}`.toUpperCase();
};

export function ServerRail({
  servers,
  selectedId,
  dmActive,
  unreadByServer,
  unreadDmTotal,
  loading,
  error,
  onSelectDm,
  onSelect,
  onCreate,
  onJoin,
  onReload,
}: ServerRailProps) {
  return (
    <nav
      aria-label="Servers và Tin nhắn trực tiếp"
      className="flex w-[72px] shrink-0 flex-col items-center gap-2 overflow-y-auto border-r border-white/[0.05] bg-[var(--bg-rail)] py-3"
    >
      {/* Top Discord Direct Messages Button */}
      <div className="group relative flex w-full items-center justify-center">
        <span
          className={`absolute left-0 w-1 rounded-r-full bg-white transition-all duration-150 ${
            dmActive ? "h-10" : unreadDmTotal > 0 ? "h-2 group-hover:h-5" : "h-0 group-hover:h-5"
          }`}
        />
        <div className="relative">
          <button
            aria-label="Tin nhắn trực tiếp"
            className={`grid h-12 w-12 place-items-center transition-all duration-150 ${
              dmActive
                ? "rounded-2xl bg-[var(--accent)] text-white shadow-md shadow-black/30"
                : "rounded-[24px] bg-[var(--bg-elevated)] text-[#dbdee1] hover:rounded-2xl hover:bg-[var(--accent)] hover:text-white"
            }`}
            onClick={onSelectDm}
            title="Tin nhắn trực tiếp (DM)"
            type="button"
          >
            <svg className="h-6 w-6 fill-current" viewBox="0 0 24 24">
              <path d="M20.317 4.37a19.791 19.791 0 0 0-4.885-1.515.074.074 0 0 0-.079.037c-.21.375-.444.864-.608 1.25a18.27 18.27 0 0 0-5.487 0 12.64 12.64 0 0 0-.617-1.25.077.077 0 0 0-.079-.037A19.736 19.736 0 0 0 3.677 4.37a.07.07 0 0 0-.032.027C.533 9.046-.32 13.58.099 18.057a.082.082 0 0 0 .031.057 19.9 19.9 0 0 0 5.993 3.03.078.078 0 0 0 .084-.028c.462-.63.874-1.295 1.226-1.994.021-.041.001-.09-.041-.106a13.107 13.107 0 0 1-1.872-.892.077.077 0 0 1-.008-.128 10.2 10.2 0 0 0 .372-.292.074.074 0 0 1 .077-.01c3.928 1.793 8.18 1.793 12.062 0a.074.074 0 0 1 .078.01c.12.098.246.198.373.292a.077.077 0 0 1-.006.127 12.299 12.299 0 0 1-1.873.892.077.077 0 0 0-.041.107c.36.698.772 1.362 1.225 1.993a.076.076 0 0 0 .084.028 19.839 19.839 0 0 0 6.002-3.03.077.077 0 0 0 .032-.054c.5-5.177-.838-9.674-3.549-13.66a.061.061 0 0 0-.031-.028zM8.02 15.33c-1.183 0-2.157-1.085-2.157-2.419 0-1.333.956-2.419 2.157-2.419 1.21 0 2.176 1.096 2.157 2.42 0 1.333-.956 2.418-2.157 2.418zm7.975 0c-1.183 0-2.157-1.085-2.157-2.419 0-1.333.955-2.419 2.157-2.419 1.21 0 2.176 1.096 2.157 2.42 0 1.333-.946 2.418-2.157 2.418z" />
            </svg>
          </button>
          {unreadDmTotal > 0 && (
            <span className="animate-badge pointer-events-none absolute -bottom-1 -right-1 grid h-[18px] min-w-[18px] place-items-center rounded-full bg-[#f23f43] px-1 text-[10px] font-extrabold leading-none text-white ring-[3px] ring-[var(--bg-rail)]">
              {formatBadge(unreadDmTotal)}
            </span>
          )}
        </div>
      </div>

      <div className="my-0.5 h-[2px] w-8 rounded-full bg-white/[0.08]" />

      {loading && <div className="h-12 w-12 animate-pulse rounded-full bg-[var(--bg-elevated)]" />}
      {error && (
        <button
          className="grid h-12 w-12 place-items-center rounded-full bg-red-500/20 text-sm font-bold text-red-300"
          onClick={onReload}
          title={error}
          type="button"
        >
          !
        </button>
      )}

      {servers.map((server) => {
        const active = !dmActive && server.id === selectedId;
        const unread = unreadByServer[server.id] ?? 0;
        return (
          <div className="group relative flex w-full items-center justify-center" key={server.id}>
            <span
              className={`absolute left-0 w-1 rounded-r-full bg-white transition-all duration-150 ${
                active ? "h-10" : unread > 0 ? "h-2 group-hover:h-5" : "h-0 group-hover:h-5"
              }`}
            />
            <div className="relative">
              <button
                aria-label={server.name}
                className={`grid h-12 w-12 place-items-center text-[13px] font-bold tracking-tight transition-all duration-150 ${
                  active
                    ? "rounded-2xl bg-[var(--accent)] text-white shadow-md shadow-black/30"
                    : "rounded-[24px] bg-[var(--bg-elevated)] text-[#dbdee1] hover:rounded-2xl hover:bg-[var(--accent)] hover:text-white"
                }`}
                onClick={() => onSelect(server.id)}
                title={server.name}
                type="button"
              >
                {initialsOf(server.name)}
              </button>
              {unread > 0 && (
                <span className="animate-badge pointer-events-none absolute -bottom-1 -right-1 grid h-[18px] min-w-[18px] place-items-center rounded-full bg-[#f23f43] px-1 text-[10px] font-extrabold leading-none text-white ring-[3px] ring-[var(--bg-rail)]">
                  {formatBadge(unread)}
                </span>
              )}
            </div>
          </div>
        );
      })}

      <div className="my-0.5 h-[2px] w-8 rounded-full bg-white/[0.08]" />

      <button
        aria-label="Tạo server"
        className="grid h-12 w-12 place-items-center rounded-[24px] bg-[var(--bg-elevated)] text-[#23a55a] transition-all duration-150 hover:rounded-2xl hover:bg-[#23a55a] hover:text-white"
        onClick={onCreate}
        title="Tạo server mới"
        type="button"
      >
        <PlusIcon size={20} />
      </button>
      <button
        aria-label="Tham gia bằng mã mời"
        className="grid h-12 w-12 place-items-center rounded-[24px] bg-[var(--bg-elevated)] text-sm font-bold text-[#23a55a] transition-all duration-150 hover:rounded-2xl hover:bg-[#23a55a] hover:text-white"
        onClick={onJoin}
        title="Tham gia server bằng mã mời 6 ký tự"
        type="button"
      >
        <svg fill="none" height={18} stroke="currentColor" strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} viewBox="0 0 24 24" width={18}>
          <path d="M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4" />
          <polyline points="10 17 15 12 10 7" />
          <line x1="15" x2="3" y1="12" y2="12" />
        </svg>
      </button>
    </nav>
  );
}
