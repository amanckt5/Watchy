export type RoomType = 'WATCH_PARTY' | 'HANGOUT';

export type RoomPrivacyOption = 'PUBLIC' | 'PRIVATE';

export type RoomStatus = 'ACTIVE' | 'DESTROYED';

export type VideoSourcePlatform = 'YouTube' | 'Vimeo' | 'Twitch' | 'Direct Video';

export interface VideoSourceMetadata {
  rawUrl: string;
  normalizedUrl: string;
  platform: VideoSourcePlatform;
  title: string;
  thumbnailUrl?: string;
}

export interface FutureVideoSourceOption {
  id: string;
  name: string;
  subtitle: string;
  badgeLabel: string;
}

export interface RoomPermissionSet {
  canApproveJoinRequests: boolean;
  canInviteUsers: boolean;
  canManageVideo: boolean;
}

export interface RoomAdminAssignment {
  userId: string;
  displayName: string;
  username: string;
  permissions: RoomPermissionSet;
  assignedByOwnerId: string;
}

export type JoinRequestStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'EXPIRED';

export interface PrivateJoinRequest {
  id: string;
  roomId: string;
  roomCode: string;
  requesterId: string;
  requesterName: string;
  requesterUsername: string;
  status: JoinRequestStatus;
  createdAtMs: number;
  updatedAtMs: number;
}

export type InvitationStatus = 'PENDING' | 'ACCEPTED' | 'DECLINED' | 'REVOKED' | 'EXPIRED';

export interface RoomInvitation {
  id: string;
  roomId: string;
  roomCode: string;
  roomTitle: string;
  roomType: RoomType;
  hostName: string;
  targetUserId: string;
  targetUsername: string;
  invitedByUserId: string;
  status: InvitationStatus;
  createdAtMs: number;
}

export interface RoomParticipant {
  userId: string;
  displayName: string;
  username: string;
  avatarUrl?: string;
  isOwner: boolean;
  isOnline: boolean;
}

/**
 * UI-preview mock voice state for a room participant.
 * Speaking ring activates ONLY when isSpeaking is true and isMicMuted is false.
 */
export interface RoomParticipantVoiceState {
  isMicMuted: boolean;
  isSpeaking: boolean;
  audioLevel: number; // 0..1 normalized intensity
}

export interface RoomChatMessage {
  id: string;
  senderId: string;
  senderName: string;
  content: string;
  timestampLabel: string;
  isSelf?: boolean;
}

export interface WachyRoom {
  internalId: string;
  roomCode: string;
  title: string;
  roomType: RoomType;
  videoSource: VideoSourceMetadata | null;
  privacy: RoomPrivacyOption;
  numericPassword: string | null;
  ownerId: string;
  ownerName: string;
  ownerUsername: string;
  ownerAvatarUrl?: string;
  admins: RoomAdminAssignment[];
  participants: RoomParticipant[];
  status: RoomStatus;
  hasFriendInside: boolean;
  isTrending: boolean;
  category: string;
  thumbnailUrl?: string;
  allowHostOnlyPlayback?: boolean;
  allowVideoQueue?: boolean;
  allowGroupChat?: boolean;
  allowParticipantMic?: boolean;
  isVoiceEnabled?: boolean;
  createdAtMs: number;
}

export interface RoomCodeConfig {
  prefix: string;
  digitsCount: number;
  alphabet: string;
  cooldownDurationMs: number;
}

export interface RoomCodeCooldownRecord {
  roomCode: string;
  releasedAtMs: number;
  availableAtMs: number;
}
