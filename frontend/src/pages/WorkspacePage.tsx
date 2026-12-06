import { Client, type IMessage } from "@stomp/stompjs";
import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { ChannelSidebar } from "../components/ChannelSidebar";
import { ChatPanel } from "../components/ChatPanel";
import { Dialog } from "../components/Dialog";
import { DmSidebar } from "../components/DmSidebar";
import { EngagementPanel, type RightPanelMode } from "../components/EngagementPanel";
import {
  BellIcon,
  HashIcon,
  LockIcon,
  MegaphoneIcon,
  PinIcon,
  SearchIcon,
  UsersIcon,
  VolumeIcon,
} from "../components/Icons";
import { PermissionDialog } from "../components/PermissionDialog";
import { ProfileDialog } from "../components/ProfileDialog";
import { QuickSwitcher } from "../components/QuickSwitcher";
import { ServerRail } from "../components/ServerRail";
import { UserPanel } from "../components/UserPanel";
import { VoiceRoomPanel } from "../components/VoiceRoomPanel";
import { VoiceStatusBar } from "../components/VoiceStatusBar";
import { errorMessage, http } from "../lib/api/http";
import { connectAclUpdates } from "../lib/ws/aclClient";
import { useAuthStore } from "../stores/authStore";
import { useChannelTreeStore } from "../stores/channelTreeStore";
import { useThemeStore } from "../stores/themeStore";
import { useVoiceStore } from "../stores/voiceStore";
import {
  avatarBgColor,
  STATUS_META,
  useEngagementUiStore,
  type DmConversationDto,
} from "../stores/engagementUiStore";
import { useMessageStore } from "../stores/messageStore";
import { useServerStore } from "../stores/serverStore";
import type {
  ChannelNodeDto,
  ChannelType,
  CreateCategoryRequest,
  CreateChannelRequest,
  InviteResponse,
} from "../types/workspace";

type DialogMode = "create-server" | "join-server" | "create-content" | "invite" | "audit-log" | null;
type ContentMode = "category" | "channel";

const findChannel = (nodes: ChannelNodeDto[], id: string | null): ChannelNodeDto | null => {
  if (!id) return null;
  for (const node of nodes) {
    if (node.id === id && node.type !== "CATEGORY") return node;
    const child = findChannel(node.children, id);
    if (child) return child;
  }
  return null;
};

function CreateServerDialog({ onClose }: { onClose: () => void }) {
  const createServer = useServerStore((state) => state.createServer);
  const [name, setName] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const submit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setLoading(true);
    setError(null);
    try {
      await createServer(name.trim());
      onClose();
    } catch (createError) {
      setError(errorMessage(createError));
    } finally {
      setLoading(false);
    }
  };

  return (
    <Dialog onClose={onClose} title="Tạo server">
      <form className="space-y-4" onSubmit={(event) => void submit(event)}>
        <label className="block text-sm text-slate-200">
          Tên server
          <input autoFocus className="field mt-2" maxLength={100} onChange={(event) => setName(event.target.value)} required value={name} />
        </label>
        {error && <p className="text-sm text-red-300">{error}</p>}
        <div className="flex justify-end gap-3">
          <button className="secondary-button" onClick={onClose} type="button">Hủy</button>
          <button className="primary-button" disabled={loading || !name.trim()} type="submit">
            {loading ? "Đang tạo..." : "Tạo"}
          </button>
        </div>
      </form>
    </Dialog>
  );
}

function JoinServerDialog({ onClose }: { onClose: () => void }) {
  const joinByInvite = useServerStore((state) => state.joinByInvite);
  const [code, setCode] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const submit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setLoading(true);
    setError(null);
    try {
      await joinByInvite(code.toUpperCase());
      onClose();
    } catch (joinError) {
      setError(errorMessage(joinError));
    } finally {
      setLoading(false);
    }
  };

  return (
    <Dialog onClose={onClose} title="Tham gia server">
      <form className="space-y-4" onSubmit={(event) => void submit(event)}>
        <label className="block text-sm text-slate-200">
          Mã mời gồm 6 ký tự
          <input
            autoFocus
            className="field mt-2 font-mono uppercase tracking-[0.3em]"
            maxLength={6}
            minLength={6}
            onChange={(event) => setCode(event.target.value.replace(/[^A-Z0-9]/gi, "").toUpperCase())}
            required
            value={code}
          />
        </label>
        {error && <p className="text-sm text-red-300">{error}</p>}
        <div className="flex justify-end gap-3">
          <button className="secondary-button" onClick={onClose} type="button">Hủy</button>
          <button className="primary-button" disabled={loading || code.length !== 6} type="submit">
            {loading ? "Đang tham gia..." : "Tham gia"}
          </button>
        </div>
      </form>
    </Dialog>
  );
}

