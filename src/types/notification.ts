export type NotificationCategory = 'Security' | 'Invitations' | 'Friend Requests';

export interface WachyNotification {
  id: string;
  category: NotificationCategory;
  title: string;
  description: string;
  timestampMs: number;
  isRead: boolean;
  moderationActionId?: string;
  isSecurityAuditProtected?: boolean;
  actionLabel?: string;
}
