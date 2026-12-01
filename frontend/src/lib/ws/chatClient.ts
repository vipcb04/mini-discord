import { Client, type IMessage, type StompSubscription } from "@stomp/stompjs";
import type { RealtimePacket } from "../../types/messaging";

export const connectChannelChat = (
  channelId: string,
  token: string,
  onPacket: (packet: RealtimePacket) => void,
  onStatusChange: (status: "connected" | "reconnecting" | "error") => void,
): (() => void) => {
  let subscription: StompSubscription | undefined;
  const protocol = window.location.protocol === "https:" ? "wss:" : "ws:";
  const client = new Client({
    brokerURL: `${protocol}//${window.location.host}/ws?token=${encodeURIComponent(token)}`,
    reconnectDelay: 2000,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
    onConnect: () => {
      onStatusChange("connected");
      subscription = client.subscribe(`/topic/channel.${channelId}`, (frame: IMessage) => {
        try {
          const parsed = JSON.parse(frame.body) as RealtimePacket;
          onPacket(parsed);
        } catch {
          // Ignore malformed frames
        }
      });
    },
    onWebSocketClose: () => onStatusChange("reconnecting"),
    onStompError: () => onStatusChange("error"),
    onWebSocketError: () => onStatusChange("reconnecting"),
  });

  client.activate();

  return () => {
    subscription?.unsubscribe();
    void client.deactivate();
  };
};
