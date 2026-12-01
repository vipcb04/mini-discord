import { useEffect, useMemo, useState } from "react";
import { errorMessage, http } from "../lib/api/http";
import {
  avatarBgColor,
  roleTextColor,
  STATUS_META,
  useEngagementUiStore,
  type PresenceStatus,
  type ServerMemberProfile,
} from "../stores/engagementUiStore";
import type { ApiEnvelope } from "../types/messaging";

export type RightPanelMode = "members" | "search" | "inbox" | null;

interface SearchResult {
  messageId: string;
  channelId: string;
  senderId: string;
  content: string;
  createdAt: string;
  hasAttachments: boolean;
}

interface EngagementPanelProps {
  channelId: string;
  mode: Exclude<RightPanelMode, null>;
  initialSearchQuery: string;
  onCloseDrawer: () => void;
}

function MemberRow({
  member,
  status,
}: {
  member: ServerMemberProfile;
  status: PresenceStatus;
}) {
  const meta = STATUS_META[status];
  const isOffline = status === "OFFLINE";
  const initial = member.displayName.slice(0, 1).toUpperCase();

  return (
    <div
      className={`flex items-center gap-2.5 rounded-md px-2 py-1.5 transition hover:bg-[#35373c] ${
        isOffline ? "opacity-45 hover:opacity-80" : ""
      }`}
    >
      <div className="relative shrink-0">
        {member.avatarUrl ? (
          <img
            alt={member.displayName}
            className="h-8 w-8 rounded-full object-cover"
            src={member.avatarUrl}
          />
        ) : (
          <span
            className={`grid h-8 w-8 place-items-center rounded-full text-xs font-bold text-white ${avatarBgColor(
              member.userId,
            )}`}
          >
            {initial}
          </span>
        )}
        <span
          className={`absolute -bottom-0.5 -right-0.5 h-3 w-3 rounded-full border-2 border-[#2b2d31] ${meta.dotClass}`}
          title={meta.label}
        />
      </div>
      <div className="min-w-0 flex-1">
        <div className="flex items-center gap-1.5">
          <span className={`truncate text-sm font-medium ${roleTextColor(member.roleName)}`}>
            {member.displayName}
          </span>
          {member.roleName !== "Member" && (
            <span className="rounded bg-[#5865f2]/25 px-1 py-0.5 text-[9px] font-bold uppercase text-[#c9cdfb]">
              {member.roleName}
            </span>
          )}
        </div>
        {!isOffline && status !== "ONLINE" && (
          <p className="truncate text-[11px] text-[#949ba4]">{meta.label}</p>
        )}
      </div>
    </div>
  );
}