function CreateContentDialog({
  serverId,
  initialCategoryId,
  onClose,
  onCreated,
}: {
  serverId: string;
  initialCategoryId?: string | null;
  onClose: () => void;
  onCreated: () => Promise<void>;
}) {
  const [mode, setMode] = useState<ContentMode>(initialCategoryId ? "channel" : "category");
  const [categoryId, setCategoryId] = useState(initialCategoryId ?? "");
  const [name, setName] = useState("");
  const [type, setType] = useState<ChannelType>("TEXT");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const nodes = useChannelTreeStore((state) => state.tree?.nodes ?? []);
  const categories = nodes.filter((node) => node.type === "CATEGORY");

  const submit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setLoading(true);
    setError(null);
    try {
      if (mode === "category") {
        const request: CreateCategoryRequest = {
          name: name.trim(),
          position: categories.length,
          syncDefault: true,
          allowMask: 0,
          denyMask: 0,
        };
        await http.post(`/servers/${serverId}/categories`, request);
      } else {
        const request: CreateChannelRequest = {
          categoryId: categoryId || null,
          name: name.trim(),
          type,
          position: nodes.length,
          slowmodeSeconds: 0,
        };
        await http.post(`/servers/${serverId}/channels`, request);
      }
      await onCreated();
      onClose();
    } catch (createError) {
      setError(errorMessage(createError));
    } finally {
      setLoading(false);
    }
  };

  return (
    <Dialog onClose={onClose} title="Tạo nội dung">
      <form className="space-y-4" onSubmit={(event) => void submit(event)}>
        <div className="grid grid-cols-2 gap-2 rounded-lg bg-black/20 p-1">
          <button className={`rounded-md px-3 py-2 text-sm ${mode === "category" ? "bg-accent text-white" : "text-muted"}`} onClick={() => setMode("category")} type="button">Category</button>
          <button className={`rounded-md px-3 py-2 text-sm ${mode === "channel" ? "bg-accent text-white" : "text-muted"}`} onClick={() => setMode("channel")} type="button">Channel</button>
        </div>
        <label className="block text-sm text-slate-200">
          Tên
          <input autoFocus className="field mt-2" maxLength={100} onChange={(event) => setName(event.target.value)} required value={name} />
        </label>
        {mode === "channel" && (
          <>
            <label className="block text-sm text-slate-200">
              Category
              <select className="field mt-2" onChange={(event) => setCategoryId(event.target.value)} value={categoryId}>
                <option value="">Không thuộc category</option>
                {categories.map((category) => <option key={category.id} value={category.id}>{category.name}</option>)}
              </select>
            </label>
            <label className="block text-sm text-slate-200">
              Loại kênh
              <select className="field mt-2" onChange={(event) => setType(event.target.value as ChannelType)} value={type}>
                <option value="TEXT">Text (Nhắn tin)</option>
                <option value="VOICE">Voice (Kênh thoại WebRTC)</option>
                <option value="ANNOUNCEMENT">Announcement (Thông báo)</option>
                <option value="READ_ONLY">Read-only (Chỉ đọc)</option>
              </select>
            </label>
          </>
        )}
        {error && <p className="text-sm text-red-300">{error}</p>}
        <div className="flex justify-end gap-3">
          <button className="secondary-button" onClick={onClose} type="button">Hủy</button>
          <button className="primary-button" disabled={loading || !name.trim()} type="submit">
            {loading ? "Đang tạo..." : "Tạo"}
          </button>
        </div>
      </form>
    </Dialog>
  );
}

function EditCategoryDialog({
  category,
  onClose,
  onSaved,
}: {
  category: ChannelNodeDto;
  onClose: () => void;
  onSaved: () => Promise<void>;
}) {
  const [name, setName] = useState(category.name);
  const [loading, setLoading] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const save = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setLoading(true);
    setError(null);
    try {
      await http.put(`/categories/${category.id}`, { name: name.trim() });
      await onSaved();
      onClose();
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setLoading(false);
    }
  };

  const remove = async () => {
    setLoading(true);
    setError(null);
    try {
      await http.delete(`/categories/${category.id}`);
      await onSaved();
      onClose();
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setLoading(false);
    }
  };

  return (
    <Dialog onClose={onClose} title={`Chỉnh sửa Category: ${category.name}`}>
      <form className="space-y-4" onSubmit={(e) => void save(e)}>
        <label className="block text-sm text-slate-200">
          Tên Category
          <input
            autoFocus
            className="field mt-2"
            maxLength={100}
            onChange={(e) => setName(e.target.value)}
            required
            value={name}
          />
        </label>
        {error && <p className="text-sm text-red-300">{error}</p>}
        <div className="flex items-center justify-between border-t border-white/10 pt-4">
          {confirmDelete ? (
            <div className="flex items-center gap-2">
              <button
                className="rounded-lg bg-[#f23f43] px-3 py-1.5 text-xs font-semibold text-white hover:bg-red-600 disabled:opacity-50"
                disabled={loading}
                onClick={() => void remove()}
                type="button"
              >
                Xác nhận xóa
              </button>
              <button
                className="text-xs text-[#949ba4] hover:text-white"
                onClick={() => setConfirmDelete(false)}
                type="button"
              >
                Thôi
              </button>
            </div>
          ) : (
            <button
              className="rounded-lg border border-[#f23f43]/40 px-3 py-1.5 text-xs font-semibold text-[#f23f43] hover:bg-[#f23f43]/15"
              disabled={loading}
              onClick={() => setConfirmDelete(true)}
              type="button"
            >
              🗑 Xóa Category
            </button>
          )}
          <div className="flex gap-2">
            <button className="secondary-button" onClick={onClose} type="button">
              Hủy
            </button>
            <button className="primary-button" disabled={loading || !name.trim()} type="submit">
              {loading ? "Đang lưu..." : "Lưu"}
            </button>
          </div>
        </div>
        {confirmDelete && (
          <p className="text-xs text-amber-300/90">
            Các kênh bên trong Category này sẽ không bị mất mà được chuyển ra ngoài danh sách chính.
          </p>
        )}
      </form>
    </Dialog>
  );
}

