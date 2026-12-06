import { create } from "zustand";
import { errorMessage, http } from "../lib/api/http";
import { connectChannelChat } from "../lib/ws/chatClient";
import type { ApiEnvelope, RealtimePacket } from "../types/messaging";

export interface VoiceParticipant {
  userId: string;
  displayName: string;
  muted: boolean;
  deafened: boolean;
}

const ICE_SERVERS: RTCIceServer[] = [
  { urls: "stun:stun.l.google.com:19302" },
  { urls: "stun:stun1.l.google.com:19302" },
];

interface VoiceState {
  activeChannelId: string | null;
  activeChannelName: string | null;
  status: "idle" | "connecting" | "connected" | "error";
  error: string | null;
  participants: VoiceParticipant[];
  muted: boolean;
  deafened: boolean;
  speakingByUserId: Record<string, boolean>;
  joinVoice: (channelId: string, channelName: string, myUserId: string, myDisplayName: string, token: string) => Promise<void>;
  leaveVoice: () => Promise<void>;
  toggleMute: () => Promise<void>;
  toggleDeafen: () => Promise<void>;
}

// Runtime WebRTC resources kept outside Zustand serialization
let localStream: MediaStream | null = null;
let disconnectWs: (() => void) | null = null;
let audioCtx: AudioContext | null = null;
let speakingTimer: number | null = null;
const peerConnections = new Map<string, RTCPeerConnection>();
const remoteAudios = new Map<string, HTMLAudioElement>();
const analysers = new Map<string, { analyser: AnalyserNode; data: Uint8Array<ArrayBuffer> }>();

function attachSpeakingAnalyser(userId: string, stream: MediaStream) {
  try {
    if (!audioCtx) {
      audioCtx = new AudioContext();
    }
    if (audioCtx.state === "suspended") {
      void audioCtx.resume();
    }
    const source = audioCtx.createMediaStreamSource(stream);
    const analyser = audioCtx.createAnalyser();
    analyser.fftSize = 256;
    source.connect(analyser);
    const data = new Uint8Array(new ArrayBuffer(analyser.frequencyBinCount));
    analysers.set(userId, { analyser, data });
  } catch {
    // Web Audio API optional fallback
  }
}

function closePeer(peerUserId: string) {
  const pc = peerConnections.get(peerUserId);
  if (pc) {
    pc.onicecandidate = null;
    pc.ontrack = null;
    pc.close();
    peerConnections.delete(peerUserId);
  }
  const audio = remoteAudios.get(peerUserId);
  if (audio) {
    audio.pause();
    audio.srcObject = null;
    remoteAudios.delete(peerUserId);
  }
  analysers.delete(peerUserId);
}

function cleanupAllResources() {
  if (speakingTimer !== null) {
    window.clearInterval(speakingTimer);
    speakingTimer = null;
  }
  if (disconnectWs) {
    disconnectWs();
    disconnectWs = null;
  }
  for (const peerId of Array.from(peerConnections.keys())) {
    closePeer(peerId);
  }
  if (localStream) {
    localStream.getTracks().forEach((t) => t.stop());
    localStream = null;
  }
  analysers.clear();
  if (audioCtx) {
    void audioCtx.close().catch(() => undefined);
    audioCtx = null;
  }
}

async function sendSignal(channelId: string, targetUserId: string, signalType: string, data: unknown) {
  try {
    await http.post(`/channels/${channelId}/voice/signal`, { targetUserId, signalType, data });
  } catch {
    // Ignore transient signaling errors
  }
}

