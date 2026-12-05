import { create } from "zustand";

export type AppTheme = "onyx" | "ash" | "midnight" | "dusk";

export const APP_THEMES: { id: AppTheme; name: string; desc: string; preview: [string, string, string] }[] = [
  { id: "onyx", name: "Onyx", desc: "Discord 2025/2026 chuẩn tối sâu", preview: ["#121214", "#1a1a1e", "#5865f2"] },
  { id: "ash", name: "Ash", desc: "Discord Classic xám tro dịu mắt", preview: ["#1e1f22", "#313338", "#5865f2"] },
  { id: "midnight", name: "Midnight", desc: "Đen xanh OLED phong cách RustCord", preview: ["#090a0f", "#131620", "#6366f1"] },
  { id: "dusk", name: "Nitro Dusk", desc: "Tím hoàng hôn hiện đại", preview: ["#15121c", "#211b2e", "#a855f7"] },
];

const STORAGE_KEY = "mini-discord-theme";

function readInitialTheme(): AppTheme {
  try {
    const saved = localStorage.getItem(STORAGE_KEY) as AppTheme | null;
    if (saved && APP_THEMES.some((t) => t.id === saved)) {
      document.documentElement.setAttribute("data-theme", saved);
      return saved;
    }
  } catch {
    // Ignore storage errors
  }
  document.documentElement.setAttribute("data-theme", "onyx");
  return "onyx";
}

interface ThemeState {
  theme: AppTheme;
  setTheme: (theme: AppTheme) => void;
}

export const useThemeStore = create<ThemeState>((set) => ({
  theme: readInitialTheme(),
  setTheme: (theme) => {
    document.documentElement.setAttribute("data-theme", theme);
    try {
      localStorage.setItem(STORAGE_KEY, theme);
    } catch {
      // Ignore
    }
    set({ theme });
  },
}));