function EditChannelDialog({
  channel,
  onClose,
  onSaved,
  onDeleted,
}: {
  channel: ChannelNodeDto;
  onClose: () => void;
  onSaved: () => Promise<void>;
  onDeleted: () => Promise<void>;
}) {
  const [name, setName] = useState(channel.name);
  const [categoryId, setCategoryId] = useState(channel.categoryId ?? "");
  const [type, setType] = useState<ChannelType>(channel.type === "CATEGORY" ? "TEXT" : channel.type);
  const [loading, setLoading] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const nodes = useChannelTreeStore((state) => state.tree?.nodes ?? []);
  const categories = nodes.filter((node) => node.type === "CATEGORY");

  const save = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setLoading(true);
    setError(null);
    try {
      await http.put(`/channels/${channel.id}`, {
        name: name.trim(),
        categoryId: categoryId || null,
        type,
      });
      await onSaved();
      onClose();
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setLoading(false);
    }
  };

  const remove = async () => {
    setLoading(true);
    setError(null);
    try {
      await http.delete(`/channels/${channel.id}`);
      await onDeleted();
      onClose();
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setLoading(false);
    }
  };

  return (
    <Dialog onClose={onClose} title={`Chỉnh sửa kênh #${channel.name}`}>
      <form className="space-y-4" onSubmit={(e) => void save(e)}>
        <label className="block text-sm text-slate-200">
          Tên kênh
          <input
            autoFocus
            className="field mt-2"
            maxLength={100}
            onChange={(e) => setName(e.target.value)}
            required
            value={name}
          />
        </label>
        <label className="block text-sm text-slate-200">
          Category
          <select className="field mt-2" onChange={(e) => setCategoryId(e.target.value)} value={categoryId}>
            <option value="">Không thuộc category</option>
            {categories.map((cat) => (
              <option key={cat.id} value={cat.id}>
                {cat.name}
              </option>
            ))}
          </select>
        </label>
        <label className="block text-sm text-slate-200">
          Loại kênh
          <select className="field mt-2" onChange={(e) => setType(e.target.value as ChannelType)} value={type}>
            <option value="TEXT">Text (Nhắn tin)</option>
            <option value="VOICE">Voice (Kênh thoại WebRTC)</option>
            <option value="ANNOUNCEMENT">Announcement (Thông báo)</option>
            <option value="READ_ONLY">Read-only (Chỉ đọc)</option>
          </select>
        </label>
        {error && <p className="text-sm text-red-300">{error}</p>}
        <div className="flex items-center justify-between border-t border-white/10 pt-4">
          {confirmDelete ? (
            <div className="flex items-center gap-2">
              <button
                className="rounded-lg bg-[#f23f43] px-3 py-1.5 text-xs font-semibold text-white hover:bg-red-600 disabled:opacity-50"
                disabled={loading}
                onClick={() => void remove()}
                type="button"
              >
                Xác nhận xóa
              </button>
              <button
                className="text-xs text-[#949ba4] hover:text-white"
                onClick={() => setConfirmDelete(false)}
                type="button"
              >
                Thôi
              </button>
            </div>
          ) : (
            <button
              className="rounded-lg border border-[#f23f43]/40 px-3 py-1.5 text-xs font-semibold text-[#f23f43] hover:bg-[#f23f43]/15"
              disabled={loading}
              onClick={() => setConfirmDelete(true)}
              type="button"
            >
              🗑 Xóa kênh
            </button>
          )}
          <div className="flex gap-2">
            <button className="secondary-button" onClick={onClose} type="button">
              Hủy
            </button>
            <button className="primary-button" disabled={loading || !name.trim()} type="submit">
              {loading ? "Đang lưu..." : "Lưu"}
            </button>
          </div>
        </div>
      </form>
    </Dialog>
  );
}

interface AuditLogEntryDto {
  id: string;
  serverId: string;
  actorId: string;
  action: string;
  targetId: string | null;
  details: Record<string, unknown>;
  createdAt: string;
}

const AUDIT_ACTION_LABELS: Record<string, { label: string; badge: string }> = {
  INVITE_CREATED: { label: "Tạo mã mời", badge: "bg-emerald-500/20 text-emerald-300" },
  ROLE_ASSIGNED: { label: "Gán Role", badge: "bg-[#5865f2]/25 text-[#c9cdfb]" },
  ROLE_REVOKED: { label: "Gỡ Role", badge: "bg-amber-500/20 text-amber-300" },
  CHANNEL_LOCKED: { label: "Khóa kênh", badge: "bg-red-500/20 text-red-300" },
  CHANNEL_PERMISSIONS_UPDATED: { label: "Cập nhật quyền kênh", badge: "bg-sky-500/20 text-sky-300" },
};

