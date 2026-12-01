import { create } from "zustand";
import { errorMessage, http } from "../lib/api/http";
import type { ServerMembership } from "../types/workspace";

interface ServerState {
  servers: ServerMembership[];
  selectedServerId: string | null;
  loading: boolean;
  error: string | null;
  fetchServers: () => Promise<void>;
  selectServer: (id: string | null) => void;
  createServer: (name: string) => Promise<ServerMembership>;
  joinByInvite: (code: string) => Promise<string>;
}

export const useServerStore = create<ServerState>((set, get) => ({
  servers: [],
  selectedServerId: null,
  loading: false,
  error: null,
  fetchServers: async () => {
    set({ loading: true, error: null });
    try {
      const response = await http.get<ServerMembership[]>("/servers");
      const servers = response.data;
      const selectedServerId = servers.some((server) => server.id === get().selectedServerId)
        ? get().selectedServerId
        : servers[0]?.id ?? null;
      set({ servers, selectedServerId });
    } catch (error) {
      set({ error: errorMessage(error) });
      throw error;
    } finally {
      set({ loading: false });
    }
  },
  selectServer: (id) => set({ selectedServerId: id }),
  createServer: async (name) => {
    const response = await http.post<ServerMembership>("/servers", { name });
    const server = { ...response.data, admin: true };
    set((state) => ({
      servers: [...state.servers, server],
      selectedServerId: server.id,
    }));
    return server;
  },
  joinByInvite: async (code) => {
    const response = await http.post<{ serverId: string }>(
      `/invites/${encodeURIComponent(code)}/join`,
    );
    await get().fetchServers();
    get().selectServer(response.data.serverId);
    return response.data.serverId;
  },
}));
