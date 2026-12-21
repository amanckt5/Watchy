export type SystemMessageCategory = 'Information' | 'Important' | 'Maintenance' | 'Emergency' | 'Update Announcement';

export type SystemMessagePriority = 'low' | 'normal' | 'high' | 'critical';

export interface SystemMessage {
  id: string;
  title: string;
  body: string;
  sender: string;
  timestampMs: number;
  category: SystemMessageCategory;
  priority: SystemMessagePriority;
  isRead: boolean;
  expiresAtMs?: number;
  targetGroup?: string;
}
