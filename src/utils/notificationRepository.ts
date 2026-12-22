import { NotificationCategory, WachyNotification } from '../types/notification';
import { ModerationActionRecord } from '../types/systemMessage';
import { INITIAL_MODERATION_ACTIONS } from './moderationRepository';

const STORAGE_KEY_READ = 'wachy_notif_read_ids_v1';
const STORAGE_KEY_DELETED_SEC = 'wachy_notif_deleted_security_ids_v1';
const HOUR_MS = 3_600_000;
const BASE_NOW = Date.now();

function moderationToNotification(action: ModerationActionRecord): WachyNotification {
  const durationText =
    action.isPermanent || !action.expiryDateMs
      ? 'Permanent • No automatic expiry.'
      : 'Temporary restriction.';
  return {
    id: `notif_mod_${action.id}`,
    category: 'Security',
    title: `${action.actionType} • Wachy Team`,
    description: `${durationText}${action.reason ? ` ${action.reason}` : ''}`,
    timestampMs: action.startDateMs,
    isRead: false,
    moderationActionId: action.id,
    isSecurityAuditProtected: true,
    actionLabel: action.appealEligible ? 'Appeal' : undefined
  };
}

const BASE_NOTIFICATIONS: WachyNotification[] = [
  {
    id: 'notif_sec_login_01',
    category: 'Security',
    title: 'New Login Detected',
    description: 'Signed in from Android device (2312DRA50I) near New Delhi, IN.',
    timestampMs: BASE_NOW - HOUR_MS * 0.5,
    isRead: false,
    isSecurityAuditProtected: true
  },
  {
    id: 'notif_sec_recovery_02',
    category: 'Security',
    title: 'Account Recovery Reminder',
    description: 'Keep your email and phone number up to date to protect your Wachy account.',
    timestampMs: BASE_NOW - HOUR_MS * 18,
    isRead: false,
    isSecurityAuditProtected: true
  },
  {
    id: 'notif_inv_party_01',
    category: 'Invitations',
    title: 'Watch Party Invitation',
    description: 'Maya Chen invited you to "Interstellar 4K Rewatch" (Code: W0014).',
    timestampMs: BASE_NOW - HOUR_MS * 1,
    isRead: false,
    actionLabel: 'Watch Party'
  },
  {
    id: 'notif_inv_hangout_02',
    category: 'Invitations',
    title: 'Hangout Room Invitation',
    description: 'Kenji Sato invited you to chill in "Late Night Lo-Fi Voice Lounge".',
    timestampMs: BASE_NOW - HOUR_MS * 5,
    isRead: false,
    actionLabel: 'Hangout'
  },
  {
    id: 'notif_inv_room_03',
    category: 'Invitations',
    title: 'Private Room Invite',
    description: 'Elena Rostova invited you to join "Sci-Fi Classics Weekend".',
    timestampMs: BASE_NOW - HOUR_MS * 26,
    isRead: true,
    actionLabel: 'Private Room'
  },
  {
    id: 'notif_fr_req_01',
    category: 'Friend Requests',
    title: 'New Friend Request',
    description: 'Rohan Mehta (@rohan_m) sent you a friend request.',
    timestampMs: BASE_NOW - HOUR_MS * 3,
    isRead: false,
    actionLabel: 'Incoming'
  },
  {
    id: 'notif_fr_accept_02',
    category: 'Friend Requests',
    title: 'Friend Request Accepted',
    description: 'Chloe Bennett (@chloe_b) accepted your friend request. You can now DM each other.',
    timestampMs: BASE_NOW - HOUR_MS * 14,
    isRead: true,
    actionLabel: 'Accepted'
  },
  {
    id: 'notif_fr_activity_03',
    category: 'Friend Requests',
    title: 'Friend Activity',
    description: 'Marcus Vance (@marcus_v) started a public Watch Party.',
    timestampMs: BASE_NOW - HOUR_MS * 32,
    isRead: false,
    actionLabel: 'Activity'
  }
];

function loadIdSet(key: string): Set<string> {
  try {
    const raw = localStorage.getItem(key);
    if (raw) return new Set(JSON.parse(raw) as string[]);
  } catch {}
  return new Set();
}

function saveIdSet(key: string, ids: Set<string>) {
  try {
    localStorage.setItem(key, JSON.stringify(Array.from(ids)));
  } catch {}
}

export interface NotificationRepository {
  isBackendConnected: boolean;
  loadNotifications(): WachyNotification[];
  markAsRead(id: string): WachyNotification[];
  markAllAsRead(category?: NotificationCategory): WachyNotification[];
  deleteSecurityFromFeed(id: string): { ok: boolean; error?: string; items: WachyNotification[] };
}

export const mockNotificationRepository: NotificationRepository = {
  isBackendConnected: false,

  loadNotifications() {
    const readIds = loadIdSet(STORAGE_KEY_READ);
    const deletedSec = loadIdSet(STORAGE_KEY_DELETED_SEC);
    const seenModIds = new Set<string>();
    const merged = new Map<string, WachyNotification>();

    const all = [
      ...INITIAL_MODERATION_ACTIONS.map(moderationToNotification),
      ...BASE_NOTIFICATIONS
    ];

    for (const item of all) {
      if (item.moderationActionId) {
        if (seenModIds.has(item.moderationActionId)) continue;
        seenModIds.add(item.moderationActionId);
      }
      if (item.category === 'Security' && deletedSec.has(item.id)) continue;
      if (!merged.has(item.id)) {
        merged.set(item.id, { ...item, isRead: item.isRead || readIds.has(item.id) });
      }
    }

    return Array.from(merged.values()).sort((a, b) => b.timestampMs - a.timestampMs);
  },

  markAsRead(id: string) {
    const readIds = loadIdSet(STORAGE_KEY_READ);
    readIds.add(id);
    saveIdSet(STORAGE_KEY_READ, readIds);
    return this.loadNotifications();
  },

  markAllAsRead(category?: NotificationCategory) {
    const readIds = loadIdSet(STORAGE_KEY_READ);
    this.loadNotifications().forEach((n) => {
      if (!category || n.category === category) readIds.add(n.id);
    });
    saveIdSet(STORAGE_KEY_READ, readIds);
    return this.loadNotifications();
  },

  deleteSecurityFromFeed(id: string) {
    const isSecurity = id.startsWith('notif_sec_') || id.startsWith('notif_mod_');
    if (!isSecurity) {
      return {
        ok: false,
        error: 'Only Security notifications can be permanently deleted from the feed.',
        items: this.loadNotifications()
      };
    }
    // Permanently hides from visible feed ONLY; protected audit logs are untouched.
    const deletedSec = loadIdSet(STORAGE_KEY_DELETED_SEC);
    deletedSec.add(id);
    saveIdSet(STORAGE_KEY_DELETED_SEC, deletedSec);
    return { ok: true, items: this.loadNotifications() };
  }
};
