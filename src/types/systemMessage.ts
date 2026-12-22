export type SystemMessageCategory =
  | 'Information'
  | 'Important'
  | 'Maintenance'
  | 'Emergency'
  | 'Update Announcement'
  | 'Moderation';

export type SystemMessagePriority = 'low' | 'normal' | 'high' | 'critical';

export type ModerationActionType =
  | 'Temporary Ban'
  | 'Permanent Ban'
  | 'Chat Restriction'
  | 'Feature Restriction';

export type AppealStatus = 'none' | 'pending' | 'approved' | 'rejected';

export interface ModerationActionRecord {
  id: string;
  actionType: ModerationActionType;
  affectedFeature?: string;
  reason?: string;
  startDateMs: number;
  expiryDateMs?: number | null;
  isPermanent: boolean;
  appealEligible: boolean;
  issuedBy: string;
}

export interface ModerationAppeal {
  id: string;
  moderationActionId: string;
  explanation: string;
  submittedAtMs: number;
  status: Exclude<AppealStatus, 'none'>;
  teamResponse?: string;
  respondedAtMs?: number;
  /** False while running against mock storage before Supabase integration. */
  isServerAuthoritative: boolean;
}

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
  moderationAction?: ModerationActionRecord;
}