function AuditLogDialog({ serverId, onClose }: { serverId: string; onClose: () => void }) {
  const membersById = useEngagementUiStore((s) => s.membersById);
  const directoryById = useEngagementUiStore((s) => s.directoryById);
  const [entries, setEntries] = useState<AuditLogEntryDto[]>([]);
  const [nextCursor, setNextCursor] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [loadingMore, setLoadingMore] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const load = async (cursor?: string | null) => {
    if (cursor) setLoadingMore(true);
    else setLoading(true);
    setError(null);
    try {
      const qs = cursor ? `?cursor=${encodeURIComponent(cursor)}&limit=30` : "?limit=30";
      const res = await http.get<{ entries: AuditLogEntryDto[]; nextCursor: string | null }>(
        `/servers/${serverId}/audit-log${qs}`,
      );
      setEntries((prev) => (cursor ? [...prev, ...(res.data.entries ?? [])] : (res.data.entries ?? [])));
      setNextCursor(res.data.nextCursor ?? null);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
      setLoadingMore(false);
    }
  };

  useEffect(() => {
    void load(null);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [serverId]);

  return (
    <Dialog onClose={onClose} title="📜 Nhật ký Kiểm toán Server (Audit Log)">
      <div className="space-y-3">
        {error && <p className="rounded-lg bg-red-500/15 p-3 text-xs text-red-200">{error}</p>}
        {loading ? (
          <p className="py-8 text-center text-xs text-[#949ba4]">Đang tải nhật ký kiểm toán...</p>
        ) : entries.length === 0 ? (
          <p className="py-8 text-center text-xs text-[#949ba4]">
            Chưa có sự kiện quản trị nào được ghi nhận trong server này.
          </p>
        ) : (
          <div className="max-h-96 space-y-2 overflow-y-auto pr-1">
            {entries.map((entry) => {
              const actorName =
                membersById[entry.actorId]?.displayName ??
                directoryById[entry.actorId]?.displayName ??
                `User #${entry.actorId}`;
              const meta = AUDIT_ACTION_LABELS[entry.action] ?? {
                label: entry.action,
                badge: "bg-white/10 text-slate-200",
              };
              return (
                <div
                  className="rounded-lg border border-white/[0.06] bg-[#121214] p-3 text-xs"
                  key={entry.id}
                >
                  <div className="flex items-center justify-between gap-2">
                    <div className="flex items-center gap-2">
                      <span className={`rounded px-1.5 py-0.5 text-[10px] font-bold ${meta.badge}`}>
                        {meta.label}
                      </span>
                      <span className="font-semibold text-white">{actorName}</span>
                    </div>
                    <span className="text-[10px] text-[#949ba4]">
                      {new Date(entry.createdAt).toLocaleString("vi-VN")}
                    </span>
                  </div>
                  {entry.targetId && (
                    <p className="mt-1 font-mono text-[11px] text-[#949ba4]">Target ID: #{entry.targetId}</p>
                  )}
                </div>
              );
            })}
          </div>
        )}
        <div className="flex items-center justify-between pt-1">
          {nextCursor ? (
            <button
              className="secondary-button px-3 py-1.5 text-xs"
              disabled={loadingMore}
              onClick={() => void load(nextCursor)}
              type="button"
            >
              {loadingMore ? "Đang tải..." : "Tải thêm"}
            </button>
          ) : (
            <span />
          )}
          <button className="primary-button px-4 py-1.5 text-xs" onClick={onClose} type="button">
            Đóng
          </button>
        </div>
      </div>
    </Dialog>
  );
}

function InviteDialog({ serverId, onClose }: { serverId: string; onClose: () => void }) {
  const [expirationHours, setExpirationHours] = useState<number | null>(24);
  const [maxUses, setMaxUses] = useState("10");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [invite, setInvite] = useState<InviteResponse | null>(null);
  const [copied, setCopied] = useState(false);

  const createInvite = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setLoading(true);
    setError(null);
    try {
      const expiresAt = expirationHours === null
        ? null
        : new Date(Date.now() + expirationHours * 60 * 60 * 1000).toISOString();
      const response = await http.post<InviteResponse>(`/servers/${serverId}/invites`, {
        expiresAt,
        maxUses: maxUses ? Number(maxUses) : null,
      });
      setInvite(response.data);
    } catch (createError) {
      setError(errorMessage(createError));
    } finally {
      setLoading(false);
    }
  };

  const copyCode = async () => {
    if (!invite) return;
    await navigator.clipboard.writeText(invite.code);
    setCopied(true);
  };

  return (
    <Dialog onClose={onClose} title="Tạo mã mời">
      {invite ? (
        <div className="space-y-4">
          <p className="text-sm text-muted">Chia sẻ mã này để mời thành viên vào server.</p>
          <div className="flex items-center justify-between rounded-lg bg-black/25 p-4">
            <code className="font-mono text-2xl font-bold tracking-[0.35em] text-white">{invite.code}</code>
            <button className="secondary-button" onClick={() => void copyCode()}>{copied ? "Đã copy" : "Copy"}</button>
          </div>
          <p className="text-xs text-muted">
            {invite.expiresAt ? `Hết hạn ${new Date(invite.expiresAt).toLocaleString("vi-VN")}` : "Không hết hạn"}
            {" · "}
            {invite.maxUses ? `${invite.maxUses} lượt` : "Không giới hạn lượt"}
          </p>
        </div>
      ) : (
        <form className="space-y-4" onSubmit={(event) => void createInvite(event)}>
          <label className="block text-sm text-slate-200">
            Thời hạn
            <select
              className="field mt-2"
              onChange={(event) => {
                const value = event.currentTarget.value;
                setExpirationHours(value === "24" ? 24 : value === "168" ? 168 : null);
              }}
              value={expirationHours ?? "never"}
            >
              <option value="24">24 giờ</option>
              <option value="168">7 ngày</option>
              <option value="never">Không hết hạn</option>
            </select>
          </label>
          <label className="block text-sm text-slate-200">
            Số lượt sử dụng
            <select className="field mt-2" onChange={(event) => setMaxUses(event.target.value)} value={maxUses}>
              <option value="1">1 lượt</option>
              <option value="10">10 lượt</option>
              <option value="50">50 lượt</option>
              <option value="">Không giới hạn</option>
            </select>
          </label>
          {error && <p className="text-sm text-red-300">{error}</p>}
          <button className="primary-button w-full" disabled={loading} type="submit">
            {loading ? "Đang tạo..." : "Tạo mã"}
          </button>
        </form>
      )}
    </Dialog>
  );
}

