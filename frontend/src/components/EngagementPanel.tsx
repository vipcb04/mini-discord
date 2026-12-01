import { useEffect, useState } from "react";
import { http } from "../lib/api/http";
import { connectNotifications } from "../lib/ws/notificationsClient";
import { useEngagementStore } from "../stores/engagementStore";

type PresenceStatus = "ONLINE" | "IDLE" | "DND" | "OFFLINE";
interface PresenceMember {
  userId: string;
  displayName: string;
  status: PresenceStatus;
}

export function EngagementPanel({
  userId,
  serverId,
  token,
}: {
  userId: string;
  serverId: string | null;
  token: string;
}) {
  const [status, setStatus] = useState<PresenceStatus>("ONLINE");
  const [members, setMembers] = useState<PresenceMember[]>([]);
  const [error, setError] = useState<string | null>(null);
  const mentionCount = useEngagementStore((state) => state.mentionCount);
  const toasts = useEngagementStore((state) => state.toasts);
  const setMentionCount = useEngagementStore((state) => state.setMentionCount);
  const setUnreadChannels = useEngagementStore((state) => state.setUnreadChannels);
  const setChannelMentions = useEngagementStore((state) => state.setChannelMentions);
  const setServerMentions = useEngagementStore((state) => state.setServerMentions);
  const clearMentionsStore = useEngagementStore((state) => state.clearMentions);
  const receiveNotification = useEngagementStore((state) => state.receiveNotification);
  const dismissToast = useEngagementStore((state) => state.dismissToast);

  useEffect(() => {
    let active = true;
    const heartbeat = async () => {
      try {
        if (status === "OFFLINE") {
          await http.delete(`/presence/${userId}`);
        } else {
          await http.put(`/presence/${userId}`, { status });
        }
      } catch {
        if (active) setError("Không thể cập nhật Presence. Kiểm tra kết nối backend.");
      }
    };
    void heartbeat();
    if (status === "OFFLINE") return () => { active = false; };
    const timer = window.setInterval(() => void heartbeat(), 20_000);
    return () => {
      active = false;
      window.clearInterval(timer);
    };
  }, [status, userId]);

  useEffect(() => {
    if (!serverId) {
      setMembers([]);
      return;
    }
    let active = true;
    const refresh = async () => {
      try {
        const response = await http.get<{ data: PresenceMember[] }>(`/presence/servers/${serverId}`);
        if (active) setMembers(response.data.data);
      } catch {
        if (active) setError("Không tải được danh sách Presence của server.");
      }
    };
    void refresh();
    const timer = window.setInterval(() => void refresh(), 15_000);
    return () => {
      active = false;
      window.clearInterval(timer);
    };
  }, [serverId]);

  useEffect(() => {
    let active = true;
    const refreshMentionCount = async () => {
      try {
        const response = await http.get<{
          data: {
            mentionCount: number;
            unreadChannels: Record<string, number>;
            channelMentions: Record<string, number>;
            serverMentions: Record<string, number>;
          };
        }>("/presence/notifications");
        if (active) {
          setMentionCount(response.data.data.mentionCount);
          setUnreadChannels(response.data.data.unreadChannels);
          setChannelMentions(response.data.data.channelMentions);
          setServerMentions(response.data.data.serverMentions);
        }
      } catch {
        if (active) setError("Không tải được số thông báo @mention.");
      }
    };
    void refreshMentionCount();
    const timer = window.setInterval(() => void refreshMentionCount(), 15_000);
    const disconnect = connectNotifications(token, receiveNotification);
    return () => {
      active = false;
      window.clearInterval(timer);
      disconnect();
    };
  }, [receiveNotification, setMentionCount, setUnreadChannels, setChannelMentions, setServerMentions, token]);

  const changeStatus = async (next: PresenceStatus) => {
    const previous = status;
    setError(null);
    setStatus(next);
    try {
      if (next === "OFFLINE") await http.delete(`/presence/${userId}`);
      else await http.put(`/presence/${userId}`, { status: next });
    } catch (requestError) {
      setStatus(previous);
      setError(requestError instanceof Error ? requestError.message : "Không đổi được trạng thái.");
    }
  };

  const clearMentions = async () => {
    setError(null);
    try {
      await http.post("/presence/notifications/read");
      clearMentionsStore();
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : "Không xóa được thông báo.");
    }
  };

  const groups: PresenceStatus[] = ["ONLINE", "IDLE", "DND", "OFFLINE"];
  return (
    <aside className="relative w-64 shrink-0 border-l border-black/30 bg-panel/30 px-4 py-4">
      <div className="flex items-center justify-between">
        <h3 className="text-sm font-bold text-white">Thành viên · {members.length}</h3>
        <button
          className="relative grid h-8 w-8 place-items-center rounded-full bg-black/20 text-sm"
          onClick={() => void clearMentions()}
          title="Đánh dấu đã đọc @mention"
          type="button"
        >
          🔔
          {mentionCount > 0 && (
            <span className="absolute -right-1 -top-1 grid h-4 min-w-4 place-items-center rounded-full bg-red-500 px-1 text-[10px] text-white">
              {mentionCount}
            </span>
          )}
        </button>
      </div>
      <label className="mt-4 block text-xs text-muted">
        Trạng thái của bạn
        <select
          className="field mt-2"
          onChange={(event) => void changeStatus(event.target.value as PresenceStatus)}
          value={status}
        >
          <option value="ONLINE">Online</option>
          <option value="IDLE">Idle</option>
          <option value="DND">Do Not Disturb</option>
          <option value="OFFLINE">Offline</option>
        </select>
      </label>

      <div className="mt-5 max-h-[45vh] space-y-4 overflow-y-auto">
        {groups.map((group) => {
          const users = members.filter((member) => member.status === group);
          if (users.length === 0) return null;
          return (
            <section key={group}>
              <h4 className="mb-1 text-[11px] font-bold uppercase tracking-wide text-muted">
                {group} — {users.length}
              </h4>
              {users.map((member) => (
                <p className="flex items-center gap-2 truncate py-1 text-sm text-slate-300" key={member.userId}>
                  <span className={`h-2 w-2 rounded-full ${
                    group === "ONLINE" ? "bg-emerald-400" :
                    group === "IDLE" ? "bg-amber-300" :
                    group === "DND" ? "bg-red-400" : "bg-slate-500"
                  }`} />
                  {member.displayName}
                  {member.userId === userId && <span className="text-xs text-muted">(bạn)</span>}
                </p>
              ))}
            </section>
          );
        })}
      </div>

      {error && <p className="mt-3 text-xs text-red-300">{error}</p>}
      <div aria-live="polite" className="absolute bottom-4 right-4 z-20 flex w-72 flex-col gap-2">
        {toasts.map((toast) => (
          <div className="rounded-lg border border-indigo-400/30 bg-[#202238] p-3 shadow-xl" key={toast.id}>
            <div className="flex items-start justify-between gap-2">
              <p className="text-sm text-slate-100">{toast.text}</p>
              <button
                aria-label="Đóng thông báo"
                className="text-muted hover:text-white"
                onClick={() => dismissToast(toast.id)}
                type="button"
              >
                ×
              </button>
            </div>
          </div>
        ))}
      </div>
    </aside>
  );
}
