import { useEffect, useMemo, useState } from "react";
import { errorMessage, http } from "../lib/api/http";
import { useAuthStore } from "../stores/authStore";
import { useChannelTreeStore } from "../stores/channelTreeStore";
import {
  avatarBgColor,
  roleTextColor,
  STATUS_META,
  useEngagementUiStore,
  type PresenceStatus,
  type ServerMemberProfile,
} from "../stores/engagementUiStore";
import { useMessageStore } from "../stores/messageStore";
import type { ApiEnvelope, ChatMessageDto } from "../types/messaging";
import type { ServerRole } from "../types/workspace";
import { ContextMenu, type ContextMenuItem } from "./ContextMenu";
import { ChatIcon, ShieldIcon } from "./Icons";

export type RightPanelMode = "members" | "dm-profile" | "pinned" | "search" | "inbox" | null;

interface SearchResult {
  messageId: string;
  channelId: string;
  senderId: string;
  content: string;
  createdAt: string;
  hasAttachments: boolean;
}

interface EngagementPanelProps {
  channelId: string;
  serverId?: string | null;
  isServerAdmin?: boolean;
  mode: Exclude<RightPanelMode, null>;
  dmPeerUserId?: string | null;
  initialSearchQuery: string;
  onStartDm: (targetUserId: string) => void;
  onCloseDrawer: () => void;
}

function MemberRow({
  member,
  status,
  isMe,
  canManageRoles,
  roles,
  roleMenuOpen,
  updatingRoleId,
  onToggleRoleMenu,
  onToggleRole,
  onStartDm,
}: {
  member: ServerMemberProfile;
  status: PresenceStatus;
  isMe: boolean;
  canManageRoles: boolean;
  roles: ServerRole[];
  roleMenuOpen: boolean;
  updatingRoleId: string | null;
  onToggleRoleMenu: () => void;
  onToggleRole: (roleId: string, currentlyHas: boolean) => void;
  onStartDm: (targetUserId: string) => void;
}) {
  const [ctxMenu, setCtxMenu] = useState<{ x: number; y: number } | null>(null);
  const meta = STATUS_META[status];
  const isOffline = status === "OFFLINE";
  const initial = member.displayName.slice(0, 1).toUpperCase();
  const assignedIds = new Set(member.roleIds ?? []);

  const memberContextItems: ContextMenuItem[] = [
    ...(!isMe ? [{ label: `Nhắn tin riêng cho ${member.displayName}`, onClick: () => onStartDm(member.userId) }] : []),
    ...(canManageRoles && !member.owner
      ? [{ label: "Phân quyền Role", onClick: () => onToggleRoleMenu() }]
      : []),
    {
      label: "Sao chép User ID",
      dividerBefore: !isMe || (canManageRoles && !member.owner),
      onClick: () => void navigator.clipboard.writeText(member.userId),
    },
  ];

  return (
    <div
      className="relative"
      onContextMenu={(e) => {
        e.preventDefault();
        setCtxMenu({ x: e.clientX, y: e.clientY });
      }}
    >
      <div
        className={`group flex items-center gap-2.5 rounded-md px-2 py-1.5 transition hover:bg-white/[0.05] ${
          isOffline ? "opacity-45 hover:opacity-85" : ""
        }`}
      >
        <div className="relative shrink-0">
          {member.avatarUrl ? (
            <img
              alt={member.displayName}
              className="h-8 w-8 rounded-full object-cover"
              src={member.avatarUrl}
            />
          ) : (
            <span
              className={`grid h-8 w-8 place-items-center rounded-full text-xs font-bold text-white ${avatarBgColor(
                member.userId,
              )}`}
            >
              {initial}
            </span>
          )}
          <span
            className={`absolute -bottom-0.5 -right-0.5 h-3 w-3 rounded-full border-2 border-[#121214] ${meta.dotClass}`}
            title={meta.label}
          />
        </div>
        <div className="min-w-0 flex-1">
          <div className="flex items-center gap-1.5">
            <span className={`truncate text-sm font-medium ${roleTextColor(member.roleName)}`}>
              {member.displayName}
            </span>
            {member.roleName !== "Member" && (
              <span className="rounded bg-[#5865f2]/25 px-1 py-0.5 text-[9px] font-bold uppercase text-[#c9cdfb]">
                {member.roleName}
              </span>
            )}
          </div>
          {!isOffline && status !== "ONLINE" && (
            <p className="truncate text-[11px] text-[#949ba4]">{meta.label}</p>
          )}
        </div>
        <div className="flex shrink-0 items-center gap-1">
          {canManageRoles && !member.owner && (
            <button
              className={`grid h-6 w-6 place-items-center rounded transition ${
                roleMenuOpen
                  ? "bg-[var(--accent)] text-white"
                  : "hidden bg-[var(--bg-hover)] text-[#dbdee1] hover:bg-[var(--accent)] hover:text-white group-hover:grid"
              }`}
              onClick={onToggleRoleMenu}
              title={`Gán / gỡ Role cho ${member.displayName}`}
              type="button"
            >
              <ShieldIcon size={13} />
            </button>
          )}
          {!isMe && (
            <button
              className="hidden h-6 w-6 place-items-center rounded bg-[var(--bg-hover)] text-[#dbdee1] hover:bg-[var(--accent)] hover:text-white group-hover:grid"
              onClick={() => onStartDm(member.userId)}
              title={`Nhắn tin riêng cho ${member.displayName}`}
              type="button"
            >
              <ChatIcon size={13} />
            </button>
          )}
        </div>
      </div>
      {ctxMenu && (
        <ContextMenu items={memberContextItems} onClose={() => setCtxMenu(null)} x={ctxMenu.x} y={ctxMenu.y} />
      )}

      {roleMenuOpen && canManageRoles && !member.owner && (
        <div className="mt-1 rounded-lg border border-white/10 bg-[#1a1a1e] p-2 shadow-xl">
          <div className="mb-1.5 flex items-center justify-between px-1">
            <span className="text-[10px] font-bold uppercase tracking-wider text-[#949ba4]">
              Phân quyền Role
            </span>
            <button
              className="text-[10px] text-[#949ba4] hover:text-white"
              onClick={onToggleRoleMenu}
              type="button"
            >
              ✕
            </button>
          </div>
          <div className="space-y-1">
            {roles.map((role) => {
              const hasRole = assignedIds.has(role.id);
              const busy = updatingRoleId === `${member.userId}:${role.id}`;
              return (
                <button
                  className={`flex w-full items-center justify-between rounded px-2 py-1.5 text-left text-xs transition ${
                    hasRole
                      ? "bg-[#5865f2]/20 font-semibold text-white"
                      : "text-[#b5bac1] hover:bg-[#26262a] hover:text-white"
                  } disabled:opacity-50`}
                  disabled={busy}
                  key={role.id}
                  onClick={() => onToggleRole(role.id, hasRole)}
                  type="button"
                >
                  <span className="flex items-center gap-2">
                    <span
                      className={`grid h-4 w-4 place-items-center rounded border text-[10px] ${
                        hasRole
                          ? "border-[#5865f2] bg-[#5865f2] text-white"
                          : "border-white/25 bg-transparent"
                      }`}
                    >
                      {hasRole ? "✓" : ""}
                    </span>
                    <span>{role.name}</span>
                  </span>
                  {busy && <span className="text-[10px] text-[#949ba4]">...</span>}
                </button>
              );
            })}
          </div>
        </div>
      )}
    </div>
  );
}

