import { useEffect, useState } from "react";
import { errorMessage, http } from "../lib/api/http";
import type { ChannelNodeDto, PermissionOverwrite, ServerRole } from "../types/workspace";
import { Dialog } from "./Dialog";

const VIEW_CHANNEL = 1;
const SEND_MESSAGE = 2;
const PERMISSIONS = [
  { bit: VIEW_CHANNEL, label: "Xem kênh" },
  { bit: SEND_MESSAGE, label: "Gửi tin nhắn" },
] as const;

interface PermissionDialogProps {
  channel: ChannelNodeDto;
  roles: ServerRole[];
  onClose: () => void;
  onSaved: () => Promise<void>;
}

type RolePermissions = Record<string, Record<number, boolean>>;

const isAllowed = (
  role: ServerRole,
  bit: number,
  inherited: PermissionOverwrite,
  roleOverwrite: PermissionOverwrite | undefined,
): boolean => {
  if (roleOverwrite && ((roleOverwrite.allowMask | roleOverwrite.denyMask) & bit) !== 0) {
    return (roleOverwrite.allowMask & bit) !== 0;
  }
  if (((inherited.allowMask | inherited.denyMask) & bit) !== 0) {
    return (inherited.allowMask & bit) !== 0;
  }
  return (role.permissions & bit) !== 0;
};

export function PermissionDialog({ channel, roles, onClose, onSaved }: PermissionDialogProps) {
  const [syncPermissions, setSyncPermissions] = useState(channel.syncPermissions);
  const [rolePermissions, setRolePermissions] = useState<RolePermissions>({});
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const initial: RolePermissions = {};
    for (const role of roles) {
      initial[role.id] = {};
      for (const permission of PERMISSIONS) {
        initial[role.id][permission.bit] = isAllowed(
          role,
          permission.bit,
          channel,
          channel.roleOverwrites[role.id],
        );
      }
    }
    setRolePermissions(initial);
  }, [channel, roles]);

  const toggle = (roleId: string, bit: number, allowed: boolean) => {
    setRolePermissions((current) => ({
      ...current,
      [roleId]: { ...current[roleId], [bit]: allowed },
    }));
  };

  const save = async () => {
    setSaving(true);
    setError(null);
    try {
      const roleOverwrites = syncPermissions
        ? []
        : roles.map((role) => {
            let allowMask = 0;
            let denyMask = 0;
            for (const permission of PERMISSIONS) {
              const allowed = rolePermissions[role.id]?.[permission.bit] ?? false;
              const inheritedAllowed = isAllowed(role, permission.bit, channel, undefined);
              if (allowed !== inheritedAllowed) {
                if (allowed) allowMask |= permission.bit;
                else denyMask |= permission.bit;
              }
            }
            return { roleId: role.id, allowMask, denyMask };
          });
      await http.put(`/channels/${channel.id}/permissions`, {
        allowMask: channel.allowMask,
        denyMask: channel.denyMask,
        syncPermissions,
        roleOverwrites,
      });
      await onSaved();
      onClose();
    } catch (saveError) {
      setError(errorMessage(saveError));
    } finally {
      setSaving(false);
    }
  };

  return (
    <Dialog onClose={onClose} title={`Quyền kênh · ${channel.name}`}>
      <p className="mb-4 text-sm text-muted">Thiết lập quyền ghi đè theo role. Mỗi thay đổi sẽ đồng bộ tới thành viên realtime.</p>
      <label className="mb-5 flex cursor-pointer items-center justify-between rounded-lg bg-black/20 p-3 text-sm text-slate-200">
        <span>
          Đồng bộ với category
          <span className="mt-1 block text-xs text-muted">Khi bật, quyền kế thừa từ category cha.</span>
        </span>
        <input
          checked={syncPermissions}
          className="h-4 w-4 accent-indigo-500"
          onChange={(event) => setSyncPermissions(event.target.checked)}
          type="checkbox"
        />
      </label>
      {syncPermissions && (
        <p className="mb-3 rounded-lg bg-amber-400/10 p-3 text-xs text-amber-200">
          Tắt đồng bộ để chỉnh quyền riêng theo từng role.
        </p>
      )}
      <div className="max-h-72 space-y-3 overflow-y-auto">
        {roles.map((role) => (
          <section className="rounded-lg border border-white/10 p-3" key={role.id}>
            <h3 className="mb-3 font-semibold text-white">{role.name}</h3>
            <div className="grid grid-cols-2 gap-3">
              {PERMISSIONS.map((permission) => (
                <label className="flex items-center gap-2 text-sm text-slate-300" key={permission.bit}>
                  <input
                    checked={rolePermissions[role.id]?.[permission.bit] ?? false}
                    className="h-4 w-4 accent-indigo-500"
                    disabled={syncPermissions}
                    onChange={(event) => toggle(role.id, permission.bit, event.target.checked)}
                    type="checkbox"
                  />
                  {permission.label}
                </label>
              ))}
            </div>
          </section>
        ))}
      </div>
      {error && <p className="mt-4 rounded-lg bg-red-500/10 p-3 text-sm text-red-200">{error}</p>}
      <div className="mt-6 flex justify-end gap-3">
        <button className="secondary-button" onClick={onClose}>Hủy</button>
        <button className="primary-button" disabled={saving} onClick={() => void save()}>
          {saving ? "Đang lưu..." : "Lưu quyền"}
        </button>
      </div>
    </Dialog>
  );
}
