import { useEffect, useRef, useState, type FormEvent } from "react";
import { errorMessage, http } from "../lib/api/http";
import { useAuthStore } from "../stores/authStore";
import { avatarBgColor, STATUS_META, useEngagementUiStore } from "../stores/engagementUiStore";
import { useServerStore } from "../stores/serverStore";
import { APP_THEMES, useThemeStore } from "../stores/themeStore";
import type { ApiEnvelope } from "../types/messaging";
import type { AuthUser } from "../types/workspace";

interface ProfileDialogProps {
  onClose: () => void;
}

const BANNER_SWATCHES = [
  { color: "#eb459e", label: "Hồng Discord" },
  { color: "#5865f2", label: "Blurple" },
  { color: "#23a55a", label: "Xanh lá" },
  { color: "#f0b232", label: "Vàng" },
  { color: "#da373c", label: "Đỏ" },
  { color: "#2b2d31", label: "Tối" },
];

type TabMode = "profile" | "theme" | "password";

export function ProfileDialog({ onClose }: ProfileDialogProps) {
  const user = useAuthStore((state) => state.user);
  const setUser = useAuthStore((state) => state.setUser);
  const theme = useThemeStore((s) => s.theme);
  const setTheme = useThemeStore((s) => s.setTheme);
  const myStatus = useEngagementUiStore((s) => s.myStatus);
  const fetchDirectory = useEngagementUiStore((s) => s.fetchDirectory);
  const fetchMembers = useEngagementUiStore((s) => s.fetchMembers);
  const selectedServerId = useServerStore((s) => s.selectedServerId);

  const [tab, setTab] = useState<TabMode>("profile");

  // Profile fields
  const [displayName, setDisplayName] = useState(user?.displayName ?? "");
  const [avatarUrl, setAvatarUrl] = useState(user?.avatarUrl ?? "");
  const [bio, setBio] = useState(user?.bio ?? "");
  const [bannerColor, setBannerColor] = useState(user?.bannerColor || "#eb459e");
  const [uploadingAvatar, setUploadingAvatar] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  // Password fields
  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");

  const avatarInputRef = useRef<HTMLInputElement | null>(null);

  useEffect(() => {
    void http
      .get<AuthUser>("/users/me")
      .then((res) => {
        const fresh = res.data;
        setUser(fresh);
        setDisplayName(fresh.displayName);
        setAvatarUrl(fresh.avatarUrl ?? "");
        setBio(fresh.bio ?? "");
        setBannerColor(fresh.bannerColor || "#eb459e");
      })
      .catch(() => undefined);
  }, [setUser]);

  const handleAvatarFile = async (file: File) => {
    setUploadingAvatar(true);
    setError(null);
    setSuccess(null);
    try {
      const formData = new FormData();
      formData.append("file", file);
      const res = await http.post<ApiEnvelope<{ publicUrl: string }>>(
        "/engagement/attachments/avatar",
        formData,
        { headers: { "Content-Type": "multipart/form-data" } },
      );
      setAvatarUrl(res.data.data.publicUrl);
    } catch (uploadErr) {
      setError(errorMessage(uploadErr));
    } finally {
      setUploadingAvatar(false);
      if (avatarInputRef.current) avatarInputRef.current.value = "";
    }
  };

  const submitProfile = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setSaving(true);
    setError(null);
    setSuccess(null);
    try {
      const response = await http.put<AuthUser>("/users/me", {
        displayName: displayName.trim(),
        avatarUrl: avatarUrl.trim() || null,
        bio: bio.trim() || "",
        bannerColor: bannerColor || "#eb459e",
      });
      setUser(response.data);
      void fetchDirectory();
      if (selectedServerId) {
        void fetchMembers(selectedServerId);
      }
      setSuccess("Đã cập nhật hồ sơ thành công!");
    } catch (saveError) {
      setError(errorMessage(saveError));
    } finally {
      setSaving(false);
    }
  };

  const submitPassword = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setError(null);
    setSuccess(null);
    if (newPassword.length < 8) {
      setError("Mật khẩu mới phải có ít nhất 8 ký tự.");
      return;
    }
    if (newPassword !== confirmPassword) {
      setError("Mật khẩu xác nhận không khớp.");
      return;
    }
    setSaving(true);
    try {
      await http.put("/users/me/password", {
        currentPassword,
        newPassword,
      });
      setCurrentPassword("");
      setNewPassword("");
      setConfirmPassword("");
      setSuccess("Đã đổi mật khẩu thành công!");
    } catch (pwError) {
      setError(errorMessage(pwError));
    } finally {
      setSaving(false);
    }
  };

  const initial = (displayName || user?.displayName || "U").slice(0, 1).toUpperCase();
  const handle = (user?.email?.split("@")[0] ?? "user").toLowerCase();

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4 backdrop-blur-sm"
      onClick={onClose}
    >
      <div
        className="w-full max-w-[440px] overflow-hidden rounded-2xl border border-white/10 bg-[#1a1a1e] shadow-2xl"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Discord-style Colored Banner */}
        <div
          className="relative h-28 w-full transition-colors"
          style={{ backgroundColor: bannerColor }}
        >
          <button
            aria-label="Đóng"
            className="absolute right-3 top-3 grid h-8 w-8 place-items-center rounded-full bg-black/45 text-sm text-white/90 transition hover:bg-black/70"
            onClick={onClose}
            type="button"
          >
            ✕
          </button>

          {/* Quick Banner Swatches */}
          {tab === "profile" && (
            <div className="absolute bottom-2.5 right-3 flex items-center gap-1.5 rounded-full bg-black/45 px-2 py-1 backdrop-blur-sm">
              {BANNER_SWATCHES.map((swatch) => (
                <button
                  aria-label={swatch.label}
                  className={`h-4 w-4 rounded-full border transition ${
                    bannerColor === swatch.color ? "scale-110 border-white" : "border-white/30 hover:scale-105"
                  }`}
                  key={swatch.color}
                  onClick={() => setBannerColor(swatch.color)}
                  style={{ backgroundColor: swatch.color }}
                  title={swatch.label}
                  type="button"
                />
              ))}
            </div>
          )}
        </div>

        {/* Overlapping Click-to-Upload Avatar + Live Preview Header */}
        <div className="relative px-5 pb-5">
          <div className="flex items-end justify-between">
            <div className="relative -mt-12">
              <input
                accept="image/jpeg,image/png,image/gif,image/webp"
                className="hidden"
                onChange={(e) => {
                  const file = e.target.files?.[0];
                  if (file) void handleAvatarFile(file);
                }}
                ref={avatarInputRef}
                type="file"
              />
              <button
                className="group relative block h-24 w-24 overflow-hidden rounded-full border-[6px] border-[#1a1a1e] bg-[#121214]"
                disabled={uploadingAvatar}
                onClick={() => avatarInputRef.current?.click()}
                title="Bấm để đổi ảnh đại diện"
                type="button"
              >
                {avatarUrl ? (
                  <img alt={displayName} className="h-full w-full object-cover" src={avatarUrl} />
                ) : (
                  <span
                    className={`grid h-full w-full place-items-center text-3xl font-extrabold text-white ${avatarBgColor(
                      user?.userId ?? "0",
                    )}`}
                  >
                    {initial}
                  </span>
                )}
                <span className="absolute inset-0 flex flex-col items-center justify-center bg-black/60 text-white opacity-0 transition group-hover:opacity-100">
                  <span className="text-lg">✎</span>
                  <span className="text-[10px] font-bold uppercase tracking-wide">
                    {uploadingAvatar ? "Đang tải..." : "Đổi ảnh"}
                  </span>
                </span>
              </button>
              <span
                className={`absolute bottom-1.5 right-1.5 h-5 w-5 rounded-full border-[3.5px] border-[#1a1a1e] ${STATUS_META[myStatus].dotClass}`}
                title={STATUS_META[myStatus].label}
              />
            </div>

            {avatarUrl && tab === "profile" && (
              <button
                className="mb-1 text-xs text-[#949ba4] hover:text-red-300"
                onClick={() => setAvatarUrl("")}
                type="button"
              >
                Gỡ ảnh đại diện
              </button>
            )}
          </div>

          <div className="mt-2">
            <h2 className="text-xl font-extrabold text-white">{displayName || user?.displayName}</h2>
            <p className="text-xs text-[#949ba4]">
              {handle} · {user?.email}
            </p>
          </div>

          {/* Tabs: Profile / Theme / Change Password */}
          <div className="mt-4 grid grid-cols-3 gap-1 rounded-xl bg-[var(--bg-rail)] p-1">
            <button
              className={`rounded-lg py-1.5 text-xs font-semibold transition ${
                tab === "profile" ? "bg-[var(--accent)] text-white" : "text-[#949ba4] hover:text-white"
              }`}
              onClick={() => {
                setTab("profile");
                setError(null);
                setSuccess(null);
              }}
              type="button"
            >
              Hồ sơ
            </button>
            <button
              className={`rounded-lg py-1.5 text-xs font-semibold transition ${
                tab === "theme" ? "bg-[var(--accent)] text-white" : "text-[#949ba4] hover:text-white"
              }`}
              onClick={() => {
                setTab("theme");
                setError(null);
                setSuccess(null);
              }}
              type="button"
            >
              Giao diện
            </button>
            <button
              className={`rounded-lg py-1.5 text-xs font-semibold transition ${
                tab === "password" ? "bg-[var(--accent)] text-white" : "text-[#949ba4] hover:text-white"
              }`}
              onClick={() => {
                setTab("password");
                setError(null);
                setSuccess(null);
              }}
              type="button"
            >
              Mật khẩu
            </button>
          </div>

          {error && (
            <p className="mt-3 rounded-lg border border-[#f23f43]/40 bg-[#f23f43]/15 px-3 py-2 text-xs text-red-200">
              {error}
            </p>
          )}
          {success && (
            <p className="mt-3 rounded-lg border border-[#23a55a]/40 bg-[#23a55a]/15 px-3 py-2 text-xs text-emerald-200">
              {success}
            </p>
          )}

          {tab === "profile" ? (
            <form className="mt-4 space-y-3.5" onSubmit={(e) => void submitProfile(e)}>
              <label className="block text-xs font-bold uppercase tracking-wider text-[#b5bac1]">
                Tên hiển thị
                <input
                  className="field mt-1.5 font-normal normal-case tracking-normal"
                  maxLength={100}
                  onChange={(e) => setDisplayName(e.target.value)}
                  required
                  value={displayName}
                />
              </label>

              <label className="block text-xs font-bold uppercase tracking-wider text-[#b5bac1]">
                <div className="flex items-center justify-between">
                  <span>Tiểu sử / Giới thiệu</span>
                  <span className="font-normal text-[#72767d]">{bio.length}/300</span>
                </div>
                <textarea
                  className="field mt-1.5 min-h-[82px] resize-none font-normal normal-case tracking-normal"
                  maxLength={300}
                  onChange={(e) => setBio(e.target.value)}
                  placeholder="Chia sẻ một sự thật thú vị về bản thân bạn..."
                  value={bio}
                />
              </label>

              <div className="flex justify-end gap-2 pt-2">
                <button className="secondary-button px-4 py-2 text-xs" disabled={saving} onClick={onClose} type="button">
                  Đóng
                </button>
                <button
                  className="primary-button px-4 py-2 text-xs"
                  disabled={saving || uploadingAvatar || !displayName.trim()}
                  type="submit"
                >
                  {saving ? "Đang lưu..." : "Lưu thay đổi"}
                </button>
              </div>
            </form>
          ) : tab === "theme" ? (
            <div className="mt-4 space-y-2.5">
              <p className="text-xs text-[#949ba4]">
                Chọn bảng màu yêu thích — thay đổi áp dụng ngay lập tức theo phong cách Discord / RustCord.
              </p>
              <div className="grid grid-cols-2 gap-2.5">
                {APP_THEMES.map((item) => {
                  const active = theme === item.id;
                  return (
                    <button
                      className={`rounded-xl border p-3 text-left transition ${
                        active
                          ? "border-[var(--accent)] bg-[var(--accent)]/15"
                          : "border-white/10 bg-[var(--bg-rail)] hover:border-white/25"
                      }`}
                      key={item.id}
                      onClick={() => setTheme(item.id)}
                      type="button"
                    >
                      <div className="mb-2 flex items-center gap-1.5">
                        {item.preview.map((c, idx) => (
                          <span
                            className="h-4 w-4 rounded-full border border-white/15"
                            key={idx}
                            style={{ backgroundColor: c }}
                          />
                        ))}
                        {active && <span className="ml-auto text-[10px] font-bold text-[#c9cdfb]">Đang dùng</span>}
                      </div>
                      <p className="text-xs font-bold text-white">{item.name}</p>
                      <p className="mt-0.5 text-[11px] text-[#949ba4]">{item.desc}</p>
                    </button>
                  );
                })}
              </div>
              <div className="flex justify-end pt-2">
                <button className="primary-button px-4 py-2 text-xs" onClick={onClose} type="button">
                  Xong
                </button>
              </div>
            </div>
          ) : (
            <form className="mt-4 space-y-3.5" onSubmit={(e) => void submitPassword(e)}>
              <label className="block text-xs font-bold uppercase tracking-wider text-[#b5bac1]">
                Mật khẩu hiện tại
                <input
                  autoComplete="current-password"
                  className="field mt-1.5 font-normal normal-case tracking-normal"
                  onChange={(e) => setCurrentPassword(e.target.value)}
                  required
                  type="password"
                  value={currentPassword}
                />
              </label>

              <label className="block text-xs font-bold uppercase tracking-wider text-[#b5bac1]">
                Mật khẩu mới (tối thiểu 8 ký tự)
                <input
                  autoComplete="new-password"
                  className="field mt-1.5 font-normal normal-case tracking-normal"
                  minLength={8}
                  onChange={(e) => setNewPassword(e.target.value)}
                  required
                  type="password"
                  value={newPassword}
                />
              </label>

              <label className="block text-xs font-bold uppercase tracking-wider text-[#b5bac1]">
                Xác nhận mật khẩu mới
                <input
                  autoComplete="new-password"
                  className="field mt-1.5 font-normal normal-case tracking-normal"
                  minLength={8}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                  required
                  type="password"
                  value={confirmPassword}
                />
              </label>

              <div className="flex justify-end gap-2 pt-2">
                <button className="secondary-button px-4 py-2 text-xs" disabled={saving} onClick={onClose} type="button">
                  Đóng
                </button>
                <button
                  className="primary-button px-4 py-2 text-xs"
                  disabled={saving || !currentPassword || !newPassword || !confirmPassword}
                  type="submit"
                >
                  {saving ? "Đang đổi..." : "Đổi mật khẩu"}
                </button>
              </div>
            </form>
          )}
        </div>
      </div>
    </div>
  );
}