function createPeerConnection(
  channelId: string,
  peerUserId: string,
  getDeafened: () => boolean,
): RTCPeerConnection {
  closePeer(peerUserId);
  const pc = new RTCPeerConnection({ iceServers: ICE_SERVERS });

  if (localStream) {
    for (const track of localStream.getTracks()) {
      pc.addTrack(track, localStream);
    }
  }

  pc.onicecandidate = (event) => {
    if (event.candidate) {
      void sendSignal(channelId, peerUserId, "ICE", event.candidate.toJSON());
    }
  };

  pc.ontrack = (event) => {
    const [remoteStream] = event.streams;
    if (!remoteStream) return;
    let audioEl = remoteAudios.get(peerUserId);
    if (!audioEl) {
      audioEl = new Audio();
      audioEl.autoplay = true;
      remoteAudios.set(peerUserId, audioEl);
    }
    audioEl.muted = getDeafened();
    audioEl.srcObject = remoteStream;
    void audioEl.play().catch(() => undefined);
    attachSpeakingAnalyser(peerUserId, remoteStream);
  };

  pc.onconnectionstatechange = () => {
    if (pc.connectionState === "failed" || pc.connectionState === "closed") {
      closePeer(peerUserId);
    }
  };

  peerConnections.set(peerUserId, pc);
  return pc;
}

