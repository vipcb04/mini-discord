import axios from "axios";
import { create } from "zustand";
import { http } from "../lib/api/http";
import type {
  ApiEnvelope,
  ChatMessageDto,
  CursorPageResponse,
  ReactionDto,
  RealtimePacket,
  SendMessageResponse,
} from "../types/messaging";

interface MessageState {
  channelId: string | null;
  messages: ChatMessageDto[];
  nextCursor: string | null;
  hasMore: boolean;
  loading: boolean;
  loadingOlder: boolean;
  sending: boolean;
  error: string | null;
  systemNotice: string | null;
  unreadMentions: Record<string, number>;
  unreadChannels: Record<string, number>;
  unreadByServer: Record<string, number>;
  unreadDms: Record<string, number>;
  typingUsers: Record<string, { displayName: string; expiresAt: number }>;
  loadHistory: (channelId: string) => Promise<void>;
  loadOlder: () => Promise<void>;
  sendMessage: (channelId: string, content: string) => Promise<ChatMessageDto | null>;
  sendTyping: (channelId: string, displayName: string) => Promise<void>;
  editMessage: (channelId: string, messageId: string, content: string) => Promise<void>;
  togglePin: (channelId: string, messageId: string) => Promise<void>;
  deleteMessage: (channelId: string, messageId: string) => Promise<void>;
  toggleReaction: (channelId: string, messageId: string, emoji: string) => Promise<void>;
  applyRealtimePacket: (packet: RealtimePacket) => void;
  pruneExpiredTyping: () => void;
  addUnreadMention: (channelId: string) => void;
  recordServerChannelActivity: (serverId: string, channelId: string, senderId: string, myUserId: string) => void;
  recordDmActivity: (channelId: string, senderId: string, myUserId: string) => void;
  markChannelRead: (channelId: string, serverId?: string | null) => void;
  clearNotices: () => void;
}

const extractError = (err: unknown): string => {
  if (axios.isAxiosError(err)) {
    const body = err.response?.data as { message?: string; detail?: string } | undefined;
    return body?.message ?? body?.detail ?? err.message;
  }
  return err instanceof Error ? err.message : "Đã xảy ra lỗi không xác định.";
};

