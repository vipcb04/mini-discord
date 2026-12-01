import { useEffect, useRef, useState } from "react";
import { connectChannelChat } from "../lib/ws/chatClient";
import { errorMessage, http } from "../lib/api/http";
import { useAuthStore } from "../stores/authStore";
import { useEngagementStore } from "../stores/engagementStore";
import { useMessageStore } from "../stores/messageStore";
import type { AttachmentDto, ChatMessageDto } from "../types/messaging";
import type { ChannelNodeDto } from "../types/workspace";

const QUICK_EMOJIS = ["👍", "❤️"] as const;

function DecoratedContent({ text }: { text: string }) {
  const [revealed, setRevealed] = useState<Record<number, boolean>>({});
  const tokens = text.split(/(\[\[SPOILER:.*?\]\]|\[\[MENTION:\d+\]\])/g);

  return (
    <p className="mt-1 whitespace-pre-wrap break-words text-sm leading-6 text-slate-200">
      {tokens.map((part, idx) => {
        if (part.startsWith("[[SPOILER:") && part.endsWith("]]")) {
          const secret = part.slice(10, -2);
          const isShown = !!revealed[idx];
          return (
            <button
              className={`mx-0.5 rounded px-1.5 py-0.5 text-xs transition ${
                isShown
                  ? "bg-slate-700 text-slate-100"
                  : "bg-slate-900 text-transparent hover:bg-slate-800"
              }`}
              key={idx}
              onClick={() => setRevealed((prev) => ({ ...prev, [idx]: !prev[idx] }))}
              title={isShown ? "Ẩn spoiler" : "Bấm để xem spoiler"}
              type="button"
            >
              {secret}
            </button>
          );
        }
        if (part.startsWith("[[MENTION:") && part.endsWith("]]")) {
          const userId = part.slice(10, -2);
          return (
            <span
              className="mx-0.5 rounded bg-indigo-500/25 px-1.5 py-0.5 font-medium text-indigo-300"
              key={idx}
            >
              @{userId}
            </span>
          );
        }
        return <span key={idx}>{part}</span>;
      })}
    </p>
  );
}

function MessageRow({
  channelId,
  message,
  currentUserId,
}: {
  channelId: string;
  message: ChatMessageDto;
  currentUserId: string;
}) {
  const editMessage = useMessageStore((s) => s.editMessage);
  const deleteMessage = useMessageStore((s) => s.deleteMessage);
  const toggleReaction = useMessageStore((s) => s.toggleReaction);

  const [editing, setEditing] = useState(false);
  const [draft, setDraft] = useState(message.rawContent);

  const isOwn = message.senderId === currentUserId;

  const saveEdit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!draft.trim()) return;
    await editMessage(channelId, message.id, draft.trim());
    setEditing(false);
  };

  return (
    <article className="group rounded-lg px-3 py-2 hover:bg-white/[0.03]">
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0 flex-1">
          <div className="flex items-center gap-2">
            <span className="text-sm font-semibold text-white">
              {isOwn ? "Bạn" : `User #${message.senderId}`}
            </span>
            <span className="text-[11px] text-muted">
              {new Date(message.createdAt).toLocaleTimeString("vi-VN", {
                hour: "2-digit",
                minute: "2-digit",
              })}
            </span>
          </div>

          {editing ? (
            <form className="mt-2 flex items-center gap-2" onSubmit={(e) => void saveEdit(e)}>
              <input
                autoFocus
                className="field flex-1 py-1.5 text-sm"
                onChange={(e) => setDraft(e.target.value)}
                value={draft}
              />
              <button className="primary-button px-3 py-1.5 text-xs" type="submit">
                Lưu
              </button>
              <button
                className="secondary-button px-3 py-1.5 text-xs"
                onClick={() => {
                  setDraft(message.rawContent);
                  setEditing(false);
                }}
                type="button"
              >
                Hủy
              </button>
            </form>
          ) : (
            <DecoratedContent text={message.renderedContent || message.rawContent} />
          )}
          {message.attachments?.length > 0 && (
            <div className="mt-2 flex flex-wrap gap-2">
              {message.attachments.map((attachment) => (
                <a
                  className="overflow-hidden rounded-lg border border-white/10"
                  href={attachment.publicUrl}
                  key={attachment.fileId}
                  rel="noreferrer"
                  target="_blank"
                >
                  {attachment.contentType.startsWith("image/") ? (
                    <img
                      alt={attachment.fileName}
                      className="max-h-64 max-w-sm object-contain"
                      src={attachment.publicUrl}
                    />
                  ) : (
                    <span className="block px-3 py-2 text-xs text-indigo-200">{attachment.fileName}</span>
                  )}
                </a>
              ))}
            </div>
          )}

          <div className="mt-2 flex flex-wrap items-center gap-1.5">
            {QUICK_EMOJIS.map((emoji) => {
              const found = message.reactions.find((r) => r.emoji === emoji);
              const count = found?.count ?? 0;
              return (
                <button
                  className={`inline-flex items-center gap-1 rounded-full border px-2 py-0.5 text-xs transition ${
                    count > 0
                      ? "border-indigo-400/40 bg-indigo-500/15 text-indigo-200"
                      : "border-white/10 bg-white/[0.02] text-muted opacity-0 group-hover:opacity-100"
                  }`}
                  key={emoji}
                  onClick={() => void toggleReaction(channelId, message.id, emoji)}
                  type="button"
                >
                  <span>{emoji}</span>
                  {count > 0 && <span>{count}</span>}
                </button>
              );
            })}
          </div>
        </div>

        <div className="flex shrink-0 items-center gap-1 opacity-0 transition group-hover:opacity-100">
          {isOwn && !editing && (
            <button
              className="rounded px-2 py-1 text-xs text-muted hover:bg-white/10 hover:text-white"
              onClick={() => {
                setDraft(message.rawContent);
                setEditing(true);
              }}
              type="button"
            >
              Sửa
            </button>
          )}
          <button
            className="rounded px-2 py-1 text-xs text-red-300 hover:bg-red-500/15"
            onClick={() => void deleteMessage(channelId, message.id)}
            type="button"
          >
            Xóa
          </button>
        </div>
      </div>
    </article>
  );
}

