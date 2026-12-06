import { useEffect, useState } from "react";
import { http } from "../lib/api/http";
import { useAuthStore } from "../stores/authStore";
import { avatarBgColor, useEngagementUiStore } from "../stores/engagementUiStore";
import { useVoiceStore, type VoiceParticipant } from "../stores/voiceStore";
import type { ApiEnvelope } from "../types/messaging";
import { ChatPanel } from "./ChatPanel";
import { ChatIcon, HeadphonesIcon, MicIcon, MicOffIcon, PhoneOffIcon, VolumeIcon } from "./Icons";

interface VoiceRoomPanelProps {
  channelId: string;
  channelName: string;
}

function SignalBars() {
  return (
    <span aria-hidden="true" className="inline-flex items-end gap-[2px] text-[#23a55a]">
      <span className="h-1.5 w-[3px] rounded-sm bg-current" />
      <span className="h-2.5 w-[3px] rounded-sm bg-current" />
      <span className="h-3.5 w-[3px] rounded-sm bg-current" />
    </span>
  );
}

export function VoiceRoomPanel({ channelId, channelName }: VoiceRoomPanelProps) {
  const token = useAuthStore((s) => s.token);
  const user = useAuthStore((s) => s.user);
  const membersById = useEngagementUiStore((s) => s.membersById);
  const directoryById = useEngagementUiStore((s) => s.directoryById);

  const activeChannelId = useVoiceStore((s) => s.activeChannelId);
  const status = useVoiceStore((s) => s.status);
  const error = useVoiceStore((s) => s.error);
  const activeParticipants = useVoiceStore((s) => s.participants);
  const muted = useVoiceStore((s) => s.muted);
  const deafened = useVoiceStore((s) => s.deafened);
  const speakingByUserId = useVoiceStore((s) => s.speakingByUserId);
  const joinVoice = useVoiceStore((s) => s.joinVoice);
  const leaveVoice = useVoiceStore((s) => s.leaveVoice);
  const toggleMute = useVoiceStore((s) => s.toggleMute);
  const toggleDeafen = useVoiceStore((s) => s.toggleDeafen);

  const [previewParticipants, setPreviewParticipants] = useState<VoiceParticipant[]>([]);
  const [showVoiceChat, setShowVoiceChat] = useState(false);

  const isJoinedHere = activeChannelId === channelId && status === "connected";
  const isConnectingHere = activeChannelId === channelId && status === "connecting";

  useEffect(() => {
    if (isJoinedHere) return;
    let cancelled = false;
    void http
      .get<ApiEnvelope<VoiceParticipant[]>>(`/channels/${channelId}/voice/participants`)
      .then((res) => {
        if (!cancelled) setPreviewParticipants(res.data.data ?? []);
      })
      .catch(() => {
        if (!cancelled) setPreviewParticipants([]);
      });
    return () => {
      cancelled = true;
    };
  }, [channelId, isJoinedHere]);

  const participants = isJoinedHere ? activeParticipants : previewParticipants;

  const handleJoin = () => {
    if (!token || !user) return;
    void joinVoice(channelId, channelName, user.userId, user.displayName, token);
  };

  // Adaptive Discord grid layout depending on participant count
  const gridClass =
    participants.length <= 1
      ? "grid-cols-1 max-w-xl"
      : participants.length === 2
        ? "grid-cols-1 md:grid-cols-2 max-w-4xl"
        : participants.length <= 4
          ? "grid-cols-2 max-w-4xl"
          : "grid-cols-2 lg:grid-cols-3 max-w-5xl";

  return (
    <div className="flex min-h-0 flex-1 overflow-hidden bg-[#000000]">
      {/* Left/Center Pitch-Black Discord Voice Stage */}
      <div className="relative flex min-w-0 flex-1 flex-col">
        {/* Subtle Top Overlay Bar */}
        <div className="flex shrink-0 items-center justify-between bg-gradient-to-b from-black/80 to-transparent px-5 py-3">
          <div className="flex items-center gap-2.5">
            {isJoinedHere ? <SignalBars /> : <VolumeIcon className="text-[#949ba4]" size={17} />}
            <span className="text-sm font-bold text-white">{channelName}</span>
            <span className="rounded-full bg-white/[0.08] px-2 py-0.5 text-[11px] font-medium text-[#b5bac1]">
              {participants.length} người
            </span>
          </div>

          <button
            className={`inline-flex items-center gap-1.5 rounded-lg px-2.5 py-1.5 text-xs font-medium transition ${
              showVoiceChat
                ? "bg-[var(--accent)] text-white"
                : "bg-white/[0.07] text-[#dbdee1] hover:bg-white/[0.13] hover:text-white"
            }`}
            onClick={() => setShowVoiceChat((v) => !v)}
            title="Mở / đóng khung chat của kênh thoại"
            type="button"
          >
            <ChatIcon size={14} />
            <span>Mở khung chat</span>
          </button>
        </div>

        {error && (
          <div className="mx-6 mb-2 rounded-lg border border-amber-500/40 bg-amber-500/15 px-4 py-2 text-xs text-amber-200">
            {error}
          </div>
        )}

        {/* Participant Tiles Stage */}
        <div className="flex flex-1 flex-col items-center justify-center overflow-y-auto px-6 py-4">
          {participants.length === 0 ? (
            <div className="max-w-md text-center">
              <div className="mx-auto mb-5 grid h-20 w-20 place-items-center rounded-full border border-white/10 bg-[#18191c] text-[#23a55a] shadow-2xl">
                <VolumeIcon size={34} />
              </div>
              <h3 className="text-2xl font-extrabold tracking-tight text-white">{channelName}</h3>
              <p className="mt-2 text-sm text-[#949ba4]">
                Hiện chưa có ai trong kênh thoại. Bấm tham gia để kết nối âm thanh trực tiếp WebRTC P2P.
              </p>
              <button
                className="mt-6 inline-flex items-center gap-2 rounded-full bg-[#23a55a] px-7 py-2.5 text-sm font-bold text-white shadow-lg shadow-[#23a55a]/25 transition hover:bg-[#1e8e4d] disabled:opacity-50"
                disabled={isConnectingHere}
                onClick={handleJoin}
                type="button"
              >
                <VolumeIcon size={17} />
                <span>{isConnectingHere ? "Đang kết nối..." : "Tham gia kênh thoại"}</span>
              </button>
            </div>
          ) : (
            <>
              <div className={`grid w-full gap-3.5 ${gridClass}`}>
                {participants.map((p) => {
                  const profile = membersById[p.userId];
                  const dir = directoryById[p.userId];
                  const avatar = profile?.avatarUrl ?? dir?.avatarUrl ?? null;
                  const bannerColor = dir?.bannerColor ?? null;
                  const speaking = !!speakingByUserId[p.userId];
                  const isMe = p.userId === user?.userId;

                  return (
                    <div
                      className={`relative flex aspect-[16/10] flex-col items-center justify-center overflow-hidden rounded-2xl border transition-all duration-150 ${
                        speaking
                          ? "border-[#23a55a] shadow-[0_0_0_2px_#23a55a,0_0_28px_rgba(35,165,90,0.28)]"
                          : "border-white/[0.08]"
                      }`}
                      key={p.userId}
                      style={{
                        background: bannerColor
                          ? `radial-gradient(circle at 50% 35%, ${bannerColor}40 0%, #16171a 72%)`
                          : "radial-gradient(circle at 50% 35%, rgba(88,101,242,0.18) 0%, #16171a 72%)",
                      }}
                    >
                      {/* Centered Avatar with Live Speaking Pulse Ring */}
                      <div className="relative">
                        {speaking && (
                          <span className="absolute -inset-1.5 animate-pulse rounded-full border-2 border-[#23a55a]/80" />
                        )}
                        {avatar ? (
                          <img
                            alt={p.displayName}
                            className={`relative h-20 w-20 rounded-full object-cover shadow-xl ${
                              speaking ? "ring-[3px] ring-[#23a55a]" : "ring-2 ring-black/40"
                            }`}
                            src={avatar}
                          />
                        ) : (
                          <span
                            className={`relative grid h-20 w-20 place-items-center rounded-full text-2xl font-extrabold text-white shadow-xl ${avatarBgColor(
                              p.userId,
                            )} ${speaking ? "ring-[3px] ring-[#23a55a]" : "ring-2 ring-black/40"}`}
                          >
                            {p.displayName.slice(0, 1).toUpperCase()}
                          </span>
                        )}
                      </div>

                      {/* Discord Bottom-Left Nameplate Pill */}
                      <div className="absolute bottom-3 left-3 flex items-center gap-1.5 rounded-lg bg-black/65 px-2.5 py-1 text-xs font-semibold text-white backdrop-blur-sm">
                        {speaking && <span className="h-2 w-2 rounded-full bg-[#23a55a]" />}
                        <span className="max-w-[160px] truncate">
                          {p.displayName}
                          {isMe ? " (Bạn)" : ""}
                        </span>
                      </div>

                      {/* Discord Bottom-Right Audio Status Badges */}
                      {(p.muted || p.deafened) && (
                        <div className="absolute bottom-3 right-3 flex items-center gap-1 rounded-full bg-black/70 px-2 py-1 text-[#f23f43] backdrop-blur-sm">
                          {p.muted && <MicOffIcon size={13} />}
                          {p.deafened && <HeadphonesIcon size={13} />}
                        </div>
                      )}
                    </div>
                  );
                })}
              </div>

              {!isJoinedHere && (
                <button
                  className="mt-6 inline-flex items-center gap-2 rounded-full bg-[#23a55a] px-7 py-2.5 text-sm font-bold text-white shadow-lg transition hover:bg-[#1e8e4d]"
                  disabled={isConnectingHere}
                  onClick={handleJoin}
                  type="button"
                >
                  <VolumeIcon size={17} />
                  <span>{isConnectingHere ? "Đang kết nối..." : "Tham gia cuộc gọi"}</span>
                </button>
              )}
            </>
          )}
        </div>

        {/* Floating Discord / RustCord Bottom Control Dock */}
        {isJoinedHere && (
          <div className="flex shrink-0 items-center justify-center pb-5 pt-2">
            <div className="flex items-center gap-2.5 rounded-full border border-white/10 bg-[#18191c]/95 px-4 py-2.5 shadow-2xl backdrop-blur-md">
              <button
                className={`grid h-12 w-12 place-items-center rounded-full transition ${
                  muted
                    ? "bg-white text-[#121214] hover:bg-slate-200"
                    : "bg-[#2b2d31] text-white hover:bg-[#383a40]"
                }`}
                onClick={() => void toggleMute()}
                title={muted ? "Bật Micro" : "Tắt Micro"}
                type="button"
              >
                {muted ? <MicOffIcon size={20} /> : <MicIcon size={20} />}
              </button>

              <button
                className={`relative grid h-12 w-12 place-items-center rounded-full transition ${
                  deafened
                    ? "bg-white text-[#121214] hover:bg-slate-200"
                    : "bg-[#2b2d31] text-white hover:bg-[#383a40]"
                }`}
                onClick={() => void toggleDeafen()}
                title={deafened ? "Bật Loa" : "Tắt Loa (Deafen)"}
                type="button"
              >
                <HeadphonesIcon size={20} />
                {deafened && (
                  <span className="pointer-events-none absolute h-[2px] w-6 rotate-45 rounded-full bg-[#f23f43]" />
                )}
              </button>

              <button
                className={`grid h-12 w-12 place-items-center rounded-full transition ${
                  showVoiceChat
                    ? "bg-[var(--accent)] text-white"
                    : "bg-[#2b2d31] text-white hover:bg-[#383a40]"
                }`}
                onClick={() => setShowVoiceChat((v) => !v)}
                title="Khung chat kênh thoại"
                type="button"
              >
                <ChatIcon size={19} />
              </button>

              <div className="mx-1 h-7 w-px bg-white/10" />

              <button
                className="grid h-12 w-14 place-items-center rounded-full bg-[#f23f43] text-white shadow-md shadow-red-500/20 transition hover:bg-red-600"
                onClick={() => void leaveVoice()}
                title="Ngắt kết nối giọng nói"
                type="button"
              >
                <PhoneOffIcon size={20} />
              </button>
            </div>
          </div>
        )}
      </div>

      {/* Discord Slide-Out Voice Text Chat Drawer */}
      {showVoiceChat && (
        <div className="flex w-96 shrink-0 flex-col border-l border-white/[0.08] bg-[var(--bg-canvas)]">
          <div className="flex h-11 shrink-0 items-center justify-between border-b border-white/[0.06] px-4">
            <span className="text-xs font-bold text-white">Chat trong {channelName}</span>
            <button
              className="text-xs text-[#949ba4] hover:text-white"
              onClick={() => setShowVoiceChat(false)}
              type="button"
            >
              ✕
            </button>
          </div>
          <ChatPanel channelId={channelId} channelName={channelName} />
        </div>
      )}
    </div>
  );
}