export function EngagementPanel({
  channelId,
  mode,
  initialSearchQuery,
  onCloseDrawer,
}: EngagementPanelProps) {
  const members = useEngagementUiStore((s) => s.members);
  const membersById = useEngagementUiStore((s) => s.membersById);
  const presenceByUserId = useEngagementUiStore((s) => s.presenceByUserId);
  const notifications = useEngagementUiStore((s) => s.notifications);

  const [query, setQuery] = useState(initialSearchQuery);
  const [onlyWithAttachments, setOnlyWithAttachments] = useState(false);
  const [results, setResults] = useState<SearchResult[]>([]);
  const [searching, setSearching] = useState(false);
  const [searchError, setSearchError] = useState<string | null>(null);

  useEffect(() => {
    setQuery(initialSearchQuery);
  }, [initialSearchQuery]);

  const runSearch = async (searchText: string, withFiles: boolean) => {
    setSearching(true);
    setSearchError(null);
    try {
      const params = new URLSearchParams();
      params.set("channelId", channelId);
      if (searchText.trim()) params.set("keyword", searchText.trim());
      if (withFiles) params.set("hasAttachments", "true");
      const res = await http.get<ApiEnvelope<SearchResult[]>>(
        `/engagement/search/messages?${params.toString()}`,
      );
      setResults(res.data?.data ?? []);
    } catch (err) {
      setSearchError(errorMessage(err));
    } finally {
      setSearching(false);
    }
  };

  useEffect(() => {
    if (mode === "search") {
      void runSearch(initialSearchQuery, onlyWithAttachments);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [mode, channelId, initialSearchQuery]);

  const { onlineMembers, offlineMembers } = useMemo(() => {
    const online: Array<{ member: ServerMemberProfile; status: PresenceStatus }> = [];
    const offline: Array<{ member: ServerMemberProfile; status: PresenceStatus }> = [];

    for (const member of members) {
      const status: PresenceStatus = presenceByUserId[member.userId] ?? "OFFLINE";
      if (status === "OFFLINE") {
        offline.push({ member, status });
      } else {
        online.push({ member, status });
      }
    }
    return { onlineMembers: online, offlineMembers: offline };
  }, [members, presenceByUserId]);

  if (mode === "search") {
    return (
      <aside className="flex w-80 shrink-0 flex-col border-l border-black/30 bg-[#2b2d31]">
        <div className="flex h-12 shrink-0 items-center justify-between border-b border-black/30 px-4">
          <h3 className="text-sm font-bold text-white">Tìm kiếm tin nhắn</h3>
          <button
            className="text-sm text-[#949ba4] hover:text-white"
            onClick={onCloseDrawer}
            type="button"
          >
            ✕
          </button>
        </div>

        <form
          className="space-y-2 border-b border-black/20 p-3"
          onSubmit={(e) => {
            e.preventDefault();
            void runSearch(query, onlyWithAttachments);
          }}
        >
          <input
            className="field py-1.5 text-sm"
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Nhập từ khóa (MySQL Full-text)..."
            value={query}
          />
          <div className="flex items-center justify-between text-xs text-[#b5bac1]">
            <label className="inline-flex cursor-pointer items-center gap-2">
              <input
                checked={onlyWithAttachments}
                onChange={(e) => setOnlyWithAttachments(e.target.checked)}
                type="checkbox"
              />
              Chỉ tin có ảnh/file
            </label>
            <button className="primary-button px-3 py-1 text-xs" disabled={searching} type="submit">
              {searching ? "Đang tìm..." : "Tìm"}
            </button>
          </div>
          {searchError && <p className="text-xs text-red-300">{searchError}</p>}
        </form>

        <div className="flex-1 space-y-2 overflow-y-auto p-3">
          {results.length === 0 ? (
            <p className="py-8 text-center text-xs text-[#949ba4]">
              {searching ? "Đang quét FULLTEXT INDEX..." : "Không tìm thấy tin nhắn phù hợp."}
            </p>
          ) : (
            results.map((item) => {
              const author = membersById[item.senderId]?.displayName ?? `User #${item.senderId}`;
              return (
                <div
                  className="rounded-lg border border-white/5 bg-[#313338] p-3 text-xs"
                  key={item.messageId}
                >
                  <div className="flex items-center justify-between">
                    <span className="font-semibold text-white">{author}</span>
                    <span className="text-[10px] text-[#949ba4]">
                      {new Date(item.createdAt).toLocaleString("vi-VN")}
                    </span>
                  </div>
                  <p className="mt-1 whitespace-pre-wrap break-words text-[#dbdee1]">{item.content}</p>
                  {item.hasAttachments && (
                    <span className="mt-1.5 inline-block rounded bg-[#5865f2]/20 px-1.5 py-0.5 text-[10px] text-[#c9cdfb]">
                      📎 Có tệp đính kèm
                    </span>
                  )}
                </div>
              );
            })
          )}
        </div>
      </aside>
    );
  }

  if (mode === "inbox") {
    return (
      <aside className="flex w-80 shrink-0 flex-col border-l border-black/30 bg-[#2b2d31]">
        <div className="flex h-12 shrink-0 items-center justify-between border-b border-black/30 px-4">
          <h3 className="text-sm font-bold text-white">Hộp thư @Mentions</h3>
          <button
            className="text-sm text-[#949ba4] hover:text-white"
            onClick={onCloseDrawer}
            type="button"
          >
            ✕
          </button>
        </div>
        <div className="flex-1 space-y-2 overflow-y-auto p-3">
          {notifications.length === 0 ? (
            <p className="py-10 text-center text-xs text-[#949ba4]">
              Chưa có thông báo @mention nào.
            </p>
          ) : (
            notifications.map((n) => (
              <div
                className="rounded-lg border border-white/5 bg-[#313338] p-3 text-xs"
                key={n.id}
              >
                <div className="flex items-center justify-between text-[10px] text-[#949ba4]">
                  <span>Kênh #{n.channelId}</span>
                  <span>{new Date(n.receivedAt).toLocaleTimeString("vi-VN")}</span>
                </div>
                <p className="mt-1 text-[#dbdee1]">{n.snippet}</p>
              </div>
            ))
          )}
        </div>
      </aside>
    );
  }

  // Default mode === "members": Clean Discord Members Sidebar
  return (
    <aside className="hidden w-60 shrink-0 flex-col border-l border-black/25 bg-[#2b2d31] lg:flex">
      <div className="flex-1 space-y-5 overflow-y-auto px-2.5 py-4">
        <section>
          <h4 className="mb-1.5 px-2 text-[11px] font-bold uppercase tracking-wider text-[#949ba4]">
            Trực tuyến — {onlineMembers.length}
          </h4>
          {onlineMembers.length === 0 ? (
            <p className="px-2 text-xs text-[#949ba4]">Chưa có ai trực tuyến</p>
          ) : (
            <div className="space-y-0.5">
              {onlineMembers.map(({ member, status }) => (
                <MemberRow key={member.userId} member={member} status={status} />
              ))}
            </div>
          )}
        </section>

        {offlineMembers.length > 0 && (
          <section>
            <h4 className="mb-1.5 px-2 text-[11px] font-bold uppercase tracking-wider text-[#949ba4]">
              Ngoại tuyến — {offlineMembers.length}
            </h4>
            <div className="space-y-0.5">
              {offlineMembers.map(({ member, status }) => (
                <MemberRow key={member.userId} member={member} status={status} />
              ))}
            </div>
          </section>
        )}
      </div>
    </aside>
  );
}
