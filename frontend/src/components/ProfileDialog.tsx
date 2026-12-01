import { useState, type FormEvent } from "react";
import { errorMessage, http } from "../lib/api/http";
import { useAuthStore } from "../stores/authStore";
import type { AuthUser } from "../types/workspace";
import { Dialog } from "./Dialog";

interface ProfileDialogProps {
  onClose: () => void;
}

export function ProfileDialog({ onClose }: ProfileDialogProps) {
  const user = useAuthStore((state) => state.user);
  const setUser = useAuthStore((state) => state.setUser);
  const [displayName, setDisplayName] = useState(user?.displayName ?? "");
  const [avatarUrl, setAvatarUrl] = useState(user?.avatarUrl ?? "");
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      const response = await http.put<AuthUser>("/users/me", {
        displayName: displayName.trim(),
        avatarUrl: avatarUrl.trim() || null,
      });
      setUser(response.data);
      onClose();
    } catch (saveError) {
      setError(errorMessage(saveError));
    } finally {
      setSaving(false);
    }
  };

  return (
    <Dialog onClose={onClose} title="Hồ sơ">
      <form className="space-y-4" onSubmit={(event) => void submit(event)}>
        <p className="text-sm text-muted">{user?.email}</p>
        <label className="block text-sm text-slate-200">
          Tên hiển thị
          <input
            autoFocus
            className="field mt-2"
            maxLength={100}
            onChange={(event) => setDisplayName(event.target.value)}
            required
            value={displayName}
          />
        </label>
        <label className="block text-sm text-slate-200">
          Avatar URL
          <input
            className="field mt-2"
            maxLength={2048}
            onChange={(event) => setAvatarUrl(event.target.value)}
            placeholder="https://example.com/avatar.png"
            type="url"
            value={avatarUrl}
          />
        </label>
        {error && <p className="rounded-lg bg-red-500/10 p-3 text-sm text-red-300">{error}</p>}
        <div className="flex justify-end gap-3">
          <button className="secondary-button" disabled={saving} onClick={onClose} type="button">
            Hủy
          </button>
          <button className="primary-button" disabled={saving || !displayName.trim()} type="submit">
            {saving ? "Đang lưu..." : "Lưu hồ sơ"}
          </button>
        </div>
      </form>
    </Dialog>
  );
}