export function WorkspacePage() {
  const navigate = useNavigate();
  const token = useAuthStore((state) => state.token);
  const logout = useAuthStore((state) => state.logout);
  const servers = useServerStore((state) => state.servers);
  const serverLoading = useServerStore((state) => state.loading);
  const serverError = useServerStore((state) => state.error);
  const selectedServerId = useServerStore((state) => state.selectedServerId);
  const fetchServers = useServerStore((state) => state.fetchServers);
  const selectServer = useServerStore((state) => state.selectServer);
  const tree = useChannelTreeStore((state) => state.tree);
  const roles = useChannelTreeStore((state) => state.roles);
  const treeLoading = useChannelTreeStore((state) => state.loading);
  const treeError = useChannelTreeStore((state) => state.error);
  const fetchTree = useChannelTreeStore((state) => state.fetchTree);
  const clearTree = useChannelTreeStore((state) => state.clear);
  const unreadMentions = useMessageStore((state) => state.unreadMentions);
  const unreadChannels = useMessageStore((state) => state.unreadChannels);
  const unreadByServer = useMessageStore((state) => state.unreadByServer);
  const unreadDms = useMessageStore((state) => state.unreadDms);
  const addUnreadMention = useMessageStore((state) => state.addUnreadMention);
  const recordServerChannelActivity = useMessageStore((state) => state.recordServerChannelActivity);
  const recordDmActivity = useMessageStore((state) => state.recordDmActivity);
  const markChannelRead = useMessageStore((state) => state.markChannelRead);
  const myUserId = useAuthStore((state) => state.user?.userId ?? "");
  const unreadDmTotal = useMemo(
    () => Object.values(unreadDms).reduce((acc, n) => acc + n, 0),
    [unreadDms],
  );
  const serverIdsKey = useMemo(() => servers.map((s) => s.id).join(","), [servers]);

  const directoryById = useEngagementUiStore((s) => s.directoryById);
  const presenceByUserId = useEngagementUiStore((s) => s.presenceByUserId);
  const fetchMembers = useEngagementUiStore((s) => s.fetchMembers);
  const fetchDirectory = useEngagementUiStore((s) => s.fetchDirectory);
  const fetchDms = useEngagementUiStore((s) => s.fetchDms);
  const openOrCreateDm = useEngagementUiStore((s) => s.openOrCreateDm);
  const fetchPresence = useEngagementUiStore((s) => s.fetchPresence);
  const fetchNodeHealth = useEngagementUiStore((s) => s.fetchNodeHealth);
  const sendHeartbeat = useEngagementUiStore((s) => s.sendHeartbeat);
  const pushNotification = useEngagementUiStore((s) => s.pushNotification);
  const clearServerMembers = useEngagementUiStore((s) => s.clearServerMembers);
  const unreadInboxCount = useEngagementUiStore((s) => s.unreadInboxCount);
  const markInboxRead = useEngagementUiStore((s) => s.markInboxRead);
  const activeToast = useEngagementUiStore((s) => s.activeToast);
  const clearToast = useEngagementUiStore((s) => s.clearToast);
  const nodeInstanceId = useEngagementUiStore((s) => s.nodeInstanceId);

  const [dmMode, setDmMode] = useState(false);
  const [activeDm, setActiveDm] = useState<DmConversationDto | null>(null);
  const [dialog, setDialog] = useState<DialogMode>(null);
  const [createTargetCategoryId, setCreateTargetCategoryId] = useState<string | null>(null);
  const [selectedChannelId, setSelectedChannelId] = useState<string | null>(null);
  const [editingCategory, setEditingCategory] = useState<ChannelNodeDto | null>(null);
  const [editingChannel, setEditingChannel] = useState<ChannelNodeDto | null>(null);
  const [permissionChannel, setPermissionChannel] = useState<ChannelNodeDto | null>(null);
  const [profileOpen, setProfileOpen] = useState(false);
  const [quickSwitcherOpen, setQuickSwitcherOpen] = useState(false);
  const [rightPanel, setRightPanel] = useState<RightPanelMode>("members");
  useThemeStore((s) => s.theme);

  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === "k") {
        e.preventDefault();
        setQuickSwitcherOpen((open) => !open);
      }
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, []);
  const [headerSearchInput, setHeaderSearchInput] = useState("");
  const [submittedSearch, setSubmittedSearch] = useState("");

  const currentServer = servers.find((server) => server.id === selectedServerId) ?? null;
  const activeChannel = useMemo(
    () => findChannel(tree?.nodes ?? [], selectedChannelId),
    [tree, selectedChannelId],
  );

  const activeChatChannelId = dmMode ? activeDm?.channelId ?? null : activeChannel?.id ?? null;
  const dmPeerUser = activeDm ? directoryById[activeDm.peerUserId] : null;
  const dmPeerName = activeDm ? dmPeerUser?.displayName ?? `User #${activeDm.peerUserId}` : "";
  const dmPeerStatus = activeDm ? presenceByUserId[activeDm.peerUserId] ?? "OFFLINE" : "OFFLINE";

  useEffect(() => {
    void fetchServers().catch(() => undefined);
    void fetchDirectory();
    void fetchDms();
    void fetchNodeHealth();
  }, [fetchServers, fetchDirectory, fetchDms, fetchNodeHealth]);

  useEffect(() => {
    setSelectedChannelId(null);
    if (!selectedServerId) {
      clearTree();
      clearServerMembers();
      return;
    }
    clearTree();
    void fetchTree(selectedServerId).catch(() => undefined);
    void fetchMembers(selectedServerId);
    void fetchPresence();
  }, [selectedServerId, clearTree, clearServerMembers, fetchTree, fetchMembers, fetchPresence]);

  useEffect(() => {
    if (!selectedServerId || !token) return;
    return connectAclUpdates(
      selectedServerId,
      token,
      () => {
        void fetchTree(selectedServerId).catch(() => undefined);
        void fetchMembers(selectedServerId);
      },
      () => undefined,
    );
  }, [fetchTree, fetchMembers, selectedServerId, token]);

  useEffect(() => {
    if (!token) return;
    const tick = () => {
      void sendHeartbeat(activeChatChannelId);
      void fetchPresence();
    };
    tick();
    const interval = window.setInterval(tick, 20_000);
    document.addEventListener("visibilitychange", tick);
    return () => {
      window.clearInterval(interval);
      document.removeEventListener("visibilitychange", tick);
    };
  }, [token, activeChatChannelId, sendHeartbeat, fetchPresence]);

  useEffect(() => {
    if (!token) return;
    const protocol = window.location.protocol === "https:" ? "wss:" : "ws:";
    const serverIds = serverIdsKey ? serverIdsKey.split(",").filter(Boolean) : [];
    const client = new Client({
      brokerURL: `${protocol}//${window.location.host}/ws?token=${encodeURIComponent(token)}`,
      reconnectDelay: 3000,
      heartbeatIncoming: 10_000,
      heartbeatOutgoing: 10_000,
      onConnect: () => {
        client.subscribe("/user/queue/notifications", (frame: IMessage) => {
          try {
            const payload = JSON.parse(frame.body) as { channelId: string; snippet: string };
            pushNotification(payload.channelId, payload.snippet);
            addUnreadMention(payload.channelId);
          } catch {
            // Ignore
          }
        });
        for (const sid of serverIds) {
          client.subscribe(`/topic/server.${sid}.activity`, (frame: IMessage) => {
            try {
              const packet = JSON.parse(frame.body) as {
                channelId?: string | number;
                payload?: { serverId?: string; senderId?: string; channelId?: string };
              };
              const chId = String(packet.payload?.channelId ?? packet.channelId ?? "");
              const sId = String(packet.payload?.serverId ?? sid);
              const senderId = String(packet.payload?.senderId ?? "");
              if (chId) {
                recordServerChannelActivity(sId, chId, senderId, myUserId);
              }
            } catch {
              // Ignore
            }
          });
        }
        if (myUserId) {
          client.subscribe(`/topic/user.${myUserId}.dm-activity`, (frame: IMessage) => {
            try {
              const packet = JSON.parse(frame.body) as {
                channelId?: string | number;
                payload?: { senderId?: string; channelId?: string };
              };
              const chId = String(packet.payload?.channelId ?? packet.channelId ?? "");
              const senderId = String(packet.payload?.senderId ?? "");
              if (chId) {
                recordDmActivity(chId, senderId, myUserId);
                void fetchDms();
              }
            } catch {
              // Ignore
            }
          });
        }
      },
    });
    client.activate();
    return () => {
      void client.deactivate();
    };
  }, [
    token,
    serverIdsKey,
    myUserId,
    pushNotification,
    addUnreadMention,
    recordServerChannelActivity,
    recordDmActivity,
    fetchDms,
  ]);

  useEffect(() => {
    if (!activeToast) return;
    const timer = window.setTimeout(() => clearToast(), 5000);
    return () => window.clearTimeout(timer);
  }, [activeToast, clearToast]);

  const handleStartDm = async (targetUserId: string) => {
    const dm = await openOrCreateDm(targetUserId);
    setDmMode(true);
    setActiveDm(dm);
    setRightPanel("dm-profile");
  };

  const defaultRightMode: RightPanelMode = dmMode ? "dm-profile" : "members";

  const signOut = () => {
    void useVoiceStore.getState().leaveVoice();
    logout();
    navigate("/login", { replace: true });
  };

  const refreshTree = async () => {
    if (selectedServerId) {
      await fetchTree(selectedServerId);
      await fetchMembers(selectedServerId);
    }
  };

  const userPanelFooter = (
    <div>
      <VoiceStatusBar
        onFocusVoiceChannel={(voiceChannelId) => {
          setDmMode(false);
          setSelectedChannelId(voiceChannelId);
        }}
      />
      <UserPanel
        activeChannelId={activeChatChannelId}
        onOpenProfile={() => setProfileOpen(true)}
        onSignOut={signOut}
      />
    </div>
  );

  return (
    <div className="flex h-screen min-h-[480px] flex-col overflow-hidden bg-[var(--bg-rail)] text-[#dbdee1]">
      {/* Top Discord / RustCord Window Title Bar */}
      <div className="flex h-8 shrink-0 items-center justify-between border-b border-white/[0.04] bg-[var(--bg-rail)] px-3 text-xs text-[#949ba4]">
        <div className="flex w-36 items-center gap-1.5">
          <button
            className="inline-flex items-center gap-1.5 rounded-md border border-white/[0.07] bg-white/[0.04] px-2 py-0.5 text-[11px] text-[#949ba4] transition hover:bg-white/[0.09] hover:text-white"
            onClick={() => setQuickSwitcherOpen(true)}
            title="Chuyển nhanh kênh / server / DM (Ctrl + K)"
            type="button"
          >
            <SearchIcon size={11} />
            <span>Nhảy nhanh</span>
            <kbd className="font-mono text-[9px] text-[#72767d]">Ctrl K</kbd>
          </button>
        </div>
        <div className="flex items-center gap-1.5 font-semibold text-[#dbdee1]">
          <span>{dmMode ? "Tin nhắn trực tiếp" : currentServer?.name ?? "Mini Discord"}</span>
        </div>
        <div className="flex w-36 items-center justify-end gap-2">
          {nodeInstanceId && (
            <span
              className="inline-flex items-center gap-1 rounded-full bg-emerald-500/15 px-2 py-0.5 text-[10px] font-semibold text-emerald-300"
              title="Backend Node phục vụ qua Nginx"
            >
              <span className="h-1.5 w-1.5 rounded-full bg-emerald-400" />
              {nodeInstanceId}
            </span>
          )}
        </div>
      </div>

      {/* Main 4-Column Discord Layout */}
      <main className="flex min-h-0 flex-1 overflow-hidden">
        <ServerRail
          dmActive={dmMode}
          error={serverError}
          loading={serverLoading}
          onCreate={() => setDialog("create-server")}
          onJoin={() => setDialog("join-server")}
          onReload={() => void fetchServers().catch(() => undefined)}
          onSelect={(serverId) => {
            setDmMode(false);
            setRightPanel("members");
            selectServer(serverId);
          }}
          onSelectDm={() => {
            setDmMode(true);
            setRightPanel("dm-profile");
            void fetchDms();
            void fetchDirectory();
          }}
          selectedId={selectedServerId}
          servers={servers}
          unreadByServer={unreadByServer}
          unreadDmTotal={unreadDmTotal}
        />

        {dmMode ? (
          <DmSidebar
            footer={userPanelFooter}
            onSelectDm={(dm) => {
              setActiveDm(dm);
              setRightPanel("dm-profile");
              markChannelRead(dm.channelId, null);
            }}
            onStartDmWithUser={handleStartDm}
            selectedDmChannelId={activeDm?.channelId ?? null}
            unreadDms={unreadDms}
          />
        ) : (
          <ChannelSidebar
            error={treeError}
            footer={userPanelFooter}
            loading={treeLoading}
            nodes={tree?.nodes ?? []}
            onCreateContent={(catId) => {
              setCreateTargetCategoryId(catId ?? null);
              setDialog("create-content");
            }}
            onCreateInvite={() => setDialog("invite")}
            onOpenAuditLog={() => setDialog("audit-log")}
            onEditCategory={(cat) => setEditingCategory(cat)}
            onEditChannel={(ch) => setEditingChannel(ch)}
            onOpenChannelPermissions={(ch) => setPermissionChannel(ch)}
            onReload={() => void refreshTree().catch(() => undefined)}
            onSelectChannel={(channel) => {
              setSelectedChannelId(channel.id);
              markChannelRead(channel.id, selectedServerId);
              if (channel.type === "VOICE" && token) {
                const me = useAuthStore.getState().user;
                const voice = useVoiceStore.getState();
                if (me && voice.activeChannelId !== channel.id) {
                  void voice.joinVoice(channel.id, channel.name, me.userId, me.displayName, token);
                }
              }
            }}
            selectedChannelId={selectedChannelId}
            server={currentServer}
            unreadChannels={unreadChannels}
            unreadMentions={unreadMentions}
          />
        )}

        <section className="flex min-w-0 flex-1 flex-col bg-[var(--bg-canvas)]">
          {/* Channel / DM Top Toolbar */}
          <header className="flex h-12 shrink-0 items-center justify-between gap-3 border-b border-white/[0.06] bg-[var(--bg-canvas)] px-4">
            <div className="flex min-w-0 items-center gap-2.5">
              {dmMode && activeDm ? (
                <>
                  <div className="relative shrink-0">
                    {dmPeerUser?.avatarUrl ? (
                      <img alt={dmPeerName} className="h-6 w-6 rounded-full object-cover" src={dmPeerUser.avatarUrl} />
                    ) : (
                      <span
                        className={`grid h-6 w-6 place-items-center rounded-full text-[11px] font-bold text-white ${avatarBgColor(
                          activeDm.peerUserId,
                        )}`}
                      >
                        {dmPeerName.slice(0, 1).toUpperCase()}
                      </span>
                    )}
                    <span
                      className={`absolute -bottom-0.5 -right-0.5 h-2.5 w-2.5 rounded-full border-2 border-[var(--bg-canvas)] ${STATUS_META[dmPeerStatus].dotClass}`}
                    />
                  </div>
                  <h2 className="truncate text-[15px] font-bold text-white">{dmPeerName}</h2>
                </>
              ) : activeChannel ? (
                <>
                  <span className="text-[#80848e]">
                    {activeChannel.type === "VOICE" ? (
                      <VolumeIcon size={18} />
                    ) : activeChannel.type === "ANNOUNCEMENT" ? (
                      <MegaphoneIcon size={18} />
                    ) : (
                      <HashIcon size={19} />
                    )}
                  </span>
                  <h2 className="truncate text-[15px] font-bold text-white">{activeChannel.name}</h2>
                  {activeChannel.locked && (
                    <span className="inline-flex items-center gap-1 rounded bg-amber-500/20 px-1.5 py-0.5 text-[10px] font-semibold text-amber-300">
                      <LockIcon size={11} /> Giới hạn quyền
                    </span>
                  )}
                </>
              ) : (
                <h2 className="truncate text-[15px] font-bold text-white">
                  {dmMode ? "Tin nhắn trực tiếp" : currentServer?.name ?? "Mini Discord"}
                </h2>
              )}
            </div>

            <div className="flex items-center gap-1.5">
              {!dmMode && currentServer?.admin && activeChannel && (
                <button
                  className="inline-flex items-center gap-1.5 rounded-md px-2.5 py-1 text-xs font-medium text-[#b5bac1] transition hover:bg-white/10 hover:text-white"
                  onClick={() => setPermissionChannel(activeChannel)}
                  title="Cấu hình quyền kênh"
                  type="button"
                >
                  <LockIcon size={13} />
                  <span>Quyền</span>
                </button>
              )}

              {activeChatChannelId && (
                <>
                  {/* Pinned Messages Button */}
                  <button
                    className={`grid h-8 w-8 place-items-center rounded-md transition ${
                      rightPanel === "pinned"
                        ? "bg-[var(--bg-hover)] text-white"
                        : "text-[#b5bac1] hover:bg-white/10 hover:text-white"
                    }`}
                    onClick={() => setRightPanel((p) => (p === "pinned" ? defaultRightMode : "pinned"))}
                    title="Tin nhắn đã ghim"
                    type="button"
                  >
                    <PinIcon size={17} />
                  </button>

                  {/* Inbox Button */}
                  <button
                    className={`relative grid h-8 w-8 place-items-center rounded-md transition ${
                      rightPanel === "inbox"
                        ? "bg-[var(--bg-hover)] text-white"
                        : "text-[#b5bac1] hover:bg-white/10 hover:text-white"
                    }`}
                    onClick={() => {
                      if (rightPanel === "inbox") {
                        setRightPanel(defaultRightMode);
                      } else {
                        markInboxRead();
                        setRightPanel("inbox");
                      }
                    }}
                    title="Hộp thư @Mentions"
                    type="button"
                  >
                    <BellIcon size={17} />
                    {unreadInboxCount > 0 && (
                      <span className="absolute -right-0.5 -top-0.5 grid h-4 min-w-4 place-items-center rounded-full bg-[#f23f43] px-1 text-[10px] font-bold text-white">
                        {unreadInboxCount}
                      </span>
                    )}
                  </button>

                  {/* Toggle Members / Profile Button */}
                  <button
                    className={`grid h-8 w-8 place-items-center rounded-md transition ${
                      rightPanel === defaultRightMode
                        ? "bg-[var(--bg-hover)] text-white"
                        : "text-[#b5bac1] hover:bg-white/10 hover:text-white"
                    }`}
                    onClick={() => setRightPanel((p) => (p === defaultRightMode ? null : defaultRightMode))}
                    title={dmMode ? "Ẩn/hiện hồ sơ người dùng" : "Ẩn/hiện danh sách thành viên"}
                    type="button"
                  >
                    <UsersIcon size={17} />
                  </button>

                  {/* Search Input matching Discord / RustCord */}
                  <form
                    className="relative hidden sm:block"
                    onSubmit={(e) => {
                      e.preventDefault();
                      setSubmittedSearch(headerSearchInput);
                      setRightPanel("search");
                    }}
                  >
                    <input
                      className="w-44 rounded-md border border-white/[0.08] bg-[var(--bg-rail)] py-1 pl-2.5 pr-7 text-xs text-[#f2f3f5] placeholder-[#72767d] outline-none transition-all focus:w-56 focus:border-[var(--accent)]"
                      onChange={(e) => setHeaderSearchInput(e.target.value)}
                      placeholder={dmMode ? `Tìm kiếm ${dmPeerName}` : `Tìm kiếm ${currentServer?.name ?? ""}`}
                      value={headerSearchInput}
                    />
                    <SearchIcon
                      className="pointer-events-none absolute right-2 top-1/2 -translate-y-1/2 text-[#72767d]"
                      size={13}
                    />
                  </form>
                </>
              )}
            </div>
          </header>

          {activeChatChannelId && !treeError ? (
            <div className="flex min-h-0 flex-1">
              {!dmMode && activeChannel?.type === "VOICE" ? (
                <VoiceRoomPanel channelId={activeChannel.id} channelName={activeChannel.name} />
              ) : (
                <ChatPanel
                  channelId={activeChatChannelId}
                  channelName={dmMode ? dmPeerName : activeChannel?.name ?? ""}
                  isDm={dmMode}
                />
              )}
              {rightPanel && (
                <EngagementPanel
                  channelId={activeChatChannelId}
                  dmPeerUserId={dmMode ? activeDm?.peerUserId : null}
                  initialSearchQuery={submittedSearch}
                  isServerAdmin={!dmMode && !!currentServer?.admin}
                  mode={rightPanel}
                  onCloseDrawer={() => setRightPanel(defaultRightMode)}
                  onStartDm={(uid) => void handleStartDm(uid)}
                  serverId={dmMode ? null : selectedServerId}
                />
              )}
            </div>
          ) : (
            <div className="flex flex-1 items-center justify-center p-8">
              <div className="max-w-md text-center">
                <div className="mx-auto mb-5 grid h-20 w-20 place-items-center rounded-3xl bg-[#222327] text-3xl text-[#5865f2]">
                  {dmMode ? "💬" : "✦"}
                </div>
                <h3 className="text-2xl font-bold text-white">
                  {dmMode
                    ? "Tin nhắn trực tiếp"
                    : currentServer
                      ? `Chào mừng đến ${currentServer.name}`
                      : "Chọn một server để bắt đầu"}
                </h3>
                <p className="mt-3 text-sm leading-6 text-[#949ba4]">
                  {dmMode
                    ? "Chọn một người ở cột bên trái hoặc bấm dấu + để bắt đầu nhắn tin riêng 1-1."
                    : "Chọn một kênh ở thanh bên trái, tạo server mới hoặc tham gia bằng mã mời 6 ký tự."}
                </p>
              </div>
            </div>
          )}
        </section>
      </main>

      {activeToast && (
        <div className="fixed bottom-5 right-5 z-50 w-80 rounded-lg border border-[#5865f2]/40 bg-[#121214] p-3.5 shadow-2xl">
          <div className="flex items-center justify-between text-xs font-bold text-[#c9cdfb]">
            <span>🔔 Bạn vừa được @mention</span>
            <button className="text-[#949ba4] hover:text-white" onClick={clearToast} type="button">
              ✕
            </button>
          </div>
          <p className="mt-1 line-clamp-2 text-xs text-[#dbdee1]">{activeToast.snippet}</p>
        </div>
      )}

      {dialog === "create-server" && <CreateServerDialog onClose={() => setDialog(null)} />}
      {dialog === "join-server" && <JoinServerDialog onClose={() => setDialog(null)} />}
      {dialog === "create-content" && selectedServerId && (
        <CreateContentDialog
          initialCategoryId={createTargetCategoryId}
          onClose={() => {
            setDialog(null);
            setCreateTargetCategoryId(null);
          }}
          onCreated={refreshTree}
          serverId={selectedServerId}
        />
      )}
      {dialog === "invite" && selectedServerId && (
        <InviteDialog onClose={() => setDialog(null)} serverId={selectedServerId} />
      )}
      {dialog === "audit-log" && selectedServerId && (
        <AuditLogDialog onClose={() => setDialog(null)} serverId={selectedServerId} />
      )}
      {editingCategory && (
        <EditCategoryDialog
          category={editingCategory}
          onClose={() => setEditingCategory(null)}
          onSaved={refreshTree}
        />
      )}
      {editingChannel && (
        <EditChannelDialog
          channel={editingChannel}
          onClose={() => setEditingChannel(null)}
          onDeleted={async () => {
            if (selectedChannelId === editingChannel.id) {
              setSelectedChannelId(null);
            }
            await refreshTree();
          }}
          onSaved={refreshTree}
        />
      )}
      {permissionChannel && (
        <PermissionDialog
          channel={permissionChannel}
          onClose={() => setPermissionChannel(null)}
          onSaved={refreshTree}
          roles={roles}
        />
      )}
      {profileOpen && <ProfileDialog onClose={() => setProfileOpen(false)} />}
      {quickSwitcherOpen && (
        <QuickSwitcher
          channels={tree?.nodes ?? []}
          onClose={() => setQuickSwitcherOpen(false)}
          onSelectChannel={(chId) => {
            setDmMode(false);
            setSelectedChannelId(chId);
          }}
          onSelectServer={(srvId) => {
            setDmMode(false);
            setRightPanel("members");
            selectServer(srvId);
          }}
          onStartDm={(uid) => void handleStartDm(uid)}
          servers={servers}
        />
      )}
    </div>
  );
}
