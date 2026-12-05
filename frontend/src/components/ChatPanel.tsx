import { useEffect, useMemo, useRef, useState } from "react";
import { errorMessage, http } from "../lib/api/http";
import { connectChannelChat } from "../lib/ws/chatClient";
import { useAuthStore } from "../stores/authStore";
import {
  avatarBgColor,
  roleTextColor,
  useEngagementUiStore,
  type DirectoryUser,
  type ServerMemberProfile,
} from "../stores/engagementUiStore";
import { useMessageStore } from "../stores/messageStore";
import type { ApiEnvelope, ChatMessageDto } from "../types/messaging";
import { ContextMenu, type ContextMenuItem } from "./ContextMenu";
import {
  PencilIcon,
  PinIcon,
  PlusIcon,
  ReplyIcon,
  SmilePlusIcon,
  TrashIcon,
} from "./Icons";

const QUICK_EMOJIS = ["👍", "❤️", "😂", "😮", "🔥", "🎉"] as const;

const SLASH_COMMANDS = [
  { cmd: "/clear 20", desc: "Xóa nhanh N tin nhắn gần nhất trong kênh" },
  { cmd: "/slowmode 10", desc: "Bật chế độ chậm (giây) chống spam trong kênh" },
  { cmd: "/undo-slowmode", desc: "Hoàn tác (undo) tốc độ Slowmode trước đó" },
  { cmd: "/mute @userId 300", desc: "Tắt tiếng 1 thành viên trong kênh" },
  { cmd: "/unmute @userId", desc: "Gỡ tắt tiếng (undo /mute) cho thành viên" },
];

interface ParsedReply {
  replyId: string;
  replyAuthor: string;
  replySnippet: string;
  body: string;
}

const REPLY_PREFIX = /^\[\[REPLY:([^|]+)\|([^|]+)\|([^\]]+)\]\]\n?/;
const IMAGE_UPLOAD_REGEX = /(\/uploads\/[^\s\]]+\.(?:png|jpe?g|gif|webp))/gi;
const ANY_UPLOAD_REGEX = /(?:📎\s*([^\n]+)\n)?(\/uploads\/[^\s\]]+\.[a-z0-9]+)/gi;
const TOKEN_REGEX =
  /(\[\[SPOILER:.*?\]\]|\[\[MENTION:\d+\]\]|\[\[CODE:.*?\]\]|\[\[BOLD:.*?\]\]|\[\[STRIKE:.*?\]\]|\[\[ITALIC:.*?\]\])/g;

interface FileAttachmentItem {
  url: string;
  name: string;
  ext: string;
  isImage: boolean;
}

function parseReply(text: string): ParsedReply | null {
  const match = text.match(REPLY_PREFIX);
  if (!match) return null;
  return {
    replyId: match[1],
    replyAuthor: match[2],
    replySnippet: match[3],
    body: text.slice(match[0].length),
  };
}

function extractAttachments(text: string): FileAttachmentItem[] {
  const found: FileAttachmentItem[] = [];
  const seen = new Set<string>();
  const regex = new RegExp(ANY_UPLOAD_REGEX.source, "gi");
  let m: RegExpExecArray | null;
  while ((m = regex.exec(text)) !== null) {
    const label = m[1]?.trim();
    const url = m[2];
    if (seen.has(url)) continue;
    seen.add(url);
    const dotIdx = url.lastIndexOf(".");
    const ext = dotIdx >= 0 ? url.slice(dotIdx + 1).toLowerCase() : "file";
    const isImage = /^(?:png|jpe?g|gif|webp)$/i.test(ext);
    const fallbackName = url.split("/").pop() ?? "attachment";
    found.push({ url, name: label || fallbackName, ext, isImage });
  }
  return found;
}

function fileIconForExt(ext: string): string {
  if (ext === "pdf") return "📕";
  if (ext === "doc" || ext === "docx") return "📘";
  if (ext === "xls" || ext === "xlsx" || ext === "csv") return "📊";
  if (ext === "ppt" || ext === "pptx") return "📙";
  if (ext === "zip" || ext === "rar" || ext === "7z") return "📦";
  if (ext === "mp3" || ext === "wav") return "🎵";
  if (ext === "mp4" || ext === "webm") return "🎬";
  return "📄";
}

function formatDateDivider(iso: string): string {
  return new Date(iso).toLocaleDateString("vi-VN", {
    day: "numeric",
    month: "long",
    year: "numeric",
  });
}

