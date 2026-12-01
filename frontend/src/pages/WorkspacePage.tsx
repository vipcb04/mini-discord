import { Client, type IMessage } from "@stomp/stompjs";
import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { ChannelSidebar } from "../components/ChannelSidebar";
import { ChatPanel } from "../components/ChatPanel";
import { Dialog } from "../components/Dialog";
import { EngagementPanel, type RightPanelMode } from "../components/EngagementPanel";
import { PermissionDialog } from "../components/PermissionDialog";
import { ProfileDialog } from "../components/ProfileDialog";
import { ServerRail } from "../components/ServerRail";
import { UserPanel } from "../components/UserPanel";
import { errorMessage, http } from "../lib/api/http";
import { connectAclUpdates } from "../lib/ws/aclClient";
import { useAuthStore } from "../stores/authStore";
import { useChannelTreeStore } from "../stores/channelTreeStore";
import { useEngagementUiStore } from "../stores/engagementUiStore";
import { useMessageStore } from "../stores/messageStore";
import { useServerStore } from "../stores/serverStore";
import type {
  ChannelNodeDto,
  ChannelType,
  CreateCategoryRequest,
  CreateChannelRequest,
  InviteResponse,
} from "../types/workspace";

type DialogMode = "create-server" | "join-server" | "create-content" | "invite" | null;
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
  onClose,
  onCreated,
}: {
  serverId: string;
  onClose: () => void;
  onCreated: () => Promise<void>;
}) {
  const [mode, setMode] = useState<ContentMode>("category");
  const [categoryId, setCategoryId] = useState("");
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
                <option value="TEXT">Text</option>
                <option value="ANNOUNCEMENT">Announcement</option>
                <option value="READ_ONLY">Read-only</option>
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
  const addUnreadMention = useMessageStore((state) => state.addUnreadMention);

  const fetchMembers = useEngagementUiStore((s) => s.fetchMembers);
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

  const [dialog, setDialog] = useState<DialogMode>(null);
  const [selectedChannelId, setSelectedChannelId] = useState<string | null>(null);
  const [permissionChannel, setPermissionChannel] = useState<ChannelNodeDto | null>(null);
  const [profileOpen, setProfileOpen] = useState(false);
  const [rightPanel, setRightPanel] = useState<RightPanelMode>("members");
  const [headerSearchInput, setHeaderSearchInput] = useState("");
  const [submittedSearch, setSubmittedSearch] = useState("");

  const currentServer = servers.find((server) => server.id === selectedServerId) ?? null;
  const activeChannel = useMemo(
    () => findChannel(tree?.nodes ?? [], selectedChannelId),
    [tree, selectedChannelId],
  );

  useEffect(() => {
    void fetchServers().catch(() => undefined);
    void fetchNodeHealth();
  }, [fetchServers, fetchNodeHealth]);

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

  // ACL Realtime updates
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

  // Presence Heartbeat & Member Presence Poll
  useEffect(() => {
    if (!token) return;
    const tick = () => {
      void sendHeartbeat(selectedChannelId);
      void fetchPresence();
    };
    tick();
    const interval = window.setInterval(tick, 20_000);
    document.addEventListener("visibilitychange", tick);
    return () => {
      window.clearInterval(interval);
      document.removeEventListener("visibilitychange", tick);
    };
  }, [token, selectedChannelId, sendHeartbeat, fetchPresence]);

  // Personal @mention Notification WS
  useEffect(() => {
    if (!token) return;
    const protocol = window.location.protocol === "https:" ? "wss:" : "ws:";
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
            // Ignore malformed notification
          }
        });
      },
    });
    client.activate();
    return () => {
      void client.deactivate();
    };
  }, [token, pushNotification, addUnreadMention]);

  useEffect(() => {
    if (!activeToast) return;
    const timer = window.setTimeout(() => clearToast(), 5000);
    return () => window.clearTimeout(timer);
  }, [activeToast, clearToast]);

  const signOut = () => {
    logout();
    navigate("/login", { replace: true });
  };

  const refreshTree = async () => {
    if (selectedServerId) {
      await fetchTree(selectedServerId);
      await fetchMembers(selectedServerId);
    }
  };

  return (
    <main className="flex h-screen min-h-[480px] overflow-hidden bg-[#313338] text-[#dbdee1]">
      {/* Column 1: Server Rail (#1E1F22) */}
      <ServerRail
        error={serverError}
        loading={serverLoading}
        onCreate={() => setDialog("create-server")}
        onJoin={() => setDialog("join-server")}
        onReload={() => void fetchServers().catch(() => undefined)}
        onSelect={selectServer}
        selectedId={selectedServerId}
        servers={servers}
      />

      {/* Column 2: Channel Sidebar (#2B2D31) + Bottom User Panel (#232428) */}
      <ChannelSidebar
        error={treeError}
        footer={
          <UserPanel
            activeChannelId={selectedChannelId}
            onOpenProfile={() => setProfileOpen(true)}
            onSignOut={signOut}
          />
        }
        loading={treeLoading}
        nodes={tree?.nodes ?? []}
        onCreateContent={() => setDialog("create-content")}
        onCreateInvite={() => setDialog("invite")}
        onReload={() => void refreshTree().catch(() => undefined)}
        onSelectChannel={(channel) => setSelectedChannelId(channel.id)}
        selectedChannelId={selectedChannelId}
        server={currentServer}
        unreadMentions={unreadMentions}
      />

      {/* Column 3 & 4: Main Chat + Right Members/Search/Inbox Drawer */}
      <section className="flex min-w-0 flex-1 flex-col bg-[#313338]">
        {/* Discord Top Header (#313338) */}
        <header className="flex h-12 shrink-0 items-center justify-between gap-3 border-b border-black/30 px-4 shadow-sm">
          <div className="flex min-w-0 items-center gap-2.5">
            {activeChannel ? (
              <>
                <span className="text-xl font-semibold text-[#80848e]">
                  {activeChannel.type === "ANNOUNCEMENT" ? "📢" : "#"}
                </span>
                <h2 className="truncate text-[15px] font-bold text-white">{activeChannel.name}</h2>
                {activeChannel.locked && (
                  <span className="rounded bg-amber-500/20 px-1.5 py-0.5 text-[10px] font-semibold text-amber-300">
                    Giới hạn quyền
                  </span>
                )}
              </>
            ) : (
              <h2 className="truncate text-[15px] font-bold text-white">
                {currentServer?.name ?? "Mini Discord"}
              </h2>
            )}
          </div>

          <div className="flex items-center gap-2">
            {/* Live Multi-Node Indicator (for Failover Demo!) */}
            {nodeInstanceId && (
              <span
                className="hidden items-center gap-1.5 rounded-full border border-emerald-500/30 bg-emerald-500/10 px-2.5 py-0.5 text-[11px] font-semibold text-emerald-300 sm:inline-flex"
                title="Backend Instance hiện đang phục vụ qua Nginx Load Balancer"
              >
                <span className="h-1.5 w-1.5 rounded-full bg-emerald-400" />
                {nodeInstanceId}
              </span>
            )}

            {currentServer?.admin && activeChannel && (
              <button
                className="rounded px-2.5 py-1 text-xs font-medium text-[#b5bac1] hover:bg-white/10 hover:text-white"
                onClick={() => setPermissionChannel(activeChannel)}
                title="Cấu hình quyền kênh"
                type="button"
              >
                🔒 Quyền
              </button>
            )}

            {activeChannel && (
              <>
                {/* Inbox (@Mentions) Button */}
                <button
                  className={`relative grid h-8 w-8 place-items-center rounded text-base transition ${
                    rightPanel === "inbox"
                      ? "bg-[#404249] text-white"
                      : "text-[#b5bac1] hover:bg-white/10 hover:text-white"
                  }`}
                  onClick={() => {
                    if (rightPanel === "inbox") {
                      setRightPanel("members");
                    } else {
                      markInboxRead();
                      setRightPanel("inbox");
                    }
                  }}
                  title="Hộp thư @Mentions"
                  type="button"
                >
                  🔔
                  {unreadInboxCount > 0 && (
                    <span className="absolute -right-0.5 -top-0.5 grid h-4 min-w-4 place-items-center rounded-full bg-[#f23f43] px-1 text-[10px] font-bold text-white">
                      {unreadInboxCount}
                    </span>
                  )}
                </button>

                {/* Toggle Members Sidebar Button */}
                <button
                  className={`grid h-8 w-8 place-items-center rounded text-base transition ${
                    rightPanel === "members"
                      ? "bg-[#404249] text-white"
                      : "text-[#b5bac1] hover:bg-white/10 hover:text-white"
                  }`}
                  onClick={() => setRightPanel((prev) => (prev === "members" ? null : "members"))}
                  title="Ẩn/hiện danh sách thành viên"
                  type="button"
                >
                  👥
                </button>

                {/* Discord Header Search Input */}
                <form
                  className="hidden sm:block"
                  onSubmit={(e) => {
                    e.preventDefault();
                    setSubmittedSearch(headerSearchInput);
                    setRightPanel("search");
                  }}
                >
                  <input
                    className="w-40 rounded bg-[#1e1f22] px-2.5 py-1 text-xs text-[#f2f3f5] placeholder-[#949ba4] outline-none transition focus:w-56 focus:ring-1 focus:ring-[#5865f2]"
                    onChange={(e) => setHeaderSearchInput(e.target.value)}
                    placeholder="Tìm kiếm..."
                    value={headerSearchInput}
                  />
                </form>
              </>
            )}
          </div>
        </header>

        {activeChannel && !treeError ? (
          <div className="flex min-h-0 flex-1">
            <ChatPanel channel={activeChannel} />
            {rightPanel && (
              <EngagementPanel
                channelId={activeChannel.id}
                initialSearchQuery={submittedSearch}
                mode={rightPanel}
                onCloseDrawer={() => setRightPanel("members")}
              />
            )}
          </div>
        ) : (
          <div className="flex flex-1 items-center justify-center p-8">
            {treeError ? (
              <div className="max-w-md rounded-xl border border-red-400/20 bg-red-500/10 p-6 text-center">
                <h3 className="font-semibold text-red-200">Không tải được workspace</h3>
                <p className="mt-2 text-sm text-red-100/80">{treeError}</p>
                <button className="secondary-button mt-4" onClick={() => void refreshTree().catch(() => undefined)}>Thử lại</button>
              </div>
            ) : (
              <div className="max-w-md text-center">
                <div className="mx-auto mb-5 grid h-20 w-20 place-items-center rounded-3xl bg-[#2b2d31] text-3xl text-[#5865f2]">✦</div>
                <h3 className="text-2xl font-bold text-white">
                  {currentServer ? `Chào mừng đến ${currentServer.name}` : "Chọn một server để bắt đầu"}
                </h3>
                <p className="mt-3 text-sm leading-6 text-[#949ba4]">
                  Chọn một kênh ở thanh bên trái, tạo server mới hoặc tham gia bằng mã mời 6 ký tự.
                </p>
              </div>
            )}
          </div>
        )}
      </section>

      {/* Floating Real-time @Mention Toast */}
      {activeToast && (
        <div className="fixed bottom-5 right-5 z-50 w-80 rounded-lg border border-[#5865f2]/40 bg-[#1e1f22] p-3.5 shadow-2xl">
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
          onClose={() => setDialog(null)}
          onCreated={refreshTree}
          serverId={selectedServerId}
        />
      )}
      {dialog === "invite" && selectedServerId && (
        <InviteDialog onClose={() => setDialog(null)} serverId={selectedServerId} />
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
    </main>
  );
}
