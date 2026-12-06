import { useState, type ReactNode } from "react";
import { avatarBgColor } from "../stores/engagementUiStore";
import { useVoiceStore } from "../stores/voiceStore";
import type { ChannelNodeDto, ServerMembership } from "../types/workspace";
import { ContextMenu, type ContextMenuItem } from "./ContextMenu";
import {
  HashIcon,
  LockIcon,
  MegaphoneIcon,
  MicOffIcon,
  PlusIcon,
  ScrollTextIcon,
  SettingsIcon,
  UserPlusIcon,
  VolumeIcon,
} from "./Icons";

interface ChannelSidebarProps {
  server: ServerMembership | null;
  nodes: ChannelNodeDto[];
  loading: boolean;
  error: string | null;
  selectedChannelId: string | null;
  unreadMentions: Record<string, number>;
  unreadChannels: Record<string, number>;
  onSelectChannel: (channel: ChannelNodeDto) => void;
  onCreateContent: (initialCategoryId?: string) => void;
  onEditCategory?: (category: ChannelNodeDto) => void;
  onEditChannel?: (channel: ChannelNodeDto) => void;
  onOpenChannelPermissions?: (channel: ChannelNodeDto) => void;
  onCreateInvite: () => void;
  onOpenAuditLog?: () => void;
  onReload: () => void;
  footer?: ReactNode;
}

function ChannelTypeGlyph({ type, voiceConnected }: { type: ChannelNodeDto["type"]; voiceConnected?: boolean }) {
  if (type === "VOICE") {
    return (
      <VolumeIcon
        className={`shrink-0 ${voiceConnected ? "text-[#23a55a]" : "opacity-75"}`}
        size={16}
      />
    );
  }
  if (type === "ANNOUNCEMENT") return <MegaphoneIcon className="shrink-0 opacity-75" size={16} />;
  if (type === "READ_ONLY") return <LockIcon className="shrink-0 opacity-75" size={14} />;
  return <HashIcon className="shrink-0 opacity-70" size={17} />;
}