function DecoratedContent({
  text,
  membersById,
  directoryById,
  onPreviewImage,
}: {
  text: string;
  membersById: Record<string, ServerMemberProfile>;
  directoryById: Record<string, DirectoryUser>;
  onPreviewImage: (url: string) => void;
}) {
  const [revealed, setRevealed] = useState<Record<number, boolean>>({});
  const attachments = useMemo(() => extractAttachments(text), [text]);
  const images = useMemo(() => attachments.filter((a) => a.isImage), [attachments]);
  const files = useMemo(() => attachments.filter((a) => !a.isImage), [attachments]);

  const cleanedText = useMemo(() => {
    if (attachments.length === 0) return text;
    return text
      .replace(new RegExp(ANY_UPLOAD_REGEX.source, "gi"), "")
      .replace(new RegExp(IMAGE_UPLOAD_REGEX.source, "gi"), "")
      .trim();
  }, [text, attachments]);

  const tokens = cleanedText ? cleanedText.split(TOKEN_REGEX) : [];

  return (
    <div>
      {tokens.length > 0 && (
        <p className="whitespace-pre-wrap break-words text-[15px] leading-[1.4rem] text-[#dbdee1]">
          {tokens.map((part, idx) => {
            if (part.startsWith("[[SPOILER:") && part.endsWith("]]")) {
              const secret = part.slice(10, -2);
              const isShown = !!revealed[idx];
              return (
                <button
                  className={`mx-0.5 rounded px-1.5 py-0.5 text-sm transition ${
                    isShown
                      ? "bg-[#35373c] text-[#f2f3f5]"
                      : "bg-[#111214] text-transparent hover:bg-[#1e1f22]"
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
              const uid = part.slice(10, -2);
              const name = membersById[uid]?.displayName ?? directoryById[uid]?.displayName ?? `User #${uid}`;
              return (
                <span
                  className="mx-0.5 rounded bg-[#5865f2]/30 px-1 py-0.5 font-medium text-[#c9cdfb] hover:bg-[#5865f2] hover:text-white"
                  key={idx}
                >
                  @{name}
                </span>
              );
            }
            if (part.startsWith("[[CODE:") && part.endsWith("]]")) {
              return (
                <code
                  className="mx-0.5 rounded border border-white/10 bg-[#2b2d31] px-1.5 py-0.5 font-mono text-[13px] text-[#e3e5e8]"
                  key={idx}
                >
                  {part.slice(7, -2)}
                </code>
              );
            }
            if (part.startsWith("[[BOLD:") && part.endsWith("]]")) {
              return (
                <strong className="font-bold text-white" key={idx}>
                  {part.slice(7, -2)}
                </strong>
              );
            }
            if (part.startsWith("[[STRIKE:") && part.endsWith("]]")) {
              return (
                <del className="text-[#949ba4]" key={idx}>
                  {part.slice(9, -2)}
                </del>
              );
            }
            if (part.startsWith("[[ITALIC:") && part.endsWith("]]")) {
              return (
                <em className="italic" key={idx}>
                  {part.slice(9, -2)}
                </em>
              );
            }
            return <span key={idx}>{part}</span>;
          })}
        </p>
      )}

      {images.length > 0 && (
        <div className={`${tokens.length > 0 ? "mt-2" : "mt-1"} flex flex-wrap gap-2`}>
          {images.map((img) => (
            <button
              className="group/img relative overflow-hidden rounded-lg border border-white/10 bg-[#121214]"
              key={img.url}
              onClick={() => onPreviewImage(img.url)}
              type="button"
            >
              <img
                alt={img.name}
                className="max-h-72 max-w-md object-contain transition group-hover/img:brightness-90"
                src={img.url}
              />
            </button>
          ))}
        </div>
      )}

      {files.length > 0 && (
        <div className={`${tokens.length > 0 || images.length > 0 ? "mt-2" : "mt-1"} flex flex-col gap-2`}>
          {files.map((file) => (
            <a
              className="flex max-w-md items-center gap-3 rounded-lg border border-white/[0.08] bg-[#222327] px-3.5 py-2.5 transition hover:border-[#5865f2]/60 hover:bg-[#2a2b30]"
              download={file.name}
              href={file.url}
              key={file.url}
              rel="noopener noreferrer"
              target="_blank"
            >
              <span className="grid h-10 w-10 shrink-0 place-items-center rounded-lg bg-[#1a1a1e] text-xl">
                {fileIconForExt(file.ext)}
              </span>
              <div className="min-w-0 flex-1">
                <p className="truncate text-sm font-semibold text-[#00a8fc] hover:underline">{file.name}</p>
                <p className="text-[11px] uppercase tracking-wider text-[#949ba4]">Tệp {file.ext}</p>
              </div>
              <span className="shrink-0 rounded-md bg-[#1a1a1e] px-2.5 py-1 text-xs font-medium text-[#dbdee1]">
                ⬇ Tải
              </span>
            </a>
          ))}
        </div>
      )}
    </div>
  );
}

function MessageRow({
  channelId,
  message,
  compact,
  currentUserId,
  membersById,
  directoryById,
  onReply,
  onPreviewImage,
}: {
  channelId: string;
  message: ChatMessageDto;
  compact: boolean;
  currentUserId: string;
  membersById: Record<string, ServerMemberProfile>;
  directoryById: Record<string, DirectoryUser>;
  onReply: (message: ChatMessageDto, authorName: string) => void;
  onPreviewImage: (url: string) => void;
}) {
  const editMessage = useMessageStore((s) => s.editMessage);
  const togglePin = useMessageStore((s) => s.togglePin);
  const deleteMessage = useMessageStore((s) => s.deleteMessage);
  const toggleReaction = useMessageStore((s) => s.toggleReaction);

  const [editing, setEditing] = useState(false);
  const [draft, setDraft] = useState(message.rawContent);
  const [emojiMenuOpen, setEmojiMenuOpen] = useState(false);
  const [ctxMenu, setCtxMenu] = useState<{ x: number; y: number } | null>(null);

  const isOwn = message.senderId === currentUserId;
  const profile = membersById[message.senderId];
  const dirUser = directoryById[message.senderId];
  const authorName =
    profile?.displayName ?? dirUser?.displayName ?? (isOwn ? "Bạn" : `User #${message.senderId}`);
  const avatarUrl = profile?.avatarUrl ?? dirUser?.avatarUrl ?? null;
  const roleName = profile?.roleName;
  const initial = authorName.slice(0, 1).toUpperCase();

  const renderedOrRaw = message.renderedContent || message.rawContent;
  const reply = useMemo(() => parseReply(renderedOrRaw), [renderedOrRaw]);
  const displayText = reply ? reply.body : renderedOrRaw;
  const showFullHeader = !compact || !!reply || !!message.pinned;

  const saveEdit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!draft.trim()) return;
    await editMessage(channelId, message.id, draft.trim());
    setEditing(false);
  };

  const formattedTime = new Date(message.createdAt).toLocaleTimeString("vi-VN", {
    hour: "2-digit",
    minute: "2-digit",
  });

  const contextItems: ContextMenuItem[] = [
    { label: "Trả lời tin nhắn", onClick: () => onReply(message, authorName) },
    {
      label: message.pinned ? "Bỏ ghim tin nhắn" : "Ghim tin nhắn",
      onClick: () => void togglePin(channelId, message.id),
    },
    ...(isOwn
      ? [
          {
            label: "Chỉnh sửa tin nhắn",
            onClick: () => {
              setDraft(message.rawContent);
              setEditing(true);
            },
          },
        ]
      : []),
    {
      label: "Sao chép nội dung",
      dividerBefore: true,
      onClick: () => void navigator.clipboard.writeText(message.rawContent),
    },
    {
      label: "Sao chép ID tin nhắn",
      onClick: () => void navigator.clipboard.writeText(message.id),
    },
    {
      label: "Xóa tin nhắn",
      danger: true,
      dividerBefore: true,
      onClick: () => void deleteMessage(channelId, message.id),
    },
  ];

  return (
    <article
      className={`group relative px-4 transition hover:bg-white/[0.03] ${
        showFullHeader ? "mt-3.5 py-1" : "py-0.5"
      }`}
      onContextMenu={(e) => {
        e.preventDefault();
        setCtxMenu({ x: e.clientX, y: e.clientY });
      }}
    >
      {reply && (
        <div className="mb-1 flex items-center gap-2 pl-5 text-xs text-[#949ba4]">
          <span className="h-3 w-6 rounded-tl-md border-l-2 border-t-2 border-[#4e5058]" />
          <span className="font-semibold text-[#dbdee1]">@{reply.replyAuthor}</span>
          <span className="max-w-md truncate opacity-85">{reply.replySnippet}</span>
        </div>
      )}

      {/* Floating Hover Action Toolbar matching Native Discord / RustCord */}
      {!editing && (
        <div className="absolute -top-4 right-4 z-10 hidden items-center gap-0.5 rounded-lg border border-white/10 bg-[var(--bg-elevated)] p-0.5 shadow-xl group-hover:flex">
          {QUICK_EMOJIS.slice(0, 3).map((emoji) => (
            <button
              className="grid h-7 w-7 place-items-center rounded text-sm hover:bg-[var(--bg-hover)]"
              key={emoji}
              onClick={() => void toggleReaction(channelId, message.id, emoji)}
              title={`Thả ${emoji}`}
              type="button"
            >
              {emoji}
            </button>
          ))}
          <div className="relative">
            <button
              className="grid h-7 w-7 place-items-center rounded text-[#b5bac1] hover:bg-[var(--bg-hover)] hover:text-white"
              onClick={() => setEmojiMenuOpen((o) => !o)}
              title="Thêm emoji"
              type="button"
            >
              <SmilePlusIcon size={15} />
            </button>
            {emojiMenuOpen && (
              <div className="animate-modal absolute right-0 top-8 z-20 flex gap-1 rounded-lg border border-white/10 bg-[#111214] p-1.5 shadow-2xl">
                {QUICK_EMOJIS.map((emoji) => (
                  <button
                    className="grid h-7 w-7 place-items-center rounded text-base hover:bg-[var(--bg-hover)]"
                    key={emoji}
                    onClick={() => {
                      void toggleReaction(channelId, message.id, emoji);
                      setEmojiMenuOpen(false);
                    }}
                    type="button"
                  >
                    {emoji}
                  </button>
                ))}
              </div>
            )}
          </div>
          <div className="mx-0.5 h-4 w-px bg-white/10" />
          <button
            className={`grid h-7 w-7 place-items-center rounded hover:bg-[var(--bg-hover)] ${
              message.pinned ? "text-amber-300" : "text-[#b5bac1] hover:text-white"
            }`}
            onClick={() => void togglePin(channelId, message.id)}
            title={message.pinned ? "Bỏ ghim tin nhắn" : "Ghim tin nhắn"}
            type="button"
          >
            <PinIcon size={14} />
          </button>
          <button
            className="grid h-7 w-7 place-items-center rounded text-[#b5bac1] hover:bg-[var(--bg-hover)] hover:text-white"
            onClick={() => onReply(message, authorName)}
            title="Trả lời"
            type="button"
          >
            <ReplyIcon size={14} />
          </button>
          {isOwn && (
            <button
              className="grid h-7 w-7 place-items-center rounded text-[#b5bac1] hover:bg-[var(--bg-hover)] hover:text-white"
              onClick={() => {
                setDraft(message.rawContent);
                setEditing(true);
              }}
              title="Chỉnh sửa"
              type="button"
            >
              <PencilIcon size={14} />
            </button>
          )}
          <button
            className="grid h-7 w-7 place-items-center rounded text-[#f23f43] hover:bg-[#f23f43]/15"
            onClick={() => void deleteMessage(channelId, message.id)}
            title="Xóa"
            type="button"
          >
            <TrashIcon size={14} />
          </button>
        </div>
      )}
      {ctxMenu && (
        <ContextMenu items={contextItems} onClose={() => setCtxMenu(null)} x={ctxMenu.x} y={ctxMenu.y} />
      )}

      <div className="flex items-start gap-3.5">
        {showFullHeader ? (
          avatarUrl ? (
            <img
              alt={authorName}
              className="mt-0.5 h-10 w-10 shrink-0 rounded-full object-cover"
              src={avatarUrl}
            />
          ) : (
            <span
              className={`mt-0.5 grid h-10 w-10 shrink-0 place-items-center rounded-full text-sm font-bold text-white ${avatarBgColor(
                message.senderId,
              )}`}
            >
              {initial}
            </span>
          )
        ) : (
          <span className="w-10 shrink-0 pt-1 text-right text-[10px] text-[#949ba4] opacity-0 group-hover:opacity-100">
            {formattedTime}
          </span>
        )}

        <div className="min-w-0 flex-1">
          {showFullHeader && (
            <div className="mb-0.5 flex items-baseline gap-2">
              <span className={`text-[15px] font-semibold hover:underline ${roleTextColor(roleName)}`}>
                {authorName}
              </span>
              {roleName && roleName !== "Member" && (
                <span className="rounded bg-[#5865f2]/25 px-1.5 py-0.5 text-[10px] font-bold uppercase text-[#c9cdfb]">
                  {roleName}
                </span>
              )}
              <span className="text-[11px] text-[#949ba4]">{formattedTime}</span>
              {message.pinned && (
                <span className="rounded bg-amber-500/15 px-1.5 py-0.5 text-[10px] font-medium text-amber-300">
                  📌 Đã ghim
                </span>
              )}
            </div>
          )}

          {editing ? (
            <form className="mt-1 flex items-center gap-2" onSubmit={(e) => void saveEdit(e)}>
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
            <DecoratedContent
              directoryById={directoryById}
              membersById={membersById}
              onPreviewImage={onPreviewImage}
              text={displayText}
            />
          )}

          {message.reactions.length > 0 && (
            <div className="mt-1.5 flex flex-wrap items-center gap-1.5">
              {message.reactions.map((r) => (
                <button
                  className={`inline-flex items-center gap-1.5 rounded-lg border px-2 py-0.5 text-xs font-medium transition ${
                    r.reactedByMe
                      ? "border-[#5865f2] bg-[#5865f2]/20 text-[#dee0fc]"
                      : "border-white/10 bg-[#222327] text-[#b5bac1] hover:border-white/25"
                  }`}
                  key={r.emoji}
                  onClick={() => void toggleReaction(channelId, message.id, r.emoji)}
                  type="button"
                >
                  <span>{r.emoji}</span>
                  <span>{r.count}</span>
                </button>
              ))}
            </div>
          )}
        </div>
      </div>
    </article>
  );
}

