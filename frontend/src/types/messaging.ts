export interface ReactionDto {
  emoji: string;
  count: number;
  reactedByMe?: boolean;
}

export interface AttachmentDto {
  fileId: string;
  fileName: string;
  contentType: string;
  publicUrl: string;
}

export interface ChatMessageDto {
  id: string;
  channelId: string;
  senderId: string;
  rawContent: string;
  renderedContent: string;
  edited: boolean;
  createdAt: string;
  updatedAt: string;
  reactions: ReactionDto[];
  attachments: AttachmentDto[];
}

export interface CursorPageResponse {
  messages: ChatMessageDto[];
  nextCursor: string | null;
  hasMore: boolean;
}

export interface SendMessageResponse {
  isCommand: boolean;
  message: ChatMessageDto | null;
  commandNotice: string | null;
}

export interface ApiEnvelope<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
}

export interface RealtimePacket {
  eventType:
    | "MESSAGE_CREATED"
    | "MESSAGE_UPDATED"
    | "MESSAGE_DELETED"
    | "REACTION_UPDATED"
    | "CHANNEL_CLEARED"
    | "SYSTEM_COMMAND_EXECUTED"
    | string;
  channelId: string;
  payload: Record<string, unknown>;
}

export interface IntegrationCard {
  id: string;
  channelId: string;
  author: string;
  title: string;
  description: string;
  color: string;
}

export interface UserNotification {
  type: "MENTION_COUNT" | "MENTION" | "CHANNEL_UNREAD" | "MODERATION";
  channelId: string | null;
  serverId: string | null;
  messageId: string | null;
  snippet: string | null;
  mentionCount: number;
  unreadCount: number;
  serverMentionCount: number;
  channelMentionCount: number;
}
