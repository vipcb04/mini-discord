export interface ReactionDto {
  emoji: string;
  count: number;
  reactedByMe?: boolean;
}

export interface ChatMessageDto {
  id: string;
  channelId: string;
  senderId: string;
  rawContent: string;
  renderedContent: string;
  edited: boolean;
  pinned?: boolean;
  createdAt: string;
  updatedAt: string;
  reactions: ReactionDto[];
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