export function ChatPanel({ channel, serverId }: { channel: ChannelNodeDto; serverId: string }) {
  const token = useAuthStore((s) => s.token);
  const user = useAuthStore((s) => s.user);
  const clearChannelUnread = useEngagementStore((s) => s.clearChannelUnread);
  const messages = useMessageStore((s) => s.messages);
  const hasMore = useMessageStore((s) => s.hasMore);
  const loading = useMessageStore((s) => s.loading);
  const loadingOlder = useMessageStore((s) => s.loadingOlder);
  const sending = useMessageStore((s) => s.sending);
  const error = useMessageStore((s) => s.error);
  const systemNotice = useMessageStore((s) => s.systemNotice);
  const integrationCards = useMessageStore((s) => s.integrationCards);
  const loadHistory = useMessageStore((s) => s.loadHistory);
  const loadOlder = useMessageStore((s) => s.loadOlder);
  const sendMessage = useMessageStore((s) => s.sendMessage);
  const applyRealtimePacket = useMessageStore((s) => s.applyRealtimePacket);
  const clearNotices = useMessageStore((s) => s.clearNotices);

  const [input, setInput] = useState("");
  const [search, setSearch] = useState("");
  const [searchResults, setSearchResults] = useState<Array<{ id: string; content: string; senderId: string; hasAttachment: boolean }>>([]);
  const [searchSenderId, setSearchSenderId] = useState("");
  const [searchWithAttachment, setSearchWithAttachment] = useState(false);
  const [searchError, setSearchError] = useState<string | null>(null);
  const [pendingAttachments, setPendingAttachments] = useState<AttachmentDto[]>([]);
  const [uploadError, setUploadError] = useState<string | null>(null);
  const [presenceError, setPresenceError] = useState<string | null>(null);
  const [wsStatus, setWsStatus] = useState<"connected" | "reconnecting" | "error">("reconnecting");
  const bottomRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    void loadHistory(channel.id);
  }, [channel.id, loadHistory]);

  useEffect(() => {
    if (!user?.userId) return;
    let active = true;
    const refreshActiveChannel = () => {
      void http.put(`/presence/${user.userId}/active-channel`, { channelId: channel.id })
        .then(() => {
          if (active) {
            setPresenceError(null);
            clearChannelUnread(channel.id, serverId);
          }
        })
        .catch((requestError) => {
          if (active) setPresenceError(errorMessage(requestError));
        });
    };
    refreshActiveChannel();
    const timer = window.setInterval(refreshActiveChannel, 20_000);
    return () => {
      active = false;
      window.clearInterval(timer);
    };
  }, [channel.id, clearChannelUnread, serverId, user?.userId]);

  useEffect(() => {
    if (!token) return;
    return connectChannelChat(channel.id, token, applyRealtimePacket, setWsStatus);
  }, [channel.id, token, applyRealtimePacket]);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [messages.length]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = input.trim();
    if ((!trimmed && pendingAttachments.length === 0) || sending) return;
    try {
      await sendMessage(channel.id, trimmed, pendingAttachments.map((file) => file.fileId));
      setInput("");
      setPendingAttachments([]);
    } catch {
      // Error state is already shown in banner
    }
  };

  const runSearch = async () => {
    if (!search.trim()) {
      setSearchResults([]);
      setSearchError(null);
      return;
    }
    setSearchError(null);
    if (searchSenderId.trim() && !/^\d+$/.test(searchSenderId.trim())) {
      setSearchError("ID người gửi phải là số.");
      return;
    }
    try {
      const response = await http.get("/search/messages", {
        params: {
          keyword: search.trim(),
          channelId: channel.id,
          ...(searchSenderId.trim() ? { senderId: searchSenderId.trim() } : {}),
          ...(searchWithAttachment ? { withAttachment: true } : {}),
        },
      });
      setSearchResults(response.data.data ?? []);
    } catch (requestError) {
      setSearchError(requestError instanceof Error ? requestError.message : "Không thể tìm kiếm tin nhắn.");
    }
  };

  const uploadAttachment = async (file: File) => {
    setUploadError(null);
    try {
      const form = new FormData();
      form.append("file", file);
      const response = await http.post<{ data: AttachmentDto }>("/attachments", form, {
        headers: { "Content-Type": "multipart/form-data" },
      });
      setPendingAttachments((current) => [...current, response.data.data]);
    } catch (requestError) {
      setUploadError(requestError instanceof Error ? requestError.message : "Không thể tải tệp lên.");
    }
  };

  return (
    <div className="flex min-h-0 flex-1 flex-col">
      {/* Realtime status & Slash Command hints */}
      <div className="flex flex-wrap items-center justify-between gap-2 border-b border-white/5 bg-black/15 px-5 py-2 text-xs text-muted">
        <span>
          Lệnh nhanh: <code className="text-slate-300">/clear 20</code> ·{" "}
          <code className="text-slate-300">/slowmode 10</code> ·{" "}
          <code className="text-slate-300">/mute @id</code> ·{" "}
          <code className="text-slate-300">/unmute @id</code> · Spoiler:{" "}
          <code className="text-slate-300">||ẩn||</code>
        </span>
        <span className="inline-flex items-center gap-1.5">
          <span
            className={`h-2 w-2 rounded-full ${
              wsStatus === "connected" ? "bg-emerald-400" : "bg-amber-400"
            }`}
          />
          {wsStatus === "connected" ? "Chat Realtime Ready" : "Đang kết nối lại..."}
        </span>
      </div>

      <div className="flex flex-wrap items-center gap-2 border-b border-white/5 px-5 py-2">
        <input
          className="field min-w-40 flex-1 py-1.5 text-xs"
          onChange={(event) => setSearch(event.target.value)}
          onKeyDown={(event) => {
            if (event.key === "Enter") void runSearch();
          }}
          placeholder={`Tìm trong #${channel.name}...`}
          value={search}
        />
        <input
          aria-label="Lọc theo ID người gửi"
          className="field w-32 py-1.5 text-xs"
          inputMode="numeric"
          onChange={(event) => setSearchSenderId(event.target.value)}
          onKeyDown={(event) => {
            if (event.key === "Enter") void runSearch();
          }}
          placeholder="ID người gửi"
          value={searchSenderId}
        />
        <label className="flex items-center gap-1 text-xs text-muted">
          <input
            checked={searchWithAttachment}
            onChange={(event) => setSearchWithAttachment(event.target.checked)}
            type="checkbox"
          />
          Có tệp
        </label>
        <button className="secondary-button px-3 py-1.5 text-xs" onClick={() => void runSearch()} type="button">
          Tìm
        </button>
      </div>
      {searchResults.length > 0 && (
        <div className="mx-5 mt-2 max-h-24 overflow-y-auto rounded-lg border border-white/10 bg-black/20 px-3 py-2 text-xs text-slate-300">
          {searchResults.map((result) => (
            <p key={result.id} className="truncate py-1">
              <span className="mr-2 text-muted">#{result.senderId}</span>
              {result.hasAttachment && <span className="mr-2">📎</span>}
              {result.content}
            </p>
          ))}
        </div>
      )}
      {searchError && <p className="px-5 pt-1 text-xs text-red-300">{searchError}</p>}
      {presenceError && <p className="px-5 pt-1 text-xs text-red-300">{presenceError}</p>}

      {/* Banners for Moderation / Slash Command results */}
      {(error || systemNotice) && (
        <div
          className={`mx-5 mt-3 flex items-center justify-between rounded-lg border px-4 py-2 text-xs ${
            error
              ? "border-red-400/30 bg-red-500/10 text-red-200"
              : "border-emerald-400/30 bg-emerald-500/10 text-emerald-200"
          }`}
        >
          <span>{error ?? systemNotice}</span>
          <button className="ml-4 font-semibold hover:underline" onClick={clearNotices} type="button">
            Đóng
          </button>
        </div>
      )}

      {/* Message List (Cursor Pagination) */}
      <div className="flex-1 overflow-y-auto px-4 py-4">
        {hasMore && (
          <div className="mb-4 flex justify-center">
            <button
              className="secondary-button px-4 py-1.5 text-xs"
              disabled={loadingOlder}
              onClick={() => void loadOlder()}
              type="button"
            >
              {loadingOlder ? "Đang tải tin cũ..." : "Tải thêm tin nhắn cũ (Cursor)"}
            </button>
          </div>
        )}

        {loading ? (
          <p className="py-12 text-center text-sm text-muted">Đang tải lịch sử tin nhắn...</p>
        ) : messages.length === 0 && !integrationCards.some((card) => card.channelId === channel.id) ? (
          <div className="py-16 text-center">
            <div className="mx-auto mb-3 grid h-14 w-14 place-items-center rounded-full bg-panel text-2xl text-muted">
              #
            </div>
            <h3 className="text-lg font-bold text-white">Chào mừng đến #{channel.name}</h3>
            <p className="mt-1 text-sm text-muted">Hãy gửi tin nhắn đầu tiên hoặc thử lệnh /slowmode 5.</p>
          </div>
        ) : (
          <div className="space-y-1">
            {integrationCards
              .filter((card) => card.channelId === channel.id)
              .map((card) => (
                <article
                  className="mx-3 my-2 rounded-lg border-l-4 bg-black/20 p-3"
                  key={card.id}
                  style={{ borderLeftColor: card.color }}
                >
                  <p className="text-[11px] font-semibold uppercase tracking-wide text-muted">{card.author}</p>
                  <h3 className="mt-1 text-sm font-bold text-white">{card.title}</h3>
                  <p className="mt-1 whitespace-pre-wrap text-sm text-slate-300">{card.description}</p>
                </article>
              ))}
            {messages.map((msg) => (
              <MessageRow
                channelId={channel.id}
                currentUserId={user?.userId ?? ""}
                key={msg.id}
                message={msg}
              />
            ))}
          </div>
        )}
        <div ref={bottomRef} />
      </div>

      {/* Message / Slash Command Composer */}
      <form className="border-t border-black/30 p-4" onSubmit={(e) => void handleSubmit(e)}>
        <div className="flex items-center gap-3">
          <label className="secondary-button grid h-10 w-10 cursor-pointer place-items-center px-0" title="Đính kèm tệp">
            +
            <input
              className="hidden"
              onChange={(event) => {
                const files = Array.from(event.target.files ?? []);
                files.forEach((file) => void uploadAttachment(file));
                event.target.value = "";
              }}
              multiple
              type="file"
            />
          </label>
          <input
            className="field flex-1"
            disabled={sending}
            maxLength={2000}
            onChange={(e) => setInput(e.target.value)}
            placeholder={`Nhắn vào #${channel.name} hoặc gõ /slowmode 10, /clear 20, /mute @userId...`}
            value={input}
          />
          <button className="primary-button px-5" disabled={sending || (!input.trim() && pendingAttachments.length === 0)} type="submit">
            {sending ? "Đang gửi..." : "Gửi"}
          </button>
        </div>
        {pendingAttachments.length > 0 && (
          <div className="mt-2 flex flex-wrap gap-2">
            {pendingAttachments.map((file) => (
              <span className="inline-flex items-center gap-2 rounded bg-white/10 px-2 py-1 text-xs" key={file.fileId}>
                {file.fileName}
                <button
                  aria-label={`Bỏ ${file.fileName}`}
                  className="text-red-300"
                  onClick={() => setPendingAttachments((current) => current.filter((item) => item.fileId !== file.fileId))}
                  type="button"
                >
                  ×
                </button>
              </span>
            ))}
          </div>
        )}
        {uploadError && <p className="mt-2 text-xs text-red-300">{uploadError}</p>}
      </form>
    </div>
  );
}