export const useMessageStore = create<MessageState>((set, get) => ({
  channelId: null,
  messages: [],
  nextCursor: null,
  hasMore: false,
  loading: false,
  loadingOlder: false,
  sending: false,
  error: null,
  systemNotice: null,
  unreadMentions: {},
  unreadChannels: {},
  unreadByServer: {},
  unreadDms: {},
  typingUsers: {},

  loadHistory: async (channelId) => {
    set((state) => {
      const nextUnread = { ...state.unreadMentions };
      delete nextUnread[channelId];
      const nextChannels = { ...state.unreadChannels };
      delete nextChannels[channelId];
      const nextDms = { ...state.unreadDms };
      delete nextDms[channelId];
      return {
        channelId,
        messages: [],
        nextCursor: null,
        hasMore: false,
        loading: true,
        error: null,
        systemNotice: null,
        unreadMentions: nextUnread,
        unreadChannels: nextChannels,
        unreadDms: nextDms,
        typingUsers: {},
      };
    });
    try {
      const res = await http.get<ApiEnvelope<CursorPageResponse>>(`/channels/${channelId}/messages`);
      const page = res.data.data;
      set({
        messages: page.messages,
        nextCursor: page.nextCursor,
        hasMore: page.hasMore,
        loading: false,
      });
    } catch (err) {
      set({ loading: false, error: extractError(err) });
    }
  },

  loadOlder: async () => {
    const { channelId, nextCursor, hasMore, loadingOlder } = get();
    if (!channelId || !nextCursor || !hasMore || loadingOlder) return;
    set({ loadingOlder: true, error: null });
    try {
      const res = await http.get<ApiEnvelope<CursorPageResponse>>(
        `/channels/${channelId}/messages?beforeId=${encodeURIComponent(nextCursor)}`,
      );
      const page = res.data.data;
      set((state) => {
        const existingIds = new Set(state.messages.map((m) => m.id));
        const older = page.messages.filter((m) => !existingIds.has(m.id));
        return {
          messages: [...older, ...state.messages],
          nextCursor: page.nextCursor,
          hasMore: page.hasMore,
          loadingOlder: false,
        };
      });
    } catch (err) {
      set({ loadingOlder: false, error: extractError(err) });
    }
  },

  sendMessage: async (channelId, content) => {
    set({ sending: true, error: null, systemNotice: null });
    try {
      const res = await http.post<ApiEnvelope<SendMessageResponse>>(`/channels/${channelId}/messages`, {
        content,
      });
      const data = res.data.data;
      if (data.isCommand) {
        set({ sending: false, systemNotice: data.commandNotice });
        return null;
      }
      if (data.message) {
        const created = data.message;
        set((state) => {
          if (state.messages.some((m) => m.id === created.id)) {
            return { sending: false };
          }
          return { messages: [...state.messages, created], sending: false };
        });
        return created;
      } else {
        set({ sending: false });
        return null;
      }
    } catch (err) {
      set({ sending: false, error: extractError(err) });
      throw err;
    }
  },

  sendTyping: async (channelId, displayName) => {
    try {
      await http.post(`/channels/${channelId}/messages/typing`, { displayName });
    } catch {
      // Best-effort typing signal
    }
  },

  editMessage: async (channelId, messageId, content) => {
    set({ error: null });
    try {
      const res = await http.patch<ApiEnvelope<ChatMessageDto>>(
        `/channels/${channelId}/messages/${messageId}`,
        { content },
      );
      const updated = res.data.data;
      set((state) => ({
        messages: state.messages.map((m) => (m.id === updated.id ? updated : m)),
      }));
    } catch (err) {
      set({ error: extractError(err) });
    }
  },

  togglePin: async (channelId, messageId) => {
    set({ error: null });
    try {
      const res = await http.post<ApiEnvelope<ChatMessageDto>>(
        `/channels/${channelId}/messages/${messageId}/pin`,
      );
      const updated = res.data.data;
      set((state) => ({
        messages: state.messages.map((m) => (m.id === updated.id ? updated : m)),
        systemNotice: updated.pinned ? "📌 Đã ghim tin nhắn." : "Đã bỏ ghim tin nhắn.",
      }));
    } catch (err) {
      set({ error: extractError(err) });
    }
  },

  deleteMessage: async (channelId, messageId) => {
    set({ error: null });
    try {
      await http.delete(`/channels/${channelId}/messages/${messageId}`);
      set((state) => ({
        messages: state.messages.filter((m) => m.id !== messageId),
      }));
    } catch (err) {
      set({ error: extractError(err) });
    }
  },

  toggleReaction: async (channelId, messageId, emoji) => {
    set({ error: null });
    try {
      const res = await http.post<ApiEnvelope<ReactionDto[]>>(
        `/channels/${channelId}/messages/${messageId}/reactions`,
        { emoji },
      );
      const reactions = res.data.data;
      set((state) => ({
        messages: state.messages.map((m) => (m.id === messageId ? { ...m, reactions } : m)),
      }));
    } catch (err) {
      set({ error: extractError(err) });
    }
  },

  applyRealtimePacket: (packet) => {
    const payload = packet.payload;
    switch (packet.eventType) {
      case "MESSAGE_CREATED": {
        const incoming = payload as unknown as ChatMessageDto;
        set((state) => {
          if (state.messages.some((m) => m.id === incoming.id)) return state;
          return { messages: [...state.messages, incoming] };
        });
        break;
      }
      case "MESSAGE_UPDATED": {
        const incoming = payload as unknown as ChatMessageDto;
        set((state) => ({
          messages: state.messages.map((m) => (m.id === incoming.id ? incoming : m)),
        }));
        break;
      }
      case "MESSAGE_DELETED": {
        const deletedId = String(payload.messageId ?? "");
        set((state) => ({
          messages: state.messages.filter((m) => m.id !== deletedId),
        }));
        break;
      }
      case "REACTION_UPDATED": {
        const msgId = String(payload.messageId ?? "");
        const reactions = (payload.reactions as ReactionDto[] | undefined) ?? [];
        set((state) => ({
          messages: state.messages.map((m) => (m.id === msgId ? { ...m, reactions } : m)),
        }));
        break;
      }
      case "CHANNEL_CLEARED": {
        const chId = get().channelId;
        if (chId) {
          void get().loadHistory(chId);
        }
        break;
      }
      case "SYSTEM_COMMAND_EXECUTED": {
        const notice = String(payload.notice ?? "");
        if (notice) {
          set({ systemNotice: notice });
        }
        break;
      }
      case "USER_TYPING": {
        const userId = String(payload.userId ?? "");
        const displayName = String(payload.displayName ?? `User #${userId}`);
        if (userId) {
          set((state) => ({
            typingUsers: {
              ...state.typingUsers,
              [userId]: { displayName, expiresAt: Date.now() + 4000 },
            },
          }));
        }
        break;
      }
      default:
        break;
    }
  },

  pruneExpiredTyping: () => {
    const now = Date.now();
    set((state) => {
      const next: Record<string, { displayName: string; expiresAt: number }> = {};
      let changed = false;
      for (const [uid, info] of Object.entries(state.typingUsers)) {
        if (info.expiresAt > now) {
          next[uid] = info;
        } else {
          changed = true;
        }
      }
      return changed ? { typingUsers: next } : state;
    });
  },

  addUnreadMention: (channelId) => {
    set((state) => {
      if (state.channelId === channelId) return state;
      return {
        unreadMentions: {
          ...state.unreadMentions,
          [channelId]: (state.unreadMentions[channelId] ?? 0) + 1,
        },
      };
    });
  },

  recordServerChannelActivity: (serverId, channelId, senderId, myUserId) => {
    set((state) => {
      if (senderId === myUserId || state.channelId === channelId) return state;
      return {
        unreadChannels: {
          ...state.unreadChannels,
          [channelId]: (state.unreadChannels[channelId] ?? 0) + 1,
        },
        unreadByServer: {
          ...state.unreadByServer,
          [serverId]: (state.unreadByServer[serverId] ?? 0) + 1,
        },
      };
    });
  },

  recordDmActivity: (channelId, senderId, myUserId) => {
    set((state) => {
      if (senderId === myUserId || state.channelId === channelId) return state;
      return {
        unreadDms: {
          ...state.unreadDms,
          [channelId]: (state.unreadDms[channelId] ?? 0) + 1,
        },
      };
    });
  },

  markChannelRead: (channelId, serverId) => {
    set((state) => {
      const prevCh = state.unreadChannels[channelId] ?? 0;
      const nextChannels = { ...state.unreadChannels };
      delete nextChannels[channelId];
      const nextMentions = { ...state.unreadMentions };
      delete nextMentions[channelId];
      const nextDms = { ...state.unreadDms };
      delete nextDms[channelId];
      const nextByServer = { ...state.unreadByServer };
      if (serverId && prevCh > 0) {
        const remaining = Math.max(0, (nextByServer[serverId] ?? 0) - prevCh);
        if (remaining === 0) delete nextByServer[serverId];
        else nextByServer[serverId] = remaining;
      }
      return {
        unreadChannels: nextChannels,
        unreadMentions: nextMentions,
        unreadDms: nextDms,
        unreadByServer: nextByServer,
      };
    });
  },

  clearNotices: () => set({ error: null, systemNotice: null }),
}));
