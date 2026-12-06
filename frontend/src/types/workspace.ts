export type Id = string;

export interface AuthUser {
  userId: Id;
  email: string;
  displayName: string;
  avatarUrl: string | null;
  bio?: string | null;
  bannerColor?: string | null;
}

export interface AuthResponse extends AuthUser {
  accessToken: string;
}

export interface ServerMembership {
  id: Id;
  name: string;
  ownerId: Id;
  admin: boolean;
}

export interface PermissionOverwrite {
  allowMask: number;
  denyMask: number;
}

export interface ChannelNodeDto {
  id: Id;
  name: string;
  type: "CATEGORY" | "TEXT" | "ANNOUNCEMENT" | "READ_ONLY" | "VOICE";
  children: ChannelNodeDto[];
  categoryId: Id | null;
  syncPermissions: boolean;
  locked: boolean;
  allowMask: number;
  denyMask: number;
  roleOverwrites: Record<Id, PermissionOverwrite>;
}

export interface ServerTreeDto {
  serverId: Id;
  name: string;
  nodes: ChannelNodeDto[];
}

export interface ServerRole {
  id: Id;
  name: string;
  permissions: number;
  isDefault: boolean;
}

export interface CreateServerRequest {
  name: string;
}

export interface CreateCategoryRequest {
  name: string;
  position: number;
  syncDefault: boolean;
  allowMask: number;
  denyMask: number;
}

export type ChannelType = "TEXT" | "ANNOUNCEMENT" | "READ_ONLY" | "VOICE";

export interface CreateChannelRequest {
  categoryId: Id | null;
  name: string;
  type: ChannelType;
  position: number;
  slowmodeSeconds: number;
}

export interface RoleOverwriteRequest extends PermissionOverwrite {
  roleId: Id;
}

export interface UpdatePermissionsRequest extends PermissionOverwrite {
  syncPermissions: boolean;
  roleOverwrites: RoleOverwriteRequest[];
}

export interface InviteResponse {
  code: string;
  serverId: Id;
  createdBy: Id;
  expiresAt: string | null;
  maxUses: number | null;
  usedCount: number;
}

export interface JoinResponse {
  serverId: Id;
  userId: Id;
}

export interface ApiProblem {
  title?: string;
  detail?: string;
  status?: number;
}
