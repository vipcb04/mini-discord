import { useEffect, useMemo, useState } from "react";
import { useAuthStore } from "../stores/authStore";
import { avatarBgColor, useEngagementUiStore } from "../stores/engagementUiStore";
import type { ChannelNodeDto, ServerMembership } from "../types/workspace";
import { HashIcon, SearchIcon } from "./Icons";

interface QuickSwitcherProps {
  servers: ServerMembership[];
  channels: ChannelNodeDto[];
  onSelectServer: (serverId: string) => void;
  onSelectChannel: (channelId: string) => void;
  onStartDm: (userId: string) => void;
  onClose: () => void;
}

interface SwitcherItem {
  key: string;
  kind: "channel" | "server" | "user";
  title: string;
  subtitle: string;
  badge?: string;
  userId?: string;
  avatarUrl?: string | null;
  action: () => void;
}

function flattenChannels(nodes: ChannelNodeDto[], parentName?: string): { node: ChannelNodeDto; category?: string }[] {
  const result: { node: ChannelNodeDto; category?: string }[] = [];
  for (const n of nodes) {
    if (n.type === "CATEGORY") {
      result.push(...flattenChannels(n.children, n.name));
    } else {
      result.push({ node: n, category: parentName });
    }
  }
  return result;
}

export function QuickSwitcher({
  servers,
  channels,
  onSelectServer,
  onSelectChannel,
  onStartDm,
  onClose,
}: QuickSwitcherProps) {
  const me = useAuthStore((s) => s.user);
  const directory = useEngagementUiStore((s) => s.directory);
  const [query, setQuery] = useState("");
  const [activeIndex, setActiveIndex] = useState(0);

  const items = useMemo<SwitcherItem[]>(() => {
    const q = query.trim().toLowerCase();
    const list: SwitcherItem[] = [];

    for (const { node, category } of flattenChannels(channels)) {
      if (!q || node.name.toLowerCase().includes(q) || (category && category.toLowerCase().includes(q))) {
        list.push({
          key: `ch-${node.id}`,
          kind: "channel",
          title: node.name,
          subtitle: category ? `Kênh · ${category}` : "Kênh trong server hiện tại",
          action: () => onSelectChannel(node.id),
        });
      }
    }

    for (const srv of servers) {
      if (!q || srv.name.toLowerCase().includes(q)) {
        list.push({
          key: `srv-${srv.id}`,
          kind: "server",
          title: srv.name,
          subtitle: srv.admin ? "Server · Quản trị viên" : "Server",
          badge: srv.name.slice(0, 2).toUpperCase(),
          action: () => onSelectServer(srv.id),
        });
      }
    }

    for (const u of directory) {
      if (u.userId === me?.userId) continue;
      if (!q || u.displayName.toLowerCase().includes(q)) {
        list.push({
          key: `dm-${u.userId}`,
          kind: "user",
          title: u.displayName,
          subtitle: "Nhắn tin trực tiếp (DM)",
          userId: u.userId,
          avatarUrl: u.avatarUrl,
          action: () => onStartDm(u.userId),
        });
      }
    }

    return list.slice(0, 12);
  }, [query, channels, servers, directory, me?.userId, onSelectChannel, onSelectServer, onStartDm]);

  useEffect(() => {
    setActiveIndex(0);
  }, [query]);

  const handleKeyDown = (e: React.KeyboardEvent<HTMLInputElement>) => {
    if (e.key === "Escape") {
      e.preventDefault();
      onClose();
    } else if (e.key === "ArrowDown") {
      e.preventDefault();
      setActiveIndex((prev) => (items.length === 0 ? 0 : (prev + 1) % items.length));
    } else if (e.key === "ArrowUp") {
      e.preventDefault();
      setActiveIndex((prev) => (items.length === 0 ? 0 : (prev - 1 + items.length) % items.length));
    } else if (e.key === "Enter" && items[activeIndex]) {
      e.preventDefault();
      items[activeIndex].action();
      onClose();
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-start justify-center bg-black/70 px-4 pt-[14vh] backdrop-blur-[2px]"
      onClick={onClose}
    >
      <div
        className="animate-modal w-full max-w-lg overflow-hidden rounded-xl border border-white/10 bg-[var(--bg-elevated)] shadow-2xl"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center gap-3 border-b border-white/[0.06] bg-[var(--bg-rail)] px-4 py-3.5">
          <SearchIcon className="shrink-0 text-[#949ba4]" size={18} />
          <input
            autoFocus
            className="min-w-0 flex-1 bg-transparent text-base text-white placeholder-[#72767d] outline-none"
            onChange={(e) => setQuery(e.target.value)}
            onKeyDown={handleKeyDown}
            placeholder="Bạn muốn đi đâu? Nhập tên kênh, server hoặc người dùng..."
            value={query}
          />
          <kbd className="rounded border border-white/10 bg-white/5 px-1.5 py-0.5 font-mono text-[10px] text-[#949ba4]">
            ESC
          </kbd>
        </div>

        <div className="max-h-80 overflow-y-auto p-2">
          {items.length === 0 ? (
            <p className="py-10 text-center text-sm text-[#949ba4]">Không tìm thấy kết quả phù hợp.</p>
          ) : (
            items.map((item, idx) => (
              <button
                className={`flex w-full items-center gap-3 rounded-lg px-3 py-2 text-left transition ${
                  idx === activeIndex ? "bg-[var(--bg-hover)] text-white" : "text-[#dbdee1] hover:bg-white/[0.04]"
                }`}
                key={item.key}
                onClick={() => {
                  item.action();
                  onClose();
                }}
                onMouseEnter={() => setActiveIndex(idx)}
                type="button"
              >
                {item.kind === "channel" ? (
                  <span className="grid h-8 w-8 shrink-0 place-items-center rounded-lg bg-white/[0.06] text-[#949ba4]">
                    <HashIcon size={16} />
                  </span>
                ) : item.kind === "server" ? (
                  <span className="grid h-8 w-8 shrink-0 place-items-center rounded-xl bg-[var(--accent)] text-xs font-bold text-white">
                    {item.badge}
                  </span>
                ) : item.avatarUrl ? (
                  <img alt={item.title} className="h-8 w-8 shrink-0 rounded-full object-cover" src={item.avatarUrl} />
                ) : (
                  <span
                    className={`grid h-8 w-8 shrink-0 place-items-center rounded-full text-xs font-bold text-white ${avatarBgColor(
                      item.userId ?? "0",
                    )}`}
                  >
                    {item.title.slice(0, 1).toUpperCase()}
                  </span>
                )}
                <div className="min-w-0 flex-1">
                  <p className="truncate text-sm font-semibold">{item.title}</p>
                  <p className="truncate text-[11px] text-[#949ba4]">{item.subtitle}</p>
                </div>
                {idx === activeIndex && (
                  <span className="text-[10px] font-medium text-[#949ba4]">Enter ↵</span>
                )}
              </button>
            ))
          )}
        </div>

        <div className="flex items-center justify-between border-t border-white/[0.06] bg-[var(--bg-rail)] px-4 py-2 text-[11px] text-[#949ba4]">
          <span>Mẹo: Dùng phím ↑ ↓ và Enter để chuyển nhanh</span>
          <span className="font-mono text-[10px] text-[#72767d]">Ctrl + K</span>
        </div>
      </div>
    </div>
  );
}
