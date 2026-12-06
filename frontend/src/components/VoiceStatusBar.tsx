import { useVoiceStore } from "../stores/voiceStore";
import { HeadphonesIcon, MicIcon, MicOffIcon, PhoneOffIcon } from "./Icons";

export function VoiceStatusBar({ onFocusVoiceChannel }: { onFocusVoiceChannel: (channelId: string) => void }) {
  const activeChannelId = useVoiceStore((s) => s.activeChannelId);
  const activeChannelName = useVoiceStore((s) => s.activeChannelName);
  const status = useVoiceStore((s) => s.status);
  const muted = useVoiceStore((s) => s.muted);
  const deafened = useVoiceStore((s) => s.deafened);
  const toggleMute = useVoiceStore((s) => s.toggleMute);
  const toggleDeafen = useVoiceStore((s) => s.toggleDeafen);
  const leaveVoice = useVoiceStore((s) => s.leaveVoice);

  if (!activeChannelId || (status !== "connected" && status !== "connecting")) {
    return null;
  }

  return (
    <div className="mx-2 mb-1.5 rounded-xl border border-[#23a55a]/30 bg-[var(--bg-canvas)] px-2.5 py-2 shadow-lg">
      <div className="flex items-center justify-between gap-1.5">
        <button
          className="min-w-0 flex-1 text-left"
          onClick={() => onFocusVoiceChannel(activeChannelId)}
          type="button"
        >
          <p className="flex items-center gap-1.5 text-[11px] font-bold text-[#23a55a]">
            <span aria-hidden="true" className="inline-flex items-end gap-[1.5px]">
              <span className="h-1.5 w-[2.5px] rounded-sm bg-current" />
              <span className="h-2.5 w-[2.5px] rounded-sm bg-current" />
              <span className="h-3 w-[2.5px] rounded-sm bg-current" />
            </span>
            <span>{status === "connecting" ? "Đang kết nối RTC..." : "Đã kết nối giọng nói"}</span>
          </p>
          <p className="mt-0.5 truncate text-[11px] text-[#949ba4] hover:text-white hover:underline">
            {activeChannelName}
          </p>
        </button>

        <div className="flex shrink-0 items-center gap-0.5">
          <button
            className={`grid h-7 w-7 place-items-center rounded-md transition ${
              muted ? "bg-[#f23f43]/20 text-[#f23f43]" : "text-[#b5bac1] hover:bg-white/10 hover:text-white"
            }`}
            onClick={() => void toggleMute()}
            title={muted ? "Bật Micro" : "Tắt Micro"}
            type="button"
          >
            {muted ? <MicOffIcon size={14} /> : <MicIcon size={14} />}
          </button>
          <button
            className={`relative grid h-7 w-7 place-items-center rounded-md transition ${
              deafened ? "bg-[#f23f43]/20 text-[#f23f43]" : "text-[#b5bac1] hover:bg-white/10 hover:text-white"
            }`}
            onClick={() => void toggleDeafen()}
            title={deafened ? "Bật Loa" : "Tắt Loa"}
            type="button"
          >
            <HeadphonesIcon size={14} />
            {deafened && (
              <span className="pointer-events-none absolute h-[1.5px] w-4 rotate-45 rounded-full bg-[#f23f43]" />
            )}
          </button>
          <button
            className="grid h-7 w-7 place-items-center rounded-md text-[#f23f43] transition hover:bg-[#f23f43]/20"
            onClick={() => void leaveVoice()}
            title="Ngắt kết nối"
            type="button"
          >
            <PhoneOffIcon size={14} />
          </button>
        </div>
      </div>
    </div>
  );
}