function ChannelRow({
  channel,
  selectedChannelId,
  unreadCount,
  isAdmin,
  onSelectChannel,
  onEditChannel,
  onContextMenu,
}: {
  channel: ChannelNodeDto;
  selectedChannelId: string | null;
  unreadCount: number;
  isAdmin: boolean;
  onSelectChannel: (channel: ChannelNodeDto) => void;
  onEditChannel?: (channel: ChannelNodeDto) => void;
  onContextMenu: (e: React.MouseEvent, channel: ChannelNodeDto) => void;
}) {
  const isSelected = selectedChannelId === channel.id;
  const activeVoiceChannelId = useVoiceStore((s) => s.activeChannelId);
  const voiceParticipants = useVoiceStore((s) => s.participants);
  const speakingByUserId = useVoiceStore((s) => s.speakingByUserId);
  const isVoiceConnectedHere = channel.type === "VOICE" && activeVoiceChannelId === channel.id;

  return (
    <div className="relative">
      {!isSelected && unreadCount > 0 && (
        <span
          aria-hidden="true"
          className="pointer-events-none absolute -left-2 top-1/2 h-2 w-1 -translate-y-1/2 rounded-r-full bg-white"
        />
      )}
      <div
        className={`group flex w-full items-center gap-1 rounded-md px-2 py-1.5 text-[14.5px] transition ${
          isSelected
            ? "bg-[var(--bg-hover)] font-medium text-white"
            : unreadCount > 0
              ? "font-semibold text-white hover:bg-white/[0.06]"
              : "text-[#949ba4] hover:bg-white/[0.05] hover:text-[#dbdee1]"
        }`}
        onContextMenu={(e) => onContextMenu(e, channel)}
      >
        <button
          aria-pressed={isSelected}
          className="flex min-w-0 flex-1 items-center gap-2 text-left"
          onClick={() => onSelectChannel(channel)}
          type="button"
        >
          <ChannelTypeGlyph type={channel.type} voiceConnected={isVoiceConnectedHere} />
          <span className={`min-w-0 flex-1 truncate ${unreadCount > 0 && !isSelected ? "font-semibold text-white" : ""}`}>
            {channel.name}
          </span>
          {!isSelected && unreadCount > 0 && (
            <span className="animate-badge grid h-[18px] min-w-[18px] place-items-center rounded-full bg-[#f23f43] px-1.5 text-[10px] font-extrabold leading-none text-white">
              {unreadCount > 99 ? "99+" : unreadCount}
            </span>
          )}
          {channel.locked && (
            <span aria-label="Kênh bị khóa" className="text-amber-300" title="Kênh giới hạn quyền">
              <LockIcon size={13} />
            </span>
          )}
        </button>
        {isAdmin && onEditChannel && (
          <button
            aria-label={`Chỉnh sửa kênh ${channel.name}`}
            className="hidden h-5 w-5 shrink-0 place-items-center rounded text-[#949ba4] hover:bg-white/10 hover:text-white group-hover:grid"
            onClick={(e) => {
              e.stopPropagation();
              onEditChannel(channel);
            }}
            title="Chỉnh sửa / Xóa kênh"
            type="button"
          >
            <SettingsIcon size={13} />
          </button>
        )}
      </div>

      {isVoiceConnectedHere && voiceParticipants.length > 0 && (
        <div className="ml-6 mt-1 space-y-1 pb-1">
          {voiceParticipants.map((p) => {
            const speaking = !!speakingByUserId[p.userId];
            return (
              <div className="flex items-center gap-2 px-1.5 py-0.5 text-xs text-[#b5bac1]" key={p.userId}>
                <span
                  className={`grid h-5 w-5 shrink-0 place-items-center rounded-full text-[10px] font-bold text-white ${avatarBgColor(
                    p.userId,
                  )} ${speaking ? "ring-2 ring-[#23a55a]" : ""}`}
                >
                  {p.displayName.slice(0, 1).toUpperCase()}
                </span>
                <span className={`min-w-0 flex-1 truncate ${speaking ? "font-semibold text-white" : ""}`}>
                  {p.displayName}
                </span>
                {p.muted && <MicOffIcon className="shrink-0 text-[#f23f43]" size={11} />}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}

export function ChannelSidebar({
  server,
  nodes,
  loading,
  error,
  selectedChannelId,
  unreadMentions,
  unreadChannels,
  onSelectChannel,
  onCreateContent,
  onEditCategory,
  onEditChannel,
  onOpenChannelPermissions,
  onCreateInvite,
  onOpenAuditLog,
  onReload,
  footer,
}: ChannelSidebarProps) {
  const [collapsed, setCollapsed] = useState<Set<string>>(new Set());
  const [ctxMenu, setCtxMenu] = useState<{ x: number; y: number; items: ContextMenuItem[] } | null>(null);

  const toggleCategory = (categoryId: string) => {
    setCollapsed((state) => {
      const next = new Set(state);
      if (next.has(categoryId)) next.delete(categoryId);
      else next.add(categoryId);
      return next;
    });
  };

  const openChannelContextMenu = (e: React.MouseEvent, channel: ChannelNodeDto) => {
    e.preventDefault();
    const items: ContextMenuItem[] = [];
    if (server?.admin && onEditChannel) {
      items.push({ label: "Chỉnh sửa kênh", onClick: () => onEditChannel(channel) });
    }
    if (server?.admin && onOpenChannelPermissions) {
      items.push({ label: "Cấu hình quyền kênh", onClick: () => onOpenChannelPermissions(channel) });
    }
    items.push({
      label: "Sao chép ID kênh",
      dividerBefore: items.length > 0,
      onClick: () => void navigator.clipboard.writeText(channel.id),
    });
    setCtxMenu({ x: e.clientX, y: e.clientY, items });
  };

  const openCategoryContextMenu = (e: React.MouseEvent, category: ChannelNodeDto) => {
    e.preventDefault();
    const items: ContextMenuItem[] = [];
    if (server?.admin) {
      items.push({ label: "Tạo kênh trong mục này", onClick: () => onCreateContent(category.id) });
      if (onEditCategory) {
        items.push({ label: "Đổi tên / Xóa Category", onClick: () => onEditCategory(category) });
      }
    }
    items.push({
      label: "Sao chép ID Category",
      dividerBefore: items.length > 0,
      onClick: () => void navigator.clipboard.writeText(category.id),
    });
    setCtxMenu({ x: e.clientX, y: e.clientY, items });
  };

  return (
    <aside className="flex w-60 shrink-0 flex-col border-r border-white/[0.05] bg-[var(--bg-sidebar)]">
      <div className="flex h-12 shrink-0 items-center justify-between border-b border-white/[0.05] px-4">
        <h1 className="truncate text-[15px] font-bold tracking-tight text-white">
          {server?.name ?? "Mini Discord"}
        </h1>
        {server?.admin && (
          <div className="flex items-center gap-0.5">
            {onOpenAuditLog && (
              <button
                aria-label="Nhật ký kiểm toán Server"
                className="grid h-7 w-7 place-items-center rounded-md text-[#949ba4] transition hover:bg-white/10 hover:text-white"
                onClick={onOpenAuditLog}
                title="Nhật ký kiểm toán (Audit Log)"
                type="button"
              >
                <ScrollTextIcon size={15} />
              </button>
            )}
            <button
              aria-label="Mời thành viên"
              className="grid h-7 w-7 place-items-center rounded-md text-[#949ba4] transition hover:bg-white/10 hover:text-white"
              onClick={onCreateInvite}
              title="Tạo mã mời 6 ký tự"
              type="button"
            >
              <UserPlusIcon size={15} />
            </button>
            <button
              aria-label="Tạo category hoặc channel"
              className="grid h-7 w-7 place-items-center rounded-md text-[#949ba4] transition hover:bg-white/10 hover:text-white"
              onClick={() => onCreateContent()}
              title="Tạo Category / Channel"
              type="button"
            >
              <PlusIcon size={16} />
            </button>
          </div>
        )}
      </div>

      <div className="flex-1 space-y-4 overflow-y-auto px-2 py-3">
        {loading && <p className="px-2 py-3 text-xs text-[#949ba4]">Đang tải cây kênh...</p>}
        {error && (
          <div className="rounded-lg bg-red-500/10 p-3 text-xs text-red-200">
            <p>{error}</p>
            <button className="mt-2 underline" onClick={onReload} type="button">
              Thử lại
            </button>
          </div>
        )}
        {!loading && !error && !server && (
          <p className="px-2 py-3 text-xs text-[#949ba4]">Tạo hoặc tham gia server ở thanh bên trái.</p>
        )}
        {!loading && !error && server && nodes.length === 0 && (
          <p className="px-2 py-3 text-xs text-[#949ba4]">Chưa có kênh nào hiển thị.</p>
        )}
        {nodes.map((node) =>
          node.type === "CATEGORY" ? (
            <section key={node.id}>
              <div
                className="group/cat mb-1 flex items-center gap-1 px-1"
                onContextMenu={(e) => openCategoryContextMenu(e, node)}
              >
                <button
                  aria-expanded={!collapsed.has(node.id)}
                  className="flex min-w-0 flex-1 items-center gap-1 text-[11px] font-bold uppercase tracking-wider text-[#949ba4] hover:text-[#dbdee1]"
                  onClick={() => toggleCategory(node.id)}
                  type="button"
                >
                  <span className="w-3 text-[10px]">{collapsed.has(node.id) ? "▸" : "▾"}</span>
                  <span className="flex-1 truncate text-left">{node.name}</span>
                </button>
                {server?.admin && (
                  <div className="flex shrink-0 items-center gap-0.5">
                    {onEditCategory && (
                      <button
                        aria-label={`Chỉnh sửa category ${node.name}`}
                        className="hidden h-5 w-5 place-items-center rounded text-[#949ba4] hover:bg-white/10 hover:text-white group-hover/cat:grid"
                        onClick={() => onEditCategory(node)}
                        title={`Chỉnh sửa / Xóa ${node.name}`}
                        type="button"
                      >
                        <SettingsIcon size={12} />
                      </button>
                    )}
                    <button
                      aria-label={`Tạo kênh trong ${node.name}`}
                      className="grid h-5 w-5 place-items-center rounded text-[#949ba4] hover:bg-white/10 hover:text-white"
                      onClick={() => onCreateContent(node.id)}
                      title={`Tạo kênh trong ${node.name}`}
                      type="button"
                    >
                      <PlusIcon size={13} />
                    </button>
                  </div>
                )}
              </div>
              {!collapsed.has(node.id) && (
                <div className="space-y-0.5">
                  {node.children.length === 0 ? (
                    <p className="px-3 py-1 text-[11px] italic text-[#72767d]">Chưa có kênh — bấm + để tạo</p>
                  ) : (
                    node.children.map((channel) => (
                      <ChannelRow
                        channel={channel}
                        isAdmin={!!server?.admin}
                        key={channel.id}
                        onContextMenu={openChannelContextMenu}
                        onEditChannel={onEditChannel}
                        onSelectChannel={onSelectChannel}
                        selectedChannelId={selectedChannelId}
                        unreadCount={(unreadChannels[channel.id] ?? 0) + (unreadMentions[channel.id] ?? 0)}
                      />
                    ))
                  )}
                </div>
              )}
            </section>
          ) : (
            <ChannelRow
              channel={node}
              isAdmin={!!server?.admin}
              key={node.id}
              onContextMenu={openChannelContextMenu}
              onEditChannel={onEditChannel}
              onSelectChannel={onSelectChannel}
              selectedChannelId={selectedChannelId}
              unreadCount={(unreadChannels[node.id] ?? 0) + (unreadMentions[node.id] ?? 0)}
            />
          ),
        )}
      </div>

      {footer}

      {ctxMenu && (
        <ContextMenu
          items={ctxMenu.items}
          onClose={() => setCtxMenu(null)}
          x={ctxMenu.x}
          y={ctxMenu.y}
        />
      )}
    </aside>
  );
}
