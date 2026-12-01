import { create } from "zustand";
import type { UserNotification } from "../types/messaging";

interface EngagementState {
  mentionCount: number;
  unreadChannels: Record<string, number>;
  channelMentions: Record<string, number>;
  serverMentions: Record<string, number>;
  toasts: Array<{ id: number; text: string; channelId: string | null }>;
  setMentionCount: (count: number) => void;
  setUnreadChannels: (counts: Record<string, number>) => void;
  setChannelMentions: (counts: Record<string, number>) => void;
  setServerMentions: (counts: Record<string, number>) => void;
  clearChannelUnread: (channelId: string, serverId: string) => void;
  clearMentions: () => void;
  receiveNotification: (notification: UserNotification) => void;
  dismissToast: (id: number) => void;
}

let toastId = 0;

export const useEngagementStore = create<EngagementState>((set) => ({
  mentionCount: 0,
  unreadChannels: {},
  channelMentions: {},
  serverMentions: {},
  toasts: [],
  setMentionCount: (mentionCount) => set({ mentionCount }),
  setUnreadChannels: (unreadChannels) => set({ unreadChannels }),
  setChannelMentions: (channelMentions) => set({ channelMentions }),
  setServerMentions: (serverMentions) => set({ serverMentions }),
  clearChannelUnread: (channelId, serverId) => set((state) => {
    const unreadChannels = { ...state.unreadChannels };
    const channelMentions = { ...state.channelMentions };
    const serverMentions = { ...state.serverMentions };
    const channelMentionCount = channelMentions[channelId] ?? 0;
    serverMentions[serverId] = Math.max(
      0,
      (serverMentions[serverId] ?? 0) - channelMentionCount,
    );
    delete unreadChannels[channelId];
    delete channelMentions[channelId];
    return {
      unreadChannels,
      channelMentions,
      serverMentions,
      mentionCount: Math.max(0, state.mentionCount - channelMentionCount),
    };
  }),
  clearMentions: () => set({ mentionCount: 0, channelMentions: {}, serverMentions: {} }),
  receiveNotification: (notification) => set((state) => {
    const unreadChannels = { ...state.unreadChannels };
    const channelMentions = { ...state.channelMentions };
    const serverMentions = { ...state.serverMentions };
    if (notification.type === "CHANNEL_UNREAD" && notification.channelId) {
      unreadChannels[notification.channelId] = notification.unreadCount;
    }
    if (notification.type === "MENTION_COUNT" && notification.channelId && notification.serverId) {
      channelMentions[notification.channelId] = notification.channelMentionCount;
      serverMentions[notification.serverId] = notification.serverMentionCount;
    }
    const shouldToast = notification.type === "MENTION" || notification.type === "MODERATION";
    const text = notification.snippet ?? "Bạn có thông báo mới.";
    const toasts = shouldToast
      ? [...state.toasts, { id: ++toastId, text, channelId: notification.channelId }].slice(-4)
      : state.toasts;
    return {
      unreadChannels,
      channelMentions,
      serverMentions,
      mentionCount: notification.mentionCount,
      toasts,
    };
  }),
  dismissToast: (id) => set((state) => ({
    toasts: state.toasts.filter((toast) => toast.id !== id),
  })),
}));
