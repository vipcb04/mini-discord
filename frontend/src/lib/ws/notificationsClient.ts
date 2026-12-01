import { Client, type IMessage, type StompSubscription } from "@stomp/stompjs";
import type { UserNotification } from "../../types/messaging";

export function connectNotifications(
  token: string,
  onNotification: (notification: UserNotification) => void,
): () => void {
  let subscription: StompSubscription | undefined;
  const protocol = window.location.protocol === "https:" ? "wss:" : "ws:";
  const client = new Client({
    brokerURL: `${protocol}//${window.location.host}/ws?token=${encodeURIComponent(token)}`,
    reconnectDelay: 2000,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
    onConnect: () => {
      subscription = client.subscribe("/user/queue/notifications", (frame: IMessage) => {
        try {
          onNotification(JSON.parse(frame.body) as UserNotification);
        } catch {
          // Ignore malformed notification frames.
        }
      });
    },
  });
  client.activate();
  return () => {
    subscription?.unsubscribe();
    void client.deactivate();
  };
}
