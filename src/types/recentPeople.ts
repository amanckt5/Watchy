export interface RecentPersonInteraction {
  userId: string;
  displayName: string;
  username: string;
  avatarUrl?: string;
  bio: string;
  lastInteractionText: string;
  lastRoomCode: string;
  lastInteractedAtMs: number;
}
