import { Client, type IMessage, type StompSubscription } from "@stomp/stompjs";

export interface AclEvent {
  eventType: string;
  serverId: string;
  channelId: string;
  affectedRoles: string[];
}

export const connectAclUpdates = (
  serverId: string,
  token: string,
  onUpdate: (event: AclEvent) => void,
  onStatusChange: (status: string) => void,
): (() => void) => {
  let subscription: StompSubscription | undefined;
  const protocol = window.location.protocol === "https:" ? "wss:" : "ws:";
  const client = new Client({
    brokerURL: `${protocol}//${window.location.host}/ws?token=${encodeURIComponent(token)}`,
    reconnectDelay: 3000,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
    onConnect: () => {
      onStatusChange("Đã đồng bộ");
      subscription = client.subscribe(`/topic/server.${serverId}.acl`, (message: IMessage) => {
        try {
          onUpdate(JSON.parse(message.body) as AclEvent);
        } catch {
          onStatusChange("Gói cập nhật quyền realtime không hợp lệ.");
        }
      });
    },
    onWebSocketClose: () => onStatusChange("Đang kết nối lại"),
    onStompError: (frame) => onStatusChange(frame.headers.message ?? "Kết nối realtime gặp lỗi."),
    onWebSocketError: () => onStatusChange("Không thể kết nối realtime; sẽ tự thử lại."),
  });
  client.activate();

  return () => {
    subscription?.unsubscribe();
    void client.deactivate();
  };
};
