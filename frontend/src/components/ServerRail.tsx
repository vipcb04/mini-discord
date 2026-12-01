import type { ServerMembership } from "../types/workspace";

interface ServerRailProps {
  servers: ServerMembership[];
  mentionCounts: Record<string, number>;
  selectedId: string | null;
  loading: boolean;
  error: string | null;
  onSelect: (id: string) => void;
  onCreate: () => void;
  onJoin: () => void;
  onReload: () => void;
}

export function ServerRail({
  servers,
  mentionCounts,
  selectedId,
  loading,
  error,
  onSelect,
  onCreate,
  onJoin,
  onReload,
}: ServerRailProps) {
  return (
    <aside className="flex w-[76px] shrink-0 flex-col items-center gap-3 bg-rail py-4">
      <div className="mb-1 grid h-12 w-12 place-items-center rounded-2xl bg-accent text-lg font-black text-white">
        M
      </div>
      <div className="h-px w-9 bg-white/10" />
      {loading && <span className="text-xs text-muted">...</span>}
      {error && (
        <button
          aria-label="Tải lại server"
          className="grid h-11 w-11 place-items-center rounded-2xl bg-red-500/20 text-xs text-red-200"
          onClick={onReload}
          title={error}
        >
          !
        </button>
      )}
      <nav aria-label="Server" className="flex flex-col items-center gap-2">
        {servers.map((server) => {
          const mentionCount = mentionCounts[server.id] ?? 0;
          return (
            <button
              aria-label={mentionCount > 0 ? `${server.name}, ${mentionCount} mentions` : server.name}
              aria-pressed={selectedId === server.id}
              className={`relative grid h-12 w-12 place-items-center rounded-2xl text-sm font-bold transition-all ${
                selectedId === server.id
                  ? "rounded-xl bg-accent text-white"
                  : "bg-panel text-slate-200 hover:rounded-xl hover:bg-accent"
              }`}
              key={server.id}
              onClick={() => onSelect(server.id)}
              title={`${server.name}${server.admin ? " · ADMIN" : ""}${mentionCount > 0 ? ` · ${mentionCount} mention chưa đọc` : ""}`}
            >
              {server.name.slice(0, 2).toUpperCase()}
              {mentionCount > 0 && (
                <span className="absolute -bottom-1 -right-2 grid h-5 min-w-5 place-items-center rounded-full border-2 border-rail bg-red-500 px-1 text-[10px] font-bold text-white">
                  {mentionCount > 99 ? "99+" : mentionCount}
                </span>
              )}
              {server.admin && <span className="absolute -bottom-1 -left-1 h-3 w-3 rounded-full border-2 border-rail bg-emerald-400" />}
            </button>
          );
        })}
      </nav>
      <div className="mt-auto flex flex-col gap-2">
        <button aria-label="Tạo server" className="rail-action text-emerald-400" onClick={onCreate} title="Tạo server">
          +
        </button>
        <button aria-label="Tham gia server" className="rail-action text-emerald-400" onClick={onJoin} title="Tham gia bằng mã">
          ↓
        </button>
      </div>
    </aside>
  );
}
