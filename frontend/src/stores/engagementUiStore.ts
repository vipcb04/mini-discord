import { create } from "zustand";
import { http } from "../lib/api/http";
import type { ApiEnvelope } from "../types/messaging";

export type PresenceStatus = "ONLINE" | "IDLE" | "DO_NOT_DISTURB" | "OFFLINE";

export interface ServerMemberProfile {
  userId: string;
  displayName: string;
  avatarUrl: string | null;
  roleName: "Owner" | "Admin" | "Mod" | "Member" | string;
  admin: boolean;
  owner?: boolean;
  roleIds?: string[];
}

export interface PresenceSnapshot {
  userId: string;
  status: PresenceStatus;
  channelId: string | null;
}

export interface InboxNotification {
  id: string;
  channelId: string;
  snippet: string;
  receivedAt: string;
}

export interface DmConversationDto {
  channelId: string;
  peerUserId: string;
  createdAt: string;
}

export interface DirectoryUser {
  userId: string;
  displayName: string;
  avatarUrl: string | null;
  bio?: string | null;
  bannerColor?: string | null;
}

interface EngagementUiState {
  members: ServerMemberProfile[];
  membersById: Record<string, ServerMemberProfile>;
  directory: DirectoryUser[];
  directoryById: Record<string, DirectoryUser>;
  dms: DmConversationDto[];
  presenceByUserId: Record<string, PresenceStatus>;
  myStatus: PresenceStatus;
  notifications: InboxNotification[];
  unreadInboxCount: number;
  activeToast: InboxNotification | null;
  nodeInstanceId: string | null;
  fetchMembers: (serverId: string) => Promise<void>;
  fetchDirectory: () => Promise<void>;
  fetchDms: () => Promise<void>;
  openOrCreateDm: (targetUserId: string) => Promise<DmConversationDto>;
  fetchPresence: () => Promise<void>;
  fetchNodeHealth: () => Promise<void>;
  setMyStatus: (status: PresenceStatus, channelId: string | null) => Promise<void>;
  sendHeartbeat: (channelId: string | null) => Promise<void>;
  pushNotification: (channelId: string, snippet: string) => void;
  clearToast: () => void;
  markInboxRead: () => void;
  clearServerMembers: () => void;
}

export const STATUS_META: Record<
  PresenceStatus,
  { label: string; dotClass: string; desc: string }
> = {
  ONLINE: {
    label: "Trực tuyến",
    dotClass: "bg-[#23a55a]",
    desc: "Hiển thị đang hoạt động",
  },
  IDLE: {
    label: "Chờ (Idle)",
    dotClass: "bg-[#f0b232]",
    desc: "Tạm vắng mặt",
  },
  DO_NOT_DISTURB: {
    label: "Không làm phiền",
    dotClass: "bg-[#f23f43]",
    desc: "Tắt thông báo nổi",
  },
  OFFLINE: {
    label: "Ngoại tuyến",
    dotClass: "bg-[#80848e]",
    desc: "Ẩn trạng thái",
  },
};

export const roleTextColor = (roleName?: string): string => {
  if (roleName === "Owner") return "text-[#f0b232]";
  if (roleName === "Admin") return "text-[#f23f43]";
  if (roleName === "Mod") return "text-[#38bdf8]";
  return "text-[#f2f3f5]";
};

export const avatarBgColor = (seed: string): string => {
  const palette = [
    "bg-[#5865f2]",
    "bg-[#23a55a]",
    "bg-[#eb459e]",
    "bg-[#f0b232]",
    "bg-[#00a8fc]",
    "bg-[#9b59b6]",
  ];
  let hash = 0;
  for (let i = 0; i < seed.length; i += 1) {
    hash = (hash * 31 + seed.charCodeAt(i)) | 0;
  }
  return palette[Math.abs(hash) % palette.length];
};

export const useEngagementUiStore = create<EngagementUiState>((set, get) => ({
  members: [],
  membersById: {},
  directory: [],
  directoryById: {},
  dms: [],
  presenceByUserId: {},
  myStatus: "ONLINE",
  notifications: [],
  unreadInboxCount: 0,
  activeToast: null,
  nodeInstanceId: null,

  fetchDirectory: async () => {
    try {
      const res = await http.get<DirectoryUser[]>("/users/directory");
      const list = Array.isArray(res.data) ? res.data : [];
      const byId: Record<string, DirectoryUser> = {};
      for (const u of list) byId[u.userId] = u;
      set({ directory: list, directoryById: byId });
    } catch {
      // Ignore
    }
  },

  fetchDms: async () => {
    try {
      const res = await http.get<ApiEnvelope<DmConversationDto[]>>("/dms");
      set({ dms: res.data?.data ?? [] });
    } catch {
      // Ignore
    }
  },

  openOrCreateDm: async (targetUserId) => {
    const res = await http.post<ApiEnvelope<DmConversationDto>>(`/dms/${targetUserId}`);
    const dm = res.data.data;
    set((state) => {
      const exists = state.dms.some((d) => d.channelId === dm.channelId);
      return exists ? state : { dms: [dm, ...state.dms] };
    });
    return dm;
  },

  fetchMembers: async (serverId) => {
    try {
      const res = await http.get<ServerMemberProfile[]>(`/servers/${serverId}/members`);
      const list = Array.isArray(res.data) ? res.data : [];
      const byId: Record<string, ServerMemberProfile> = {};
      for (const m of list) {
        byId[m.userId] = m;
      }
      set({ members: list, membersById: byId });
    } catch {
      // Keep previous members on transient error
    }
  },

  fetchPresence: async () => {
    try {
      const res = await http.get<ApiEnvelope<PresenceSnapshot[]>>("/engagement/presence");
      const list = res.data?.data ?? [];
      const map: Record<string, PresenceStatus> = {};
      for (const snap of list) {
        map[snap.userId] = snap.status;
      }
      set({ presenceByUserId: map });
    } catch {
      // Ignore transient error
    }
  },

  fetchNodeHealth: async () => {
    try {
      const res = await http.get<ApiEnvelope<{ status: string; instanceId: string }>>("/health");
      const instanceId = res.data?.data?.instanceId ?? null;
      if (instanceId) {
        set({ nodeInstanceId: instanceId });
      }
    } catch {
      // Ignore
    }
  },

  setMyStatus: async (nextStatus, channelId) => {
    set({ myStatus: nextStatus });
    try {
      await http.post("/engagement/presence/heartbeat", {
        status: nextStatus,
        channelId,
      });
      await get().fetchPresence();
    } catch {
      // Ignore
    }
  },

  sendHeartbeat: async (channelId) => {
    const status = document.hidden ? "OFFLINE" : get().myStatus;
    try {
      await http.post("/engagement/presence/heartbeat", { status, channelId });
    } catch {
      // Ignore
    }
  },

  pushNotification: (channelId, snippet) => {
    const item: InboxNotification = {
      id: `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
      channelId,
      snippet,
      receivedAt: new Date().toISOString(),
    };
    set((state) => ({
      notifications: [item, ...state.notifications].slice(0, 20),
      unreadInboxCount: state.unreadInboxCount + 1,
      activeToast: item,
    }));
  },

  clearToast: () => set({ activeToast: null }),
  markInboxRead: () => set({ unreadInboxCount: 0 }),
  clearServerMembers: () => set({ members: [], membersById: {} }),
}));