export const useVoiceStore = create<VoiceState>((set, get) => ({
  activeChannelId: null,
  activeChannelName: null,
  status: "idle",
  error: null,
  participants: [],
  muted: false,
  deafened: false,
  speakingByUserId: {},

  joinVoice: async (channelId, channelName, myUserId, myDisplayName, token) => {
    if (get().activeChannelId === channelId && get().status === "connected") {
      return;
    }
    // Leave previous voice room if switching channels
    if (get().activeChannelId) {
      await get().leaveVoice();
    }

    set({
      activeChannelId: channelId,
      activeChannelName: channelName,
      status: "connecting",
      error: null,
      muted: false,
      deafened: false,
      speakingByUserId: {},
    });

    try {
      // 1. Request Microphone access (fallback gracefully if device has no mic)
      try {
        localStream = await navigator.mediaDevices.getUserMedia({
          audio: { echoCancellation: true, noiseSuppression: true, autoGainControl: true },
          video: false,
        });
        attachSpeakingAnalyser(myUserId, localStream);
      } catch {
        // Allow listen-only mode if mic is missing or blocked
        localStream = null;
        set({
          muted: true,
          error: "Không truy cập được Microphone — bạn đang ở chế độ chỉ nghe.",
        });
      }

      // 2. Subscribe to channel signaling topic over existing STOMP + Redis Pub/Sub
      const handlePacket = (packet: RealtimePacket) => {
        const p = packet.payload;
        if (packet.eventType === "VOICE_PARTICIPANTS_UPDATED") {
          const list = (p.participants as VoiceParticipant[] | undefined) ?? [];
          set({ participants: list });
          return;
        }
        if (packet.eventType === "VOICE_PEER_JOINED") {
          const list = (p.participants as VoiceParticipant[] | undefined) ?? [];
          set({ participants: list });
          const joinedId = String(p.userId ?? "");
          // Existing peers initiate WebRTC Offer to the newcomer
          if (joinedId && joinedId !== myUserId) {
            void (async () => {
              const pc = createPeerConnection(channelId, joinedId, () => get().deafened);
              const offer = await pc.createOffer({ offerToReceiveAudio: true });
              await pc.setLocalDescription(offer);
              await sendSignal(channelId, joinedId, "OFFER", offer);
            })();
          }
          return;
        }
        if (packet.eventType === "VOICE_PEER_LEFT") {
          const list = (p.participants as VoiceParticipant[] | undefined) ?? [];
          set({ participants: list });
          const leftId = String(p.userId ?? "");
          if (leftId) closePeer(leftId);
          return;
        }
        if (packet.eventType === "VOICE_SIGNAL") {
          const targetId = String(p.targetUserId ?? "");
          const fromId = String(p.fromUserId ?? "");
          if (targetId !== myUserId || !fromId || fromId === myUserId) return;
          const signalType = String(p.signalType ?? "");
          const data = p.data;

          void (async () => {
            if (signalType === "OFFER") {
              const pc = createPeerConnection(channelId, fromId, () => get().deafened);
              await pc.setRemoteDescription(new RTCSessionDescription(data as RTCSessionDescriptionInit));
              const answer = await pc.createAnswer();
              await pc.setLocalDescription(answer);
              await sendSignal(channelId, fromId, "ANSWER", answer);
            } else if (signalType === "ANSWER") {
              const pc = peerConnections.get(fromId);
              if (pc) {
                await pc.setRemoteDescription(new RTCSessionDescription(data as RTCSessionDescriptionInit));
              }
            } else if (signalType === "ICE") {
              const pc = peerConnections.get(fromId);
              if (pc && data) {
                await pc.addIceCandidate(new RTCIceCandidate(data as RTCIceCandidateInit)).catch(() => undefined);
              }
            }
          })();
        }
      };

      disconnectWs = connectChannelChat(channelId, token, handlePacket, () => undefined);

      // 3. Join Voice Room in Redis & announce to peers
      const res = await http.post<ApiEnvelope<VoiceParticipant[]>>(`/channels/${channelId}/voice/join`, {
        displayName: myDisplayName,
      });
      const initialList = res.data.data ?? [];
      set({ participants: initialList, status: "connected" });

      if (!localStream) {
        await http.post(`/channels/${channelId}/voice/audio-state`, { muted: true, deafened: false }).catch(() => undefined);
      }

      // 4. Start speaking level detector (10fps lightweight RMS check)
      speakingTimer = window.setInterval(() => {
        const next: Record<string, boolean> = {};
        let changed = false;
        const prev = get().speakingByUserId;
        for (const [uid, { analyser, data }] of analysers.entries()) {
          if (uid === myUserId && get().muted) {
            next[uid] = false;
          } else {
            analyser.getByteFrequencyData(data);
            let sum = 0;
            for (let i = 0; i < data.length; i++) sum += data[i];
            const avg = sum / data.length;
            next[uid] = avg > 16;
          }
          if (!!prev[uid] !== next[uid]) changed = true;
        }
        if (changed) {
          set({ speakingByUserId: next });
        }
      }, 120);
    } catch (err) {
      cleanupAllResources();
      set({
        activeChannelId: null,
        activeChannelName: null,
        status: "error",
        error: errorMessage(err),
        participants: [],
      });
    }
  },

  leaveVoice: async () => {
    const channelId = get().activeChannelId;
    cleanupAllResources();
    set({
      activeChannelId: null,
      activeChannelName: null,
      status: "idle",
      error: null,
      participants: [],
      muted: false,
      deafened: false,
      speakingByUserId: {},
    });
    if (channelId) {
      await http.post(`/channels/${channelId}/voice/leave`).catch(() => undefined);
    }
  },

  toggleMute: async () => {
    const { activeChannelId, muted, deafened } = get();
    if (!activeChannelId) return;
    if (!localStream) {
      set({ error: "Không tìm thấy Microphone khả dụng trên thiết bị này." });
      return;
    }
    const nextMuted = !muted;
    localStream.getAudioTracks().forEach((track) => {
      track.enabled = !nextMuted;
    });
    set({ muted: nextMuted });
    await http
      .post(`/channels/${activeChannelId}/voice/audio-state`, { muted: nextMuted, deafened })
      .catch(() => undefined);
  },

  toggleDeafen: async () => {
    const { activeChannelId, muted, deafened } = get();
    if (!activeChannelId) return;
    const nextDeafened = !deafened;
    const nextMuted = nextDeafened ? true : muted;
    if (localStream) {
      localStream.getAudioTracks().forEach((track) => {
        track.enabled = !nextMuted;
      });
    }
    for (const audio of remoteAudios.values()) {
      audio.muted = nextDeafened;
    }
    set({ deafened: nextDeafened, muted: nextMuted });
    await http
      .post(`/channels/${activeChannelId}/voice/audio-state`, { muted: nextMuted, deafened: nextDeafened })
      .catch(() => undefined);
  },
}));
