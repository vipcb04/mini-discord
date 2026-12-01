import { useEffect, useRef, useState } from "react";
import { connectChannelChat } from "../lib/ws/chatClient";
import { useAuthStore } from "../stores/authStore";
import { useMessageStore } from "../stores/messageStore";
import type { ChatMessageDto } from "../types/messaging";
import type { ChannelNodeDto } from "../types/workspace";

const QUICK_EMOJIS = ["👍", "❤️"] as const;

function DecoratedContent({ text }: { text: string }) {
  const [revealed, setRevealed] = useState<Record<number, boolean>>({});
  const tokens = text.split(/(\[\[SPOILER:.*?\]\]|\[\[MENTION:\d+\]\]|\[\[IMAGE:\d+\|\/uploads\/[A-Za-z0-9._/-]+\]\])/g);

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
        if (part.startsWith("[[IMAGE:") && part.endsWith("]]")) {
          const imageUrl = part.slice(part.indexOf("|") + 1, -2);
          return (
            <a className="mt-2 block max-w-sm" href={imageUrl} key={idx} rel="noreferrer" target="_blank">
              <img alt="Tệp đính kèm" className="max-h-72 rounded-lg object-contain" loading="lazy" src={imageUrl} />
            </a>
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

export function ChatPanel({ channel }: { channel: ChannelNodeDto }) {
  const token = useAuthStore((s) => s.token);
  const user = useAuthStore((s) => s.user);
  const messages = useMessageStore((s) => s.messages);
  const hasMore = useMessageStore((s) => s.hasMore);
  const loading = useMessageStore((s) => s.loading);
  const loadingOlder = useMessageStore((s) => s.loadingOlder);
  const sending = useMessageStore((s) => s.sending);
  const error = useMessageStore((s) => s.error);
  const systemNotice = useMessageStore((s) => s.systemNotice);
  const loadHistory = useMessageStore((s) => s.loadHistory);
  const loadOlder = useMessageStore((s) => s.loadOlder);
  const sendMessage = useMessageStore((s) => s.sendMessage);
  const applyRealtimePacket = useMessageStore((s) => s.applyRealtimePacket);
  const clearNotices = useMessageStore((s) => s.clearNotices);
  const clearUnreadMentions = useMessageStore((s) => s.clearUnreadMentions);

  const [input, setInput] = useState("");
  const [wsStatus, setWsStatus] = useState<"connected" | "reconnecting" | "error">("reconnecting");
  const bottomRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    void loadHistory(channel.id);
    clearUnreadMentions(channel.id);
  }, [channel.id, clearUnreadMentions, loadHistory]);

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
    if (!trimmed || sending) return;
    try {
      await sendMessage(channel.id, trimmed);
      setInput("");
    } catch {
      // Error state is already shown in banner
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
        ) : messages.length === 0 ? (
          <div className="py-16 text-center">
            <div className="mx-auto mb-3 grid h-14 w-14 place-items-center rounded-full bg-panel text-2xl text-muted">
              #
            </div>
            <h3 className="text-lg font-bold text-white">Chào mừng đến #{channel.name}</h3>
            <p className="mt-1 text-sm text-muted">Hãy gửi tin nhắn đầu tiên hoặc thử lệnh /slowmode 5.</p>
          </div>
        ) : (
          <div className="space-y-1">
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
          <input
            className="field flex-1"
            disabled={sending}
            maxLength={2000}
            onChange={(e) => setInput(e.target.value)}
            placeholder={`Nhắn vào #${channel.name} hoặc gõ /slowmode 10, /clear 20, /mute @userId...`}
            value={input}
          />
          <button className="primary-button px-5" disabled={sending || !input.trim()} type="submit">
            {sending ? "Đang gửi..." : "Gửi"}
          </button>
        </div>
      </form>
    </div>
  );
}