export function EngagementPanel({
  channelId,
  serverId,
  isServerAdmin = false,
  mode,
  dmPeerUserId,
  initialSearchQuery,
  onStartDm,
  onCloseDrawer,
}: EngagementPanelProps) {
  const me = useAuthStore((s) => s.user);
  const roles = useChannelTreeStore((s) => s.roles);
  const members = useEngagementUiStore((s) => s.members);
  const fetchMembers = useEngagementUiStore((s) => s.fetchMembers);
  const membersById = useEngagementUiStore((s) => s.membersById);
  const directoryById = useEngagementUiStore((s) => s.directoryById);
  const presenceByUserId = useEngagementUiStore((s) => s.presenceByUserId);
  const notifications = useEngagementUiStore((s) => s.notifications);
  const togglePin = useMessageStore((s) => s.togglePin);

  const [roleMenuMemberId, setRoleMenuMemberId] = useState<string | null>(null);
  const [updatingRoleId, setUpdatingRoleId] = useState<string | null>(null);
  const [roleError, setRoleError] = useState<string | null>(null);

  const [query, setQuery] = useState(initialSearchQuery);
  const [onlyWithAttachments, setOnlyWithAttachments] = useState(false);
  const [results, setResults] = useState<SearchResult[]>([]);
  const [searching, setSearching] = useState(false);
  const [searchError, setSearchError] = useState<string | null>(null);

  const [pinnedMessages, setPinnedMessages] = useState<ChatMessageDto[]>([]);
  const [loadingPinned, setLoadingPinned] = useState(false);

  useEffect(() => {
    setQuery(initialSearchQuery);
  }, [initialSearchQuery]);

  const runSearch = async (searchText: string, withFiles: boolean) => {
    setSearching(true);
    setSearchError(null);
    try {
      const params = new URLSearchParams();
      params.set("channelId", channelId);
      if (searchText.trim()) params.set("q", searchText.trim());
      if (withFiles) params.set("hasAttachments", "true");
      const res = await http.get<ApiEnvelope<SearchResult[]>>(
        `/engagement/search/messages?${params.toString()}`,
      );
      setResults(res.data?.data ?? []);
    } catch (err) {
      setSearchError(errorMessage(err));
    } finally {
      setSearching(false);
    }
  };

  const loadPinned = async () => {
    setLoadingPinned(true);
    try {
      const res = await http.get<ApiEnvelope<ChatMessageDto[]>>(`/channels/${channelId}/messages/pinned`);
      setPinnedMessages(res.data?.data ?? []);
    } catch {
      setPinnedMessages([]);
    } finally {
      setLoadingPinned(false);
    }
  };

  useEffect(() => {
    if (mode === "search") {
      void runSearch(initialSearchQuery, onlyWithAttachments);
    } else if (mode === "pinned") {
      void loadPinned();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [mode, channelId, initialSearchQuery]);

  const { onlineMembers, offlineMembers } = useMemo(() => {
    const online: Array<{ member: ServerMemberProfile; status: PresenceStatus }> = [];
    const offline: Array<{ member: ServerMemberProfile; status: PresenceStatus }> = [];
    for (const member of members) {
      const status: PresenceStatus = presenceByUserId[member.userId] ?? "OFFLINE";
      if (status === "OFFLINE") offline.push({ member, status });
      else online.push({ member, status });
    }
    return { onlineMembers: online, offlineMembers: offline };
  }, [members, presenceByUserId]);

  if (mode === "dm-profile" && dmPeerUserId) {
    const peer = directoryById[dmPeerUserId];
    const peerName = peer?.displayName ?? `User #${dmPeerUserId}`;
    const status = presenceByUserId[dmPeerUserId] ?? "OFFLINE";
    const meta = STATUS_META[status];

    return (
      <aside className="hidden w-72 shrink-0 flex-col border-l border-white/[0.06] bg-[#121214] lg:flex">
        {/* Banner matching Discord Screenshot 1 */}
        <div
          className="relative h-24"
          style={
            peer?.bannerColor
              ? { backgroundColor: peer.bannerColor }
              : { background: "linear-gradient(135deg, #7f1d1d 0%, rgba(88,101,242,0.6) 55%, #1e1f22 100%)" }
          }
        >
          <div className="absolute -bottom-9 left-4">
            <div className="relative">
              {peer?.avatarUrl ? (
                <img
                  alt={peerName}
                  className="h-20 w-20 rounded-full border-[5px] border-[#121214] object-cover"
                  src={peer.avatarUrl}
                />
              ) : (
                <span
                  className={`grid h-20 w-20 place-items-center rounded-full border-[5px] border-[#121214] text-2xl font-bold text-white ${avatarBgColor(
                    dmPeerUserId,
                  )}`}
                >
                  {peerName.slice(0, 1).toUpperCase()}
                </span>
              )}
              <span
                className={`absolute bottom-1 right-1 h-4 w-4 rounded-full border-[3px] border-[#121214] ${meta.dotClass}`}
              />
            </div>
          </div>
        </div>

        <div className="mt-11 flex-1 space-y-4 px-4 pb-4">
          <div>
            <h3 className="text-xl font-bold text-white">{peerName}</h3>
            <p className="text-xs text-[#949ba4]">ID #{dmPeerUserId}</p>
          </div>

          <div className="rounded-lg border border-white/[0.06] bg-[#1a1a1e] p-3 text-xs">
            <p className="font-bold uppercase tracking-wider text-[#949ba4]">Trạng thái</p>
            <p className="mt-1.5 flex items-center gap-2 text-[#dbdee1]">
              <span className={`h-2.5 w-2.5 rounded-full ${meta.dotClass}`} />
              {meta.label}
            </p>
            <p className="mt-3 font-bold uppercase tracking-wider text-[#949ba4]">Tiểu sử / Giới thiệu</p>
            <p className="mt-1 whitespace-pre-wrap text-[#dbdee1]">
              {peer?.bio || "Thành viên Mini Discord — Tin nhắn trực tiếp 1-1."}
            </p>
          </div>
        </div>
      </aside>
    );
  }

  if (mode === "pinned") {
    return (
      <aside className="flex w-80 shrink-0 flex-col border-l border-white/[0.06] bg-[#121214]">
        <div className="flex h-12 shrink-0 items-center justify-between border-b border-white/[0.06] px-4">
          <h3 className="text-sm font-bold text-white">📌 Tin nhắn đã ghim</h3>
          <button className="text-sm text-[#949ba4] hover:text-white" onClick={onCloseDrawer} type="button">
            ✕
          </button>
        </div>
        <div className="flex-1 space-y-2 overflow-y-auto p-3">
          {loadingPinned ? (
            <p className="py-8 text-center text-xs text-[#949ba4]">Đang tải tin đã ghim...</p>
          ) : pinnedMessages.length === 0 ? (
            <p className="py-10 text-center text-xs text-[#949ba4]">
              Chưa có tin nhắn nào được ghim trong phòng này.
            </p>
          ) : (
            pinnedMessages.map((msg) => {
              const author =
                membersById[msg.senderId]?.displayName ??
                directoryById[msg.senderId]?.displayName ??
                `User #${msg.senderId}`;
              return (
                <div className="rounded-lg border border-white/[0.06] bg-[#1a1a1e] p-3 text-xs" key={msg.id}>
                  <div className="flex items-center justify-between">
                    <span className="font-semibold text-white">{author}</span>
                    <button
                      className="text-[11px] text-[#949ba4] hover:text-red-300"
                      onClick={async () => {
                        await togglePin(channelId, msg.id);
                        await loadPinned();
                      }}
                      type="button"
                    >
                      Bỏ ghim
                    </button>
                  </div>
                  <p className="mt-1 whitespace-pre-wrap break-words text-[#dbdee1]">{msg.rawContent}</p>
                </div>
              );
            })
          )}
        </div>
      </aside>
    );
  }

  if (mode === "search") {
    return (
      <aside className="flex w-80 shrink-0 flex-col border-l border-white/[0.06] bg-[#121214]">
        <div className="flex h-12 shrink-0 items-center justify-between border-b border-white/[0.06] px-4">
          <h3 className="text-sm font-bold text-white">Tìm kiếm tin nhắn</h3>
          <button className="text-sm text-[#949ba4] hover:text-white" onClick={onCloseDrawer} type="button">
            ✕
          </button>
        </div>
        <form
          className="space-y-2 border-b border-white/[0.06] p-3"
          onSubmit={(e) => {
            e.preventDefault();
            void runSearch(query, onlyWithAttachments);
          }}
        >
          <input
            className="field py-1.5 text-sm"
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Nhập từ khóa..."
            value={query}
          />
          <div className="flex items-center justify-between text-xs text-[#b5bac1]">
            <label className="inline-flex cursor-pointer items-center gap-2">
              <input
                checked={onlyWithAttachments}
                onChange={(e) => setOnlyWithAttachments(e.target.checked)}
                type="checkbox"
              />
              Chỉ tin có ảnh/file
            </label>
            <button className="primary-button px-3 py-1 text-xs" disabled={searching} type="submit">
              {searching ? "Đang tìm..." : "Tìm"}
            </button>
          </div>
          {searchError && <p className="text-xs text-red-300">{searchError}</p>}
        </form>
        <div className="flex-1 space-y-2 overflow-y-auto p-3">
          {results.length === 0 ? (
            <p className="py-8 text-center text-xs text-[#949ba4]">
              {searching ? "Đang quét FULLTEXT INDEX..." : "Không tìm thấy tin nhắn phù hợp."}
            </p>
          ) : (
            results.map((item) => {
              const author =
                membersById[item.senderId]?.displayName ??
                directoryById[item.senderId]?.displayName ??
                `User #${item.senderId}`;
              return (
                <div className="rounded-lg border border-white/[0.06] bg-[#1a1a1e] p-3 text-xs" key={item.messageId}>
                  <div className="flex items-center justify-between">
                    <span className="font-semibold text-white">{author}</span>
                    <span className="text-[10px] text-[#949ba4]">
                      {new Date(item.createdAt).toLocaleString("vi-VN")}
                    </span>
                  </div>
                  <p className="mt-1 whitespace-pre-wrap break-words text-[#dbdee1]">{item.content}</p>
                </div>
              );
            })
          )}
        </div>
      </aside>
    );
  }

  if (mode === "inbox") {
    return (
      <aside className="flex w-80 shrink-0 flex-col border-l border-white/[0.06] bg-[#121214]">
        <div className="flex h-12 shrink-0 items-center justify-between border-b border-white/[0.06] px-4">
          <h3 className="text-sm font-bold text-white">Hộp thư @Mentions</h3>
          <button className="text-sm text-[#949ba4] hover:text-white" onClick={onCloseDrawer} type="button">
            ✕
          </button>
        </div>
        <div className="flex-1 space-y-2 overflow-y-auto p-3">
          {notifications.length === 0 ? (
            <p className="py-10 text-center text-xs text-[#949ba4]">Chưa có thông báo @mention nào.</p>
          ) : (
            notifications.map((n) => (
              <div className="rounded-lg border border-white/[0.06] bg-[#1a1a1e] p-3 text-xs" key={n.id}>
                <div className="flex items-center justify-between text-[10px] text-[#949ba4]">
                  <span>Kênh #{n.channelId}</span>
                  <span>{new Date(n.receivedAt).toLocaleTimeString("vi-VN")}</span>
                </div>
                <p className="mt-1 text-[#dbdee1]">{n.snippet}</p>
              </div>
            ))
          )}
        </div>
      </aside>
    );
  }

  const handleToggleRole = async (memberId: string, roleId: string, currentlyHas: boolean) => {
    if (!serverId) return;
    const key = `${memberId}:${roleId}`;
    setUpdatingRoleId(key);
    setRoleError(null);
    try {
      if (currentlyHas) {
        await http.delete(`/servers/${serverId}/members/${memberId}/roles/${roleId}`);
      } else {
        await http.put(`/servers/${serverId}/members/${memberId}/roles/${roleId}`);
      }
      await fetchMembers(serverId);
    } catch (err) {
      setRoleError(errorMessage(err));
    } finally {
      setUpdatingRoleId(null);
    }
  };

  const canManageRoles = isServerAdmin && !!serverId && roles.length > 0;

  return (
    <aside className="hidden w-60 shrink-0 flex-col border-l border-white/[0.06] bg-[var(--bg-sidebar)] lg:flex">
      <div className="flex-1 space-y-5 overflow-y-auto px-2.5 py-4">
        {roleError && (
          <div className="rounded-lg border border-[#f23f43]/40 bg-[#f23f43]/15 px-2.5 py-2 text-[11px] text-red-200">
            <div className="flex items-start justify-between gap-2">
              <span>{roleError}</span>
              <button className="shrink-0 text-white/70 hover:text-white" onClick={() => setRoleError(null)} type="button">
                ✕
              </button>
            </div>
          </div>
        )}
        <section>
          <h4 className="mb-1.5 px-2 text-[11px] font-bold uppercase tracking-wider text-[#949ba4]">
            Trực tuyến — {onlineMembers.length}
          </h4>
          {onlineMembers.length === 0 ? (
            <p className="px-2 text-xs text-[#949ba4]">Chưa có ai trực tuyến</p>
          ) : (
            <div className="space-y-0.5">
              {onlineMembers.map(({ member, status }) => (
                <MemberRow
                  canManageRoles={canManageRoles}
                  isMe={member.userId === me?.userId}
                  key={member.userId}
                  member={member}
                  onStartDm={onStartDm}
                  onToggleRole={(roleId, has) => void handleToggleRole(member.userId, roleId, has)}
                  onToggleRoleMenu={() =>
                    setRoleMenuMemberId((prev) => (prev === member.userId ? null : member.userId))
                  }
                  roleMenuOpen={roleMenuMemberId === member.userId}
                  roles={roles}
                  status={status}
                  updatingRoleId={updatingRoleId}
                />
              ))}
            </div>
          )}
        </section>

        {offlineMembers.length > 0 && (
          <section>
            <h4 className="mb-1.5 px-2 text-[11px] font-bold uppercase tracking-wider text-[#949ba4]">
              Ngoại tuyến — {offlineMembers.length}
            </h4>
            <div className="space-y-0.5">
              {offlineMembers.map(({ member, status }) => (
                <MemberRow
                  canManageRoles={canManageRoles}
                  isMe={member.userId === me?.userId}
                  key={member.userId}
                  member={member}
                  onStartDm={onStartDm}
                  onToggleRole={(roleId, has) => void handleToggleRole(member.userId, roleId, has)}
                  onToggleRoleMenu={() =>
                    setRoleMenuMemberId((prev) => (prev === member.userId ? null : member.userId))
                  }
                  roleMenuOpen={roleMenuMemberId === member.userId}
                  roles={roles}
                  status={status}
                  updatingRoleId={updatingRoleId}
                />
              ))}
            </div>
          </section>
        )}
      </div>
    </aside>
  );
}
