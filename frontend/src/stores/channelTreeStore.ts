import { create } from "zustand";
import { http } from "../lib/api/http";
import type { ChannelNodeDto, ServerRole, ServerTreeDto } from "../types/workspace";

interface ChannelTreeState {
  tree: ServerTreeDto | null;
  roles: ServerRole[];
  loading: boolean;
  error: string | null;
  fetchTree: (serverId: string) => Promise<void>;
  clear: () => void;
}

export const useChannelTreeStore = create<ChannelTreeState>((set) => ({
  tree: null,
  roles: [],
  loading: false,
  error: null,
  fetchTree: async (serverId) => {
    set({ loading: true, error: null });
    try {
      const [treeResponse, rolesResponse] = await Promise.all([
        http.get<ServerTreeDto>(`/servers/${serverId}/tree`),
        http.get<ServerRole[]>(`/servers/${serverId}/roles`),
      ]);
      set({ tree: treeResponse.data, roles: rolesResponse.data });
    } catch (error) {
      set({
        tree: null,
        error: error instanceof Error ? error.message : "Không thể tải cây kênh.",
      });
      throw error;
    } finally {
      set({ loading: false });
    }
  },
  clear: () => set({ tree: null, roles: [], error: null }),
}));