interface ChatPanelProps {
  channelId: string;
  channelName: string;
  isDm?: boolean;
}

export function ChatPanel({ channelId, channelName, isDm = false }: ChatPanelProps) {
  const token = useAuthStore((s) => s.token);
  const user = useAuthStore((s) => s.user);
  const members = useEngagementUiStore((s) => s.members);
  const membersById = useEngagementUiStore((s) => s.membersById);
  const directoryById = useEngagementUiStore((s) => s.directoryById);
  const fetchNodeHealth = useEngagementUiStore((s) => s.fetchNodeHealth);

  const messages = useMessageStore((s) => s.messages);
  const hasMore = useMessageStore((s) => s.hasMore);
  const loading = useMessageStore((s) => s.loading);
  const loadingOlder = useMessageStore((s) => s.loadingOlder);
  const sending = useMessageStore((s) => s.sending);
  const error = useMessageStore((s) => s.error);
  const systemNotice = useMessageStore((s) => s.systemNotice);
  const typingUsers = useMessageStore((s) => s.typingUsers);
  const loadHistory = useMessageStore((s) => s.loadHistory);
  const loadOlder = useMessageStore((s) => s.loadOlder);
  const sendMessage = useMessageStore((s) => s.sendMessage);
  const sendTyping = useMessageStore((s) => s.sendTyping);
  const applyRealtimePacket = useMessageStore((s) => s.applyRealtimePacket);
  const pruneExpiredTyping = useMessageStore((s) => s.pruneExpiredTyping);
  const clearNotices = useMessageStore((s) => s.clearNotices);

  const [input, setInput] = useState("");
  const [replyTarget, setReplyTarget] = useState<{ id: string; author: string; snippet: string } | null>(null);
  const [wsStatus, setWsStatus] = useState<"connected" | "reconnecting" | "error">("reconnecting");
  const [uploading, setUploading] = useState(false);
  const [uploadError, setUploadError] = useState<string | null>(null);
  const [composerEmojiOpen, setComposerEmojiOpen] = useState(false);
  const [lightboxUrl, setLightboxUrl] = useState<string | null>(null);

  const bottomRef = useRef<HTMLDivElement | null>(null);
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const lastTypingSentRef = useRef<number>(0);

  useEffect(() => {
    void loadHistory(channelId);
    setReplyTarget(null);
  }, [channelId, loadHistory]);

  useEffect(() => {
    if (!token) return;
    return connectChannelChat(channelId, token, applyRealtimePacket, (nextStatus) => {
      setWsStatus(nextStatus);
      if (nextStatus === "connected") {
        void fetchNodeHealth();
      }
    });
  }, [channelId, token, applyRealtimePacket, fetchNodeHealth]);

  useEffect(() => {
    const timer = window.setInterval(() => pruneExpiredTyping(), 1500);
    return () => window.clearInterval(timer);
  }, [pruneExpiredTyping]);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [messages.length]);

  const showSlashPopup = !isDm && input.startsWith("/") && !input.includes(" ");
  const filteredSlash = useMemo(() => {
    if (!showSlashPopup) return [];
    const q = input.toLowerCase();
    return SLASH_COMMANDS.filter((item) => item.cmd.toLowerCase().startsWith(q));
  }, [input, showSlashPopup]);

  const mentionMatch = !isDm ? input.match(/(?:^|\s)@([^\s]*)$/) : null;
  const filteredMembers = useMemo(() => {
    if (!mentionMatch || showSlashPopup) return [];
    const q = mentionMatch[1].toLowerCase();
    return members
      .filter((m) => m.displayName.toLowerCase().includes(q) || m.userId.includes(q))
      .slice(0, 6);
  }, [mentionMatch, members, showSlashPopup]);

  const activeTypers = Object.entries(typingUsers)
    .filter(([uid]) => uid !== user?.userId)
    .map(([, info]) => info.displayName);

  const handleInputChange = (val: string) => {
    setInput(val);
    const now = Date.now();
    if (val.trim() && !val.startsWith("/") && now - lastTypingSentRef.current > 2500) {
      lastTypingSentRef.current = now;
      void sendTyping(channelId, user?.displayName ?? "Ai đó");
    }
  };

  const handleUploadFile = async (selectedFile: File) => {
    setUploading(true);
    setUploadError(null);
    try {
      const formData = new FormData();
      formData.append("file", selectedFile);
      formData.append("channelId", channelId);
      const res = await http.post<ApiEnvelope<{ id: string; fileName: string; publicUrl: string }>>(
        "/engagement/attachments",
        formData,
        { headers: { "Content-Type": "multipart/form-data" } },
      );
      const uploaded = res.data.data;
      const created = await sendMessage(channelId, `📎 ${uploaded.fileName}\n${uploaded.publicUrl}`);
      if (uploaded.id && created?.id) {
        await http.post(`/engagement/attachments/${uploaded.id}/link/${created.id}`).catch(() => undefined);
      }
    } catch (err) {
      setUploadError(errorMessage(err));
    } finally {
      setUploading(false);
      if (fileInputRef.current) fileInputRef.current.value = "";
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = input.trim();
    if (!trimmed || sending) return;
    let payload = trimmed;
    if (replyTarget && !trimmed.startsWith("/")) {
      const cleanSnippet = replyTarget.snippet.replace(/[\[\]\|\n]/g, " ").slice(0, 70);
      payload = `[[REPLY:${replyTarget.id}|${replyTarget.author}|${cleanSnippet}]]\n${trimmed}`;
    }
    try {
      await sendMessage(channelId, payload);
      setInput("");
      setReplyTarget(null);
    } catch {
      // Error banner already shown
    }
  };

  return (
    <div className="relative flex min-h-0 flex-1 flex-col bg-[var(--bg-canvas)]">
      {wsStatus !== "connected" && (
        <div className="bg-amber-500/20 px-4 py-1 text-center text-xs font-medium text-amber-200">
          Đang đồng bộ lại kết nối WebSocket đa node...
        </div>
      )}

      {(error || uploadError || systemNotice) && (
        <div
          className={`mx-4 mt-3 flex items-center justify-between rounded-lg border px-4 py-2 text-xs ${
            error || uploadError
              ? "border-[#f23f43]/40 bg-[#f23f43]/15 text-red-200"
              : "border-[#23a55a]/40 bg-[#23a55a]/15 text-emerald-200"
          }`}
        >
          <span>{error ?? uploadError ?? systemNotice}</span>
          <button
            className="ml-4 font-semibold hover:underline"
            onClick={() => {
              setUploadError(null);
              clearNotices();
            }}
            type="button"
          >
            Đóng
          </button>
        </div>
      )}

      {/* Message List */}
      <div className="flex-1 overflow-y-auto py-4">
        {hasMore && (
          <div className="mb-4 flex justify-center">
            <button
              className="secondary-button px-4 py-1.5 text-xs"
              disabled={loadingOlder}
              onClick={() => void loadOlder()}
              type="button"
            >
              {loadingOlder ? "Đang tải tin cũ..." : "Tải thêm tin nhắn cũ"}
            </button>
          </div>
        )}

        {loading ? (
          <p className="py-12 text-center text-sm text-[#949ba4]">Đang tải lịch sử tin nhắn...</p>
        ) : messages.length === 0 ? (
          <div className="px-6 py-12">
            <div className="mb-4 grid h-16 w-16 place-items-center rounded-full bg-[#26262a] text-3xl font-bold text-white">
              {isDm ? channelName.slice(0, 1).toUpperCase() : "#"}
            </div>
            <h3 className="text-3xl font-extrabold text-white">
              {isDm ? channelName : `Chào mừng đến #${channelName}!`}
            </h3>
            <p className="mt-2 text-sm text-[#949ba4]">
              {isDm
                ? `Đây là khởi đầu của lịch sử tin nhắn trực tiếp với ${channelName}.`
                : `Bắt đầu trò chuyện trong #${channelName}. Hỗ trợ **in đậm**, *in nghiêng*, \`code\`, ||spoiler||, @nhắc tên và /lệnh.`}
            </p>
          </div>
        ) : (
          <div>
            {messages.map((msg, index) => {
              const prev = index > 0 ? messages[index - 1] : null;
              const prevDay = prev ? formatDateDivider(prev.createdAt) : null;
              const currDay = formatDateDivider(msg.createdAt);
              const showDateDivider = prevDay !== currDay;
              const withinFiveMins =
                !showDateDivider &&
                prev != null &&
                prev.senderId === msg.senderId &&
                Math.abs(new Date(msg.createdAt).getTime() - new Date(prev.createdAt).getTime()) < 5 * 60 * 1000;

              return (
                <div key={msg.id}>
                  {showDateDivider && (
                    <div className="my-4 flex items-center gap-3 px-4">
                      <span className="h-px flex-1 bg-white/[0.07]" />
                      <span className="text-[11px] font-semibold text-[#949ba4]">{currDay}</span>
                      <span className="h-px flex-1 bg-white/[0.07]" />
                    </div>
                  )}
                  <MessageRow
                    channelId={channelId}
                    compact={withinFiveMins}
                    currentUserId={user?.userId ?? ""}
                    directoryById={directoryById}
                    membersById={membersById}
                    message={msg}
                    onPreviewImage={setLightboxUrl}
                    onReply={(targetMsg, authorName) => {
                      const parsed = parseReply(targetMsg.rawContent);
                      setReplyTarget({
                        id: targetMsg.id,
                        author: authorName,
                        snippet: parsed ? parsed.body : targetMsg.rawContent,
                      });
                    }}
                  />
                </div>
              );
            })}
          </div>
        )}
        <div ref={bottomRef} />
      </div>

      {/* Composer */}
      <div className="relative shrink-0 px-4 pb-3 pt-1">
        {filteredSlash.length > 0 && (
          <div className="absolute bottom-full left-4 right-4 z-30 mb-2 rounded-lg border border-white/10 bg-[#121214] p-2 shadow-2xl">
            <p className="px-2 pb-1 text-[11px] font-bold uppercase tracking-wider text-[#949ba4]">
              Slash Commands
            </p>
            {filteredSlash.map((item) => (
              <button
                className="flex w-full items-center justify-between rounded px-2.5 py-2 text-left text-sm hover:bg-[#26262a]"
                key={item.cmd}
                onClick={() => setInput(item.cmd)}
                type="button"
              >
                <span className="font-mono font-semibold text-white">{item.cmd}</span>
                <span className="ml-4 truncate text-xs text-[#949ba4]">{item.desc}</span>
              </button>
            ))}
          </div>
        )}

        {filteredMembers.length > 0 && (
          <div className="absolute bottom-full left-4 right-4 z-30 mb-2 rounded-lg border border-white/10 bg-[#121214] p-2 shadow-2xl">
            <p className="px-2 pb-1 text-[11px] font-bold uppercase tracking-wider text-[#949ba4]">
              Nhắc tên thành viên
            </p>
            {filteredMembers.map((m) => (
              <button
                className="flex w-full items-center gap-2.5 rounded px-2.5 py-1.5 text-left hover:bg-[#26262a]"
                key={m.userId}
                onClick={() => setInput((prev) => prev.replace(/@([^\s]*)$/, `@${m.userId} `))}
                type="button"
              >
                <span
                  className={`grid h-6 w-6 place-items-center rounded-full text-[11px] font-bold text-white ${avatarBgColor(
                    m.userId,
                  )}`}
                >
                  {m.displayName.slice(0, 1).toUpperCase()}
                </span>
                <span className={`text-sm font-medium ${roleTextColor(m.roleName)}`}>{m.displayName}</span>
                <span className="ml-auto text-xs text-[#949ba4]">{m.roleName}</span>
              </button>
            ))}
          </div>
        )}

        {replyTarget && (
          <div className="flex items-center justify-between rounded-t-xl border border-b-0 border-white/[0.07] bg-[#141417] px-4 py-1.5 text-xs text-[#b5bac1]">
            <span className="truncate">
              Đang trả lời <strong className="text-white">{replyTarget.author}</strong>:{" "}
              <span className="opacity-75">{replyTarget.snippet}</span>
            </span>
            <button className="ml-3 text-[#949ba4] hover:text-white" onClick={() => setReplyTarget(null)} type="button">
              ✕
            </button>
          </div>
        )}

        <form
          className={`flex items-center gap-2 border border-white/[0.07] bg-[var(--bg-composer)] px-3 py-2 ${
            replyTarget ? "rounded-b-xl" : "rounded-xl"
          }`}
          onSubmit={(e) => void handleSubmit(e)}
        >
          <input
            accept="image/*,.pdf,.txt,.md,.csv,.json,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.zip,.rar,.7z,.mp3,.wav,.mp4,.webm"
            className="hidden"
            onChange={(e) => {
              const f = e.target.files?.[0];
              if (f) void handleUploadFile(f);
            }}
            ref={fileInputRef}
            type="file"
          />
          <button
            className="grid h-7 w-7 shrink-0 place-items-center rounded-full bg-[#b5bac1] text-[var(--bg-composer)] transition hover:bg-white"
            disabled={uploading}
            onClick={() => fileInputRef.current?.click()}
            title="Đính kèm ảnh / tệp tin (PDF, Word, Excel, ZIP...)"
            type="button"
          >
            {uploading ? <span className="text-xs font-bold">…</span> : <PlusIcon size={15} />}
          </button>

          <input
            className="min-w-0 flex-1 bg-transparent text-[15px] text-[#f2f3f5] placeholder-[#72767d] outline-none"
            disabled={sending}
            maxLength={2000}
            onChange={(e) => handleInputChange(e.target.value)}
            placeholder={isDm ? `Nhắn @${channelName}` : `Nhắn #${channelName}`}
            value={input}
          />

          <div className="relative">
            <button
              className="grid h-8 w-8 place-items-center rounded text-[#b5bac1] hover:text-white"
              onClick={() => setComposerEmojiOpen((o) => !o)}
              title="Chèn emoji"
              type="button"
            >
              <SmilePlusIcon size={18} />
            </button>
            {composerEmojiOpen && (
              <div className="absolute bottom-10 right-0 z-30 flex gap-1 rounded-lg border border-white/10 bg-[#121214] p-2 shadow-2xl">
                {QUICK_EMOJIS.map((emoji) => (
                  <button
                    className="grid h-8 w-8 place-items-center rounded text-lg hover:bg-[#26262a]"
                    key={emoji}
                    onClick={() => {
                      setInput((prev) => prev + emoji);
                      setComposerEmojiOpen(false);
                    }}
                    type="button"
                  >
                    {emoji}
                  </button>
                ))}
              </div>
            )}
          </div>

          <button
            className="rounded-lg bg-[#5865f2] px-3.5 py-1.5 text-xs font-semibold text-white transition hover:bg-[#4752c4] disabled:opacity-40"
            disabled={sending || !input.trim()}
            type="submit"
          >
            Gửi
          </button>
        </form>

        <div className="mt-1 h-4 px-1 text-xs text-[#b5bac1]">
          {activeTypers.length > 0 && (
            <span className="inline-flex items-center gap-1.5">
              <span className="inline-flex gap-0.5">
                <span className="h-1.5 w-1.5 animate-bounce rounded-full bg-white" />
                <span className="h-1.5 w-1.5 animate-bounce rounded-full bg-white [animation-delay:120ms]" />
                <span className="h-1.5 w-1.5 animate-bounce rounded-full bg-white [animation-delay:240ms]" />
              </span>
              <strong>{activeTypers.join(", ")}</strong> đang nhập...
            </span>
          )}
        </div>
      </div>

      {lightboxUrl && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/85 p-6 backdrop-blur-sm"
          onClick={() => setLightboxUrl(null)}
        >
          <img
            alt="Xem ảnh phóng to"
            className="max-h-[90vh] max-w-[90vw] rounded-lg shadow-2xl"
            src={lightboxUrl}
          />
        </div>
      )}
    </div>
  );
}
