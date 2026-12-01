import { useState } from "react";
import type { ChannelNodeDto, ServerMembership } from "../types/workspace";

interface ChannelSidebarProps {
  server: ServerMembership | null;
  nodes: ChannelNodeDto[];
  loading: boolean;
  error: string | null;
  selectedChannelId: string | null;
  unreadCounts: Record<string, number>;
  onSelectChannel: (channel: ChannelNodeDto) => void;
  onCreateContent: () => void;
  onCreateInvite: () => void;
  onReload: () => void;
}

const channelIcon = (type: ChannelNodeDto["type"]): string => {
  if (type === "ANNOUNCEMENT") return "▤";
  if (type === "READ_ONLY") return "▧";
  return "#";
};

function ChannelRow({
  channel,
  selectedChannelId,
  unreadCount,
  onSelectChannel,
}: {
  channel: ChannelNodeDto;
  selectedChannelId: string | null;
  unreadCount: number;
  onSelectChannel: (channel: ChannelNodeDto) => void;
}) {
  return (
    <button
      aria-pressed={selectedChannelId === channel.id}
      className={`group flex w-full items-center gap-2 rounded-md px-2 py-1.5 text-left text-sm ${
        selectedChannelId === channel.id
          ? "bg-white/10 text-white"
          : unreadCount > 0
            ? "font-bold text-white hover:bg-white/5"
            : "text-muted hover:bg-white/5 hover:text-slate-200"
      }`}
      onClick={() => onSelectChannel(channel)}
    >
      <span className="w-4 text-center text-base">{channelIcon(channel.type)}</span>
      <span className="min-w-0 flex-1 truncate">{channel.name}</span>
      {unreadCount > 0 && (
        <span className="grid h-5 min-w-5 place-items-center rounded-full bg-red-500 px-1 text-[10px] font-bold text-white">
          {unreadCount > 99 ? "99+" : unreadCount}
        </span>
      )}
      {channel.locked && <span aria-label="Kênh bị khóa" className="text-xs text-amber-300">▣</span>}
    </button>
  );
}

export function ChannelSidebar({
  server,
  nodes,
  loading,
  error,
  selectedChannelId,
  unreadCounts,
  onSelectChannel,
  onCreateContent,
  onCreateInvite,
  onReload,
}: ChannelSidebarProps) {
  const [collapsed, setCollapsed] = useState<Set<string>>(new Set());

  const toggleCategory = (categoryId: string) => {
    setCollapsed((state) => {
      const next = new Set(state);
      if (next.has(categoryId)) next.delete(categoryId);
      else next.add(categoryId);
      return next;
    });
  };

  return (
    <aside className="flex w-64 shrink-0 flex-col bg-[#2b2d31]">
      <div className="flex h-14 items-center justify-between border-b border-black/20 px-4 shadow-sm">
        <h1 className="truncate font-bold text-white">{server?.name ?? "Workspace"}</h1>
        {server?.admin && (
          <button aria-label="Tạo category hoặc channel" className="text-xl text-muted hover:text-white" onClick={onCreateContent}>
            +
          </button>
        )}
      </div>
      {server?.admin && (
        <div className="flex gap-2 border-b border-black/20 p-3">
          <button className="secondary-button flex-1 px-2 py-2 text-xs" onClick={onCreateContent}>＋ Tạo</button>
          <button className="secondary-button px-2 py-2 text-xs" onClick={onCreateInvite}>Mã mời</button>
        </div>
      )}
      <div className="flex-1 space-y-3 overflow-y-auto p-3">
        {loading && <p className="px-2 py-3 text-sm text-muted">Đang tải cây kênh...</p>}
        {error && (
          <div className="rounded-lg bg-red-500/10 p-3 text-sm text-red-200">
            <p>{error}</p>
            <button className="mt-2 underline" onClick={onReload}>Thử lại</button>
          </div>
        )}
        {!loading && !error && !server && <p className="px-2 py-3 text-sm text-muted">Tạo hoặc tham gia server để bắt đầu.</p>}
        {!loading && !error && server && nodes.length === 0 && (
          <p className="px-2 py-3 text-sm text-muted">Chưa có kênh nào hiển thị với tài khoản này.</p>
        )}
        {nodes.map((node) =>
          node.type === "CATEGORY" ? (
            <section key={node.id}>
              <button
                aria-expanded={!collapsed.has(node.id)}
                className="mb-1 flex w-full items-center gap-1 px-1 text-[11px] font-bold uppercase tracking-wide text-muted hover:text-slate-200"
                onClick={() => toggleCategory(node.id)}
              >
                <span className="w-3">{collapsed.has(node.id) ? "›" : "⌄"}</span>
                <span className="flex-1 truncate text-left">{node.name}</span>
              </button>
              {!collapsed.has(node.id) && (
                <div className="space-y-0.5">
                  {node.children.map((channel) => (
                    <ChannelRow
                      channel={channel}
                      key={channel.id}
                      onSelectChannel={onSelectChannel}
                      selectedChannelId={selectedChannelId}
                      unreadCount={unreadCounts[channel.id] ?? 0}
                    />
                  ))}
                </div>
              )}
            </section>
          ) : (
            <ChannelRow
              channel={node}
              key={node.id}
              onSelectChannel={onSelectChannel}
              selectedChannelId={selectedChannelId}
              unreadCount={unreadCounts[node.id] ?? 0}
            />
          ),
        )}
      </div>
    </aside>
  );
}
