import { RecentPersonInteraction } from '../types/recentPeople';

export const MAX_RECENT_PEOPLE = 100;

/**
 * Pure interaction upsert for Recent People:
 * - Never includes the current user or system pseudo-user
 * - Deduplicates strictly by userId (re-interacting across rooms updates timestamp & details)
 * - Sorts newest interaction first
 * - Caps list at 100 unique profiles, removing oldest entries when exceeded
 */
export function upsertRecentInteraction(
  existing: RecentPersonInteraction[],
  incoming: RecentPersonInteraction,
  currentUserId: string
): RecentPersonInteraction[] {
  if (!incoming.userId || incoming.userId === currentUserId || incoming.userId === 'system') {
    return existing;
  }

  const withoutDuplicate = existing.filter((p) => p.userId !== incoming.userId);
  return [incoming, ...withoutDuplicate]
    .sort((a, b) => b.lastInteractedAtMs - a.lastInteractedAtMs)
    .slice(0, MAX_RECENT_PEOPLE);
}

export function formatRecentTimeLabel(timestampMs: number, nowMs: number = Date.now()): string {
  const diffSec = Math.max(0, Math.floor((nowMs - timestampMs) / 1000));
  if (diffSec < 60) return 'Just now';
  const diffMin = Math.floor(diffSec / 60);
  if (diffMin < 60) return `${diffMin}m ago`;
  const diffHr = Math.floor(diffMin / 60);
  if (diffHr < 24) return `${diffHr}h ago`;
  const diffDays = Math.floor(diffHr / 24);
  if (diffDays === 1) return 'Yesterday';
  return `${diffDays}d ago`;
}

export function createInitialRecentPeople(nowMs: number = Date.now()): RecentPersonInteraction[] {
  return [
    {
      userId: 'user_nora',
      displayName: 'Nora Lindqvist',
      username: 'nora_l',
      avatarUrl:
        'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=120&auto=format&fit=crop&q=80',
      bio: 'Nordic noir & documentary fan.',
      lastInteractionText: 'Waved in Interstellar 4K IMAX Party',
      lastRoomCode: 'W0001',
      lastInteractedAtMs: nowMs - 6 * 60 * 1000
    },
    {
      userId: 'rp_mira',
      displayName: 'Mira Patel',
      username: 'mira_cinema',
      avatarUrl:
        'https://images.unsplash.com/photo-1517841905240-472988babdf9?w=120&auto=format&fit=crop&q=80',
      bio: 'Sci-fi marathon regular and sound design fan.',
      lastInteractionText: 'Chatted in Interstellar 4K IMAX Party',
      lastRoomCode: 'W0001',
      lastInteractedAtMs: nowMs - 12 * 60 * 1000
    },
    {
      userId: 'user_elena',
      displayName: 'Elena Rostova',
      username: 'elena_films',
      avatarUrl:
        'https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=120&auto=format&fit=crop&q=80',
      bio: 'Sci-fi & A24 marathon host. Always down for late-night director cuts.',
      lastInteractionText: 'Chatted in Lo-Fi Study & Anime Chill',
      lastRoomCode: 'W0010',
      lastInteractedAtMs: nowMs - 28 * 60 * 1000
    },
    {
      userId: 'rp_noah',
      displayName: 'Noah Brooks',
      username: 'noah_frames',
      avatarUrl:
        'https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=120&auto=format&fit=crop&q=80',
      bio: 'Always down for late-night indie screenings.',
      lastInteractionText: 'Waved in Midnight Sci-Fi Hangout',
      lastRoomCode: 'W0004',
      lastInteractedAtMs: nowMs - 48 * 60 * 1000
    },
    {
      userId: 'rp_chloe',
      displayName: 'Chloe Tanaka',
      username: 'chloe_t',
      avatarUrl:
        'https://images.unsplash.com/photo-1524504388940-b1c1722653e1?w=120&auto=format&fit=crop&q=80',
      bio: 'Anime ost collector & weekend watch party host.',
      lastInteractionText: 'Reacted in Anime Night Lounge',
      lastRoomCode: 'W0006',
      lastInteractedAtMs: nowMs - 3 * 3600 * 1000
    },
    {
      userId: 'rp_liam',
      displayName: 'Liam Ortega',
      username: 'liam_o99',
      avatarUrl:
        'https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?w=120&auto=format&fit=crop&q=80',
      bio: 'Live sports & documentary buff.',
      lastInteractionText: 'Chatted in Premier League Watch Along',
      lastRoomCode: 'W0008',
      lastInteractedAtMs: nowMs - 7 * 3600 * 1000
    },
    {
      userId: 'rp_hana',
      displayName: 'Hana Kim',
      username: 'hana_reel',
      avatarUrl:
        'https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=120&auto=format&fit=crop&q=80',
      bio: 'Film festival follower & director commentary nerd.',
      lastInteractionText: 'Waved in Late Night Cinema Club',
      lastRoomCode: 'W0003',
      lastInteractedAtMs: nowMs - 26 * 3600 * 1000
    }
  ];
}

export function createStressTestRecentPeople(
  count: number = 105,
  nowMs: number = Date.now()
): RecentPersonInteraction[] {
  const result: RecentPersonInteraction[] = [];
  for (let i = 1; i <= count; i++) {
    result.push({
      userId: `rp_bulk_${i}`,
      displayName: `Viewer ${String(i).padStart(3, '0')}`,
      username: `viewer_${String(i).padStart(3, '0')}`,
      bio: 'Random watch room participant.',
      lastInteractionText: `Chatted in Random Room #${(i % 12) + 1}`,
      lastRoomCode: `W${String(100 + i).padStart(4, '0')}`,
      lastInteractedAtMs: nowMs - i * 60_000
    });
  }
  return result.slice(0, MAX_RECENT_PEOPLE);
}
