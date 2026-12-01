import { create } from "zustand";
import { persist } from "zustand/middleware";
import type { AuthResponse, AuthUser } from "../types/workspace";

interface AuthState {
  token: string | null;
  user: AuthUser | null;
  setSession: (response: AuthResponse) => void;
  setUser: (user: AuthUser) => void;
  logout: () => void;
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      token: null,
      user: null,
      setSession: (response) =>
        set({
          token: response.accessToken,
          user: {
            userId: response.userId,
            email: response.email,
            displayName: response.displayName,
            avatarUrl: response.avatarUrl,
          },
        }),
      setUser: (user) => set({ user }),
      logout: () => set({ token: null, user: null }),
    }),
    { name: "mini-discord-auth" },
  ),
);
