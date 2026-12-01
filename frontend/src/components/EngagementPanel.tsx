import { useCallback, useEffect, useMemo, useState } from "react";
import { Client, type IMessage } from "@stomp/stompjs";
import { errorMessage, http } from "../lib/api/http";
import { useAuthStore } from "../stores/authStore";
import { useMessageStore } from "../stores/messageStore";
import type { ApiEnvelope } from "../types/messaging";

type PresenceStatus = "ONLINE" | "IDLE" | "DO_NOT_DISTURB" | "OFFLINE";

interface PresenceSnapshot {
  userId: string;
  status: PresenceStatus;
  channelId: string | null;
}

interface SearchResult {
  messageId: string;
  channelId: string;
  senderId: string;
  content: string;
  createdAt: string;
  hasAttachments: boolean;
}

interface UploadedAttachment {
  id: string;
  fileName: string;
  contentType: string;
  publicUrl: string;
}

const STATUS_LABELS: Record<PresenceStatus, string> = {
  ONLINE: "Online",
  IDLE: "Idle",
  DO_NOT_DISTURB: "Do Not Disturb",
  OFFLINE: "Offline",
};

export function EngagementPanel({ channelId }: { channelId: string }) {
  const token = useAuthStore((state) => state.token);
  const user = useAuthStore((state) => state.user);
  const sendMessage = useMessageStore((state) => state.sendMessage);
  const addUnreadMention = useMessageStore((state) => state.addUnreadMention);
  const [status, setStatus] = useState<PresenceStatus>("ONLINE");
  const [members, setMembers] = useState<PresenceSnapshot[]>([]);
  const [notifications, setNotifications] = useState<Array<{ channelId: string; snippet: string }>>([]);
  const [toast, setToast] = useState<{ channelId: string; snippet: string } | null>(null);
  const [query, setQuery] = useState("");
  const [senderId, setSenderId] = useState("");
  const [attachmentFilter, setAttachmentFilter] = useState("");
  const [results, setResults] = useState<SearchResult[]>([]);
  const [file, setFile] = useState<File | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const refreshMembers = useCallback(async () => {
    try {
      const response = await http.get<ApiEnvelope<PresenceSnapshot[]>>("/engagement/presence");
      setMembers(response.data.data);
    } catch (requestError) {
      setError(errorMessage(requestError));
    }
  }, []);

  const heartbeat = useCallback(async (nextStatus: PresenceStatus) => {
    try {
      await http.post("/engagement/presence/heartbeat", { status: nextStatus, channelId });
    } catch (requestError) {
      setError(errorMessage(requestError));
    }
  }, [channelId]);

  useEffect(() => {
    const reportPresence = () => {
      void heartbeat(document.hidden ? "OFFLINE" : status);
    };
    reportPresence();
    const interval = window.setInterval(reportPresence, 20_000);
    document.addEventListener("visibilitychange", reportPresence);
    return () => {
      window.clearInterval(interval);
      document.removeEventListener("visibilitychange", reportPresence);
    };
  }, [heartbeat, status]);

  useEffect(() => {
    void refreshMembers();
    const interval = window.setInterval(() => void refreshMembers(), 20_000);
    return () => window.clearInterval(interval);
  }, [refreshMembers]);

  useEffect(() => {
    if (!token) return;
    const protocol = window.location.protocol === "https:" ? "wss:" : "ws:";
    const client = new Client({
      brokerURL: `${protocol}//${window.location.host}/ws?token=${encodeURIComponent(token)}`,
      reconnectDelay: 2000,
      heartbeatIncoming: 10_000,
      heartbeatOutgoing: 10_000,
      onConnect: () => {
        client.subscribe("/user/queue/notifications", (frame: IMessage) => {
          try {
            const notification = JSON.parse(frame.body) as { channelId: string; snippet: string };
            setNotifications((current) => [notification, ...current].slice(0, 10));
            setToast(notification);
            addUnreadMention(notification.channelId);
          } catch {
            setError("Không đọc được thông báo realtime.");
          }
        });
      },
    });
    client.activate();
    return () => {
      void client.deactivate();
    };
  }, [addUnreadMention, token]);

  useEffect(() => {
    if (!toast) return;
    const timeout = window.setTimeout(() => setToast(null), 5000);
    return () => window.clearTimeout(timeout);
  }, [toast]);

  const groupedMembers = useMemo(() => ({
    ONLINE: members.filter((member) => member.status === "ONLINE"),
    IDLE: members.filter((member) => member.status === "IDLE"),
    DO_NOT_DISTURB: members.filter((member) => member.status === "DO_NOT_DISTURB"),
    OFFLINE: members.filter((member) => member.status === "OFFLINE"),
  }), [members]);

  const search = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      const response = await http.get<ApiEnvelope<SearchResult[]>>("/engagement/search/messages", {
        params: {
          q: query.trim() || undefined,
          senderId: senderId.trim() || undefined,
          channelId,
          hasAttachments: attachmentFilter === "" ? undefined : attachmentFilter === "yes",
        },
      });
      setResults(response.data.data);
    } catch (requestError) {
      setError(errorMessage(requestError));
    } finally {
      setBusy(false);
    }
  };

  const uploadAndSend = async () => {
    if (!file) return;
    setBusy(true);
    setError(null);
    try {
      const form = new FormData();
      form.append("file", file);
      form.append("channelId", channelId);
      const response = await http.post<ApiEnvelope<UploadedAttachment>>(
        "/engagement/attachments",
        form,
        { headers: { "Content-Type": "multipart/form-data" } },
      );
      const attachment = response.data.data;
      const messageId = await sendMessage(channelId, `[[IMAGE:${attachment.id}|${attachment.publicUrl}]]`);
      if (messageId) {
        await http.post(`/engagement/attachments/${attachment.id}/link/${messageId}`);
        setFile(null);
        await refreshMembers();
      }
    } catch (requestError) {
      setError(errorMessage(requestError));
    } finally {
      setBusy(false);
    }
  };

  const chooseStatus = (nextStatus: PresenceStatus) => {
    setStatus(nextStatus);
    if (!document.hidden) void heartbeat(nextStatus);
  };

  return (
    <aside className="flex w-72 shrink-0 flex-col gap-4 overflow-y-auto border-l border-black/30 bg-[#1e1f22] p-4">
      {toast && (
        <div
          aria-live="polite"
          className="fixed right-6 top-20 z-50 max-w-sm rounded-lg border border-indigo-400/30 bg-[#23242a] p-4 shadow-xl"
          role="status"
        >
          <p className="text-sm font-bold text-indigo-200">Bạn được nhắc đến</p>
          <p className="mt-1 break-words text-xs text-slate-200">
            Kênh #{toast.channelId}: {toast.snippet}
          </p>
        </div>
      )}
      <section>
        <h3 className="mb-2 text-xs font-bold uppercase tracking-wide text-muted">Trạng thái hiện diện</h3>
        <select
          aria-label="Trạng thái hiện diện"
          className="field py-2 text-sm"
          onChange={(event) => chooseStatus(event.target.value as PresenceStatus)}
          value={status}
        >
          <option value="ONLINE">Online</option>
          <option value="IDLE">Idle</option>
          <option value="DO_NOT_DISTURB">Do Not Disturb</option>
          <option value="OFFLINE">Offline</option>
        </select>
      </section>

      <section>
        <h3 className="mb-2 text-xs font-bold uppercase tracking-wide text-muted">
          Thành viên ({members.length})
        </h3>
        <div className="space-y-2">
          {(Object.keys(groupedMembers) as PresenceStatus[]).map((group) => (
            <div key={group}>
              <p className="mb-1 text-[11px] font-semibold text-muted">
                {STATUS_LABELS[group]} — {groupedMembers[group].length}
              </p>
              {groupedMembers[group].map((member) => (
                <p className="truncate py-0.5 text-xs text-slate-200" key={member.userId}>
                  {member.userId === user?.userId ? "Bạn" : `User #${member.userId}`}
                </p>
              ))}
            </div>
          ))}
        </div>
      </section>

      <section>
        <h3 className="mb-2 text-xs font-bold uppercase tracking-wide text-muted">
          @Mentions {notifications.length > 0 && <span className="text-indigo-300">({notifications.length})</span>}
        </h3>
        {notifications.length === 0 ? (
          <p className="text-xs text-muted">Chưa có thông báo mới.</p>
        ) : (
          <ul className="space-y-2">
            {notifications.map((notification, index) => (
              <li className="rounded-md border border-indigo-400/20 bg-indigo-500/10 p-2 text-xs" key={`${notification.channelId}-${index}`}>
                <p className="font-semibold text-indigo-200">Kênh #{notification.channelId}</p>
                <p className="mt-1 break-words text-slate-300">{notification.snippet}</p>
              </li>
            ))}
          </ul>
        )}
      </section>

      <section>
        <h3 className="mb-2 text-xs font-bold uppercase tracking-wide text-muted">Tìm kiếm tin nhắn</h3>
        <form className="space-y-2" onSubmit={(event) => void search(event)}>
          <input className="field py-2 text-xs" onChange={(event) => setQuery(event.target.value)} placeholder="Từ khóa" value={query} />
          <input className="field py-2 text-xs" inputMode="numeric" onChange={(event) => setSenderId(event.target.value)} placeholder="ID người gửi (tùy chọn)" value={senderId} />
          <select className="field py-2 text-xs" onChange={(event) => setAttachmentFilter(event.target.value)} value={attachmentFilter}>
            <option value="">Tệp đính kèm: bất kỳ</option>
            <option value="yes">Có ảnh</option>
            <option value="no">Không có ảnh</option>
          </select>
          <button className="secondary-button w-full py-2 text-xs" disabled={busy} type="submit">
            {busy ? "Đang xử lý..." : "Tìm trong kênh này"}
          </button>
        </form>
        <ul className="mt-2 max-h-52 space-y-2 overflow-y-auto">
          {results.map((result) => (
            <li className="rounded-md bg-black/20 p-2 text-xs" key={result.messageId}>
              <p className="line-clamp-3 break-words text-slate-200">{result.content}</p>
              <p className="mt-1 text-[10px] text-muted">
                User #{result.senderId} · {new Date(result.createdAt).toLocaleString("vi-VN")}
                {result.hasAttachments ? " · Có ảnh" : ""}
              </p>
            </li>
          ))}
        </ul>
      </section>

      <section>
        <h3 className="mb-2 text-xs font-bold uppercase tracking-wide text-muted">Đính kèm ảnh</h3>
        <input
          accept="image/jpeg,image/png,image/gif,image/webp"
          className="block w-full text-xs text-muted file:mr-2 file:rounded file:border-0 file:bg-white/10 file:px-2 file:py-1 file:text-slate-200"
          onChange={(event) => setFile(event.target.files?.[0] ?? null)}
          type="file"
        />
        <button className="primary-button mt-2 w-full py-2 text-xs" disabled={!file || busy} onClick={() => void uploadAndSend()} type="button">
          Tải ảnh và gửi vào kênh
        </button>
      </section>
      {error && <p className="rounded-md bg-red-500/10 p-2 text-xs text-red-200">{error}</p>}
    </aside>
  );
}
