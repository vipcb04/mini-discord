import { useState, type ReactNode } from "react";
import { useAuthStore } from "../stores/authStore";
import {
  avatarBgColor,
  STATUS_META,
  useEngagementUiStore,
  type DmConversationDto,
} from "../stores/engagementUiStore";

interface DmSidebarProps {
  selectedDmChannelId: string | null;
  unreadDms: Record<string, number>;
  onSelectDm: (dm: DmConversationDto) => void;
  onStartDmWithUser: (targetUserId: string) => Promise<void>;
  footer?: ReactNode;
}

export function DmSidebar({
  selectedDmChannelId,
  unreadDms,
  onSelectDm,
  onStartDmWithUser,
  footer,
}: DmSidebarProps) {
  const me = useAuthStore((s) => s.user);
  const dms = useEngagementUiStore((s) => s.dms);
  const directory = useEngagementUiStore((s) => s.directory);
  const directoryById = useEngagementUiStore((s) => s.directoryById);
  const presenceByUserId = useEngagementUiStore((s) => s.presenceByUserId);

  const [pickerOpen, setPickerOpen] = useState(false);
  const [filter, setFilter] = useState("");

  const candidates = directory.filter(
    (u) =>
      u.userId !== me?.userId &&
      (u.displayName.toLowerCase().includes(filter.toLowerCase()) || u.userId.includes(filter)),
  );

  return (
    <aside className="flex w-60 shrink-0 flex-col border-r border-white/[0.05] bg-[var(--bg-sidebar)]">
      {/* Top DM Search Bar matching Discord Screenshot 1 */}
      <div className="flex h-12 shrink-0 items-center border-b border-white/[0.05] px-2.5">
        <button
          className="w-full rounded-md bg-[#1e1f22] px-2.5 py-1.5 text-left text-xs text-[#949ba4] transition hover:bg-[#26262a] hover:text-[#dbdee1]"
          onClick={() => setPickerOpen((o) => !o)}
          type="button"
        >
          Tìm hoặc bắt đầu cuộc trò chuyện
        </button>
      </div>

      {/* Quick User Picker Popover */}
      {pickerOpen && (
        <div className="mx-2 mt-2 rounded-lg border border-white/10 bg-[#1a1a1e] p-2 shadow-xl">
          <input
            autoFocus
            className="field mb-2 py-1 text-xs"
            onChange={(e) => setFilter(e.target.value)}
            placeholder="Nhập tên người muốn nhắn..."
            value={filter}
          />
          <div className="max-h-40 space-y-0.5 overflow-y-auto">
            {candidates.length === 0 ? (
              <p className="py-2 text-center text-[11px] text-[#949ba4]">Không có người dùng nào khác.</p>
            ) : (
              candidates.map((u) => (
                <button
                  className="flex w-full items-center gap-2 rounded px-2 py-1.5 text-left text-xs text-[#dbdee1] hover:bg-[#2b2d31]"
                  key={u.userId}
                  onClick={() => {
                    void onStartDmWithUser(u.userId);
                    setPickerOpen(false);
                    setFilter("");
                  }}
                  type="button"
                >
                  <span
                    className={`grid h-6 w-6 shrink-0 place-items-center rounded-full text-[10px] font-bold text-white ${avatarBgColor(
                      u.userId,
                    )}`}
                  >
                    {u.displayName.slice(0, 1).toUpperCase()}
                  </span>
                  <span className="truncate font-medium">{u.displayName}</span>
                </button>
              ))
            )}
          </div>
        </div>
      )}

      {/* DM List */}
      <div className="flex-1 overflow-y-auto px-2 py-3">
        <div className="mb-2 flex items-center justify-between px-2">
          <span className="text-[11px] font-bold uppercase tracking-wider text-[#949ba4]">
            Tin nhắn trực tiếp
          </span>
          <button
            className="text-base leading-none text-[#949ba4] hover:text-white"
            onClick={() => setPickerOpen((o) => !o)}
            title="Bắt đầu cuộc trò chuyện riêng mới"
            type="button"
          >
            +
          </button>
        </div>

        {dms.length === 0 ? (
          <p className="px-2 py-4 text-xs text-[#949ba4]">
            Chưa có cuộc trò chuyện nào. Bấm dấu <strong>+</strong> ở trên để nhắn riêng với thành viên khác!
          </p>
        ) : (
          <div className="space-y-0.5">
            {dms.map((dm) => {
              const peer = directoryById[dm.peerUserId];
              const peerName = peer?.displayName ?? `User #${dm.peerUserId}`;
              const status = presenceByUserId[dm.peerUserId] ?? "OFFLINE";
              const meta = STATUS_META[status];
              const active = selectedDmChannelId === dm.channelId;
              const unread = unreadDms[dm.channelId] ?? 0;

              return (
                <div className="relative" key={dm.channelId}>
                  {!active && unread > 0 && (
                    <span
                      aria-hidden="true"
                      className="pointer-events-none absolute -left-2 top-1/2 h-2 w-1 -translate-y-1/2 rounded-r-full bg-white"
                    />
                  )}
                  <button
                    className={`flex w-full items-center gap-2.5 rounded-md px-2 py-1.5 text-left transition ${
                      active
                        ? "bg-[var(--bg-hover)] font-semibold text-white"
                        : unread > 0
                          ? "font-semibold text-white hover:bg-white/[0.06]"
                          : "text-[#949ba4] hover:bg-white/[0.05] hover:text-[#dbdee1]"
                    }`}
                    onClick={() => onSelectDm(dm)}
                    type="button"
                  >
                    <div className="relative shrink-0">
                      {peer?.avatarUrl ? (
                        <img
                          alt={peerName}
                          className="h-8 w-8 rounded-full object-cover"
                          src={peer.avatarUrl}
                        />
                      ) : (
                        <span
                          className={`grid h-8 w-8 place-items-center rounded-full text-xs font-bold text-white ${avatarBgColor(
                            dm.peerUserId,
                          )}`}
                        >
                          {peerName.slice(0, 1).toUpperCase()}
                        </span>
                      )}
                      <span
                        className={`absolute -bottom-0.5 -right-0.5 h-3 w-3 rounded-full border-2 border-[var(--bg-sidebar)] ${meta.dotClass}`}
                      />
                    </div>
                    <div className="min-w-0 flex-1">
                      <p className="truncate text-sm">{peerName}</p>
                      <p className="truncate text-[10px] text-[#80848e]">{meta.label}</p>
                    </div>
                    {!active && unread > 0 && (
                      <span className="animate-badge grid h-[18px] min-w-[18px] shrink-0 place-items-center rounded-full bg-[#f23f43] px-1.5 text-[10px] font-extrabold leading-none text-white">
                        {unread > 99 ? "99+" : unread}
                      </span>
                    )}
                  </button>
                </div>
              );
            })}
          </div>
        )}
      </div>

      {footer}
    </aside>
  );
}
