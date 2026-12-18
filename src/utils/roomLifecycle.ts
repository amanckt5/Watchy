import {
  FutureVideoSourceOption,
  PrivateJoinRequest,
  RoomCodeConfig,
  RoomCodeCooldownRecord,
  RoomInvitation,
  RoomPermissionSet,
  VideoSourceMetadata,
  WachyRoom
} from '../types/room';

export const CURRENT_PREVIEW_USER = {
  userId: 'current-user',
  displayName: 'You',
  username: 'alex_wachy',
  avatarUrl:
    'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=120&auto=format&fit=crop&q=80'
};

export const DIRECTORY_PEERS = [
  {
    userId: 'user-aryan',
    displayName: 'Aryan Sharma',
    username: 'aryan_cine',
    avatarUrl:
      'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=120&auto=format&fit=crop&q=80'
  },
  {
    userId: 'user-sophia',
    displayName: 'Sophia Lin',
    username: 'sophia_l',
    avatarUrl:
      'https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=120&auto=format&fit=crop&q=80'
  },
  {
    userId: 'user-marcus',
    displayName: 'Marcus Cole',
    username: 'marcus_c',
    avatarUrl:
      'https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?w=120&auto=format&fit=crop&q=80'
  },
  {
    userId: 'user-elena',
    displayName: 'Elena Rostova',
    username: 'elena_r',
    avatarUrl:
      'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=120&auto=format&fit=crop&q=80'
  },
  {
    userId: 'user-david',
    displayName: 'David Kim',
    username: 'david_k',
    avatarUrl:
      'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=120&auto=format&fit=crop&q=80'
  }
];

export const FUTURE_VIDEO_SOURCES: FutureVideoSourceOption[] = [
  { id: 'netflix', name: 'Netflix', subtitle: 'Synced cinema playback', badgeLabel: 'Coming Soon' },
  { id: 'prime', name: 'Amazon Prime Video', subtitle: 'Prime Watch Party', badgeLabel: 'Coming Soon' },
  { id: 'crunchyroll', name: 'Crunchyroll', subtitle: 'Anime simulcasts', badgeLabel: 'Coming Soon' },
  { id: 'gallery', name: 'Gallery', subtitle: 'Device video library', badgeLabel: 'Coming Soon' },
  { id: 'google_photos', name: 'Google Photos', subtitle: 'Cloud video albums', badgeLabel: 'Coming Soon' },
  { id: 'google_drive', name: 'Google Drive', subtitle: 'Shared video files', badgeLabel: 'Coming Soon' }
];

export type VideoLinkValidationResult =
  | { kind: 'empty' }
  | { kind: 'valid'; metadata: VideoSourceMetadata }
  | { kind: 'invalid'; errorMessage: string };

const DIRECT_MEDIA_EXTENSIONS = ['.mp4', '.webm', '.m3u8', '.mov', '.mkv'];
const YOUTUBE_ID_REGEX = /^[A-Za-z0-9_-]{6,15}$/;

export function validateVideoLink(rawInput: string): VideoLinkValidationResult {
  const trimmed = rawInput.trim();
  if (!trimmed) {
    return { kind: 'empty' };
  }

  if (/\s/.test(trimmed)) {
    return { kind: 'invalid', errorMessage: 'Video link cannot contain spaces.' };
  }

  const normalizedUrl = /^https?:\/\//i.test(trimmed)
    ? trimmed
    : trimmed.includes('.')
    ? `https://${trimmed}`
    : '';

  if (!normalizedUrl) {
    return {
      kind: 'invalid',
      errorMessage: 'Please enter a valid video URL (e.g. https://youtube.com/...).'
    };
  }

  let parsed: URL;
  try {
    parsed = new URL(normalizedUrl);
  } catch {
    return { kind: 'invalid', errorMessage: 'Invalid URL format. Check the link and try again.' };
  }

  if (parsed.protocol !== 'http:' && parsed.protocol !== 'https:') {
    return { kind: 'invalid', errorMessage: 'Only http:// and https:// video links are supported.' };
  }

  const host = parsed.hostname.toLowerCase().replace(/^www\./, '').replace(/^m\./, '');
  if (!host || !host.includes('.')) {
    return { kind: 'invalid', errorMessage: 'Please enter a complete web video link.' };
  }

  // 1. YouTube
  if (host === 'youtube.com' || host === 'youtu.be' || host === 'music.youtube.com') {
    let videoId: string | null = null;
    if (host === 'youtu.be') {
      const seg = parsed.pathname.replace(/^\/+/, '').split('/')[0];
      if (seg && YOUTUBE_ID_REGEX.test(seg)) videoId = seg;
    } else {
      const vParam = parsed.searchParams.get('v');
      if (vParam && YOUTUBE_ID_REGEX.test(vParam)) {
        videoId = vParam;
      } else {
        const parts = parsed.pathname.split('/').filter(Boolean);
        if (parts.length >= 2 && ['shorts', 'live', 'embed', 'v'].includes(parts[0])) {
          if (YOUTUBE_ID_REGEX.test(parts[1])) videoId = parts[1];
        }
      }
    }
    if (!videoId) {
      return {
        kind: 'invalid',
        errorMessage: 'Paste a specific YouTube video or live stream link.'
      };
    }
    return {
      kind: 'valid',
      metadata: {
        rawUrl: trimmed,
        normalizedUrl,
        platform: 'YouTube',
        title: `YouTube Video (${videoId.slice(0, 8)})`,
        thumbnailUrl: `https://img.youtube.com/vi/${videoId}/hqdefault.jpg`
      }
    };
  }

  // 2. Vimeo
  if (host === 'vimeo.com' || host === 'player.vimeo.com') {
    const segs = parsed.pathname.split('/').filter(Boolean);
    const idSeg = segs.find((s) => /^\d{5,}$/.test(s));
    if (!idSeg) {
      return {
        kind: 'invalid',
        errorMessage: 'Paste a valid Vimeo video URL (e.g. vimeo.com/123456).'
      };
    }
    return {
      kind: 'valid',
      metadata: {
        rawUrl: trimmed,
        normalizedUrl,
        platform: 'Vimeo',
        title: `Vimeo Stream #${idSeg}`
      }
    };
  }

  // 3. Twitch
  if (host === 'twitch.tv' || host === 'clips.twitch.tv') {
    const channel = parsed.pathname.split('/').filter(Boolean)[0];
    if (!channel) {
      return { kind: 'invalid', errorMessage: 'Paste a Twitch channel or clip URL.' };
    }
    return {
      kind: 'valid',
      metadata: {
        rawUrl: trimmed,
        normalizedUrl,
        platform: 'Twitch',
        title: `Twitch • ${channel}`
      }
    };
  }

  // 4. Direct playable video files
  const pathLower = parsed.pathname.toLowerCase();
  if (DIRECT_MEDIA_EXTENSIONS.some((ext) => pathLower.endsWith(ext))) {
    const fileName = parsed.pathname.split('/').filter(Boolean).pop() || 'Direct Stream';
    return {
      kind: 'valid',
      metadata: {
        rawUrl: trimmed,
        normalizedUrl,
        platform: 'Direct Video',
        title: fileName
      }
    };
  }

  return {
    kind: 'invalid',
    errorMessage: 'Unsupported link. Paste a YouTube, Vimeo, Twitch, or direct .mp4 / .m3u8 video link.'
  };
}

export function validateNumericPassword(
  password: string
): { valid: true } | { valid: false; errorMessage: string } {
  if (!password) {
    return {
      valid: false,
      errorMessage: 'Numeric room password is required for Private rooms.'
    };
  }
  if (!/^\d+$/.test(password)) {
    return {
      valid: false,
      errorMessage: 'Password must contain numbers only (0-9).'
    };
  }
  if (password.length < 4) {
    return { valid: false, errorMessage: 'Enter at least 4 digits.' };
  }
  if (password.length > 8) {
    return { valid: false, errorMessage: 'Password cannot exceed 8 digits.' };
  }
  return { valid: true };
}

export const DEFAULT_ROOM_CODE_CONFIG: RoomCodeConfig = {
  prefix: 'W',
  digitsCount: 4,
  alphabet: '0123456789',
  cooldownDurationMs: 5 * 60 * 1000
};

export function normalizeRoomCode(raw: string): string {
  return raw.trim().toUpperCase().replace(/^WACHY-/, '').trim();
}

export function formatRoomCodeFromSlot(slotNumber: number, config: RoomCodeConfig): string {
  const alpha = config.alphabet || '0123456789';
  if (alpha === '0123456789') {
    return config.prefix + String(slotNumber).padStart(config.digitsCount, '0');
  }
  const chars = new Array<string>(config.digitsCount);
  let val = slotNumber;
  for (let i = config.digitsCount - 1; i >= 0; i--) {
    chars[i] = alpha[val % alpha.length];
    val = Math.floor(val / alpha.length);
  }
  return config.prefix + chars.join('');
}

export function allocateRoomCode(
  activeRoomCodes: string[],
  cooldowns: RoomCodeCooldownRecord[],
  cursorSlot: number,
  config: RoomCodeConfig = DEFAULT_ROOM_CODE_CONFIG,
  nowMs: number = Date.now()
): { code: string; nextCursorSlot: number; activeCooldowns: RoomCodeCooldownRecord[] } {
  const activeCooldowns = cooldowns.filter((c) => nowMs < c.availableAtMs);
  const activeSet = new Set(activeRoomCodes.map(normalizeRoomCode));
  const cooldownSet = new Set(activeCooldowns.map((c) => normalizeRoomCode(c.roomCode)));

  for (let offset = 1; offset <= 10000; offset++) {
    const slotNumber = ((cursorSlot + offset - 1) % 9999) + 1;
    const candidate = formatRoomCodeFromSlot(slotNumber, config);
    if (!activeSet.has(candidate) && !cooldownSet.has(candidate)) {
      return { code: candidate, nextCursorSlot: slotNumber, activeCooldowns };
    }
  }

  return {
    code: formatRoomCodeFromSlot((nowMs % 9000) + 1000, config),
    nextCursorSlot: cursorSlot + 1,
    activeCooldowns
  };
}

export function isRoomOwner(room: WachyRoom, userId: string): boolean {
  return room.ownerId === userId;
}

export function canUserApproveRequests(room: WachyRoom, userId: string): boolean {
  return (
    room.ownerId === userId ||
    room.admins.some((a) => a.userId === userId && a.permissions.canApproveJoinRequests)
  );
}

export function canUserInvite(room: WachyRoom, userId: string): boolean {
  return (
    room.ownerId === userId ||
    room.admins.some((a) => a.userId === userId && a.permissions.canInviteUsers)
  );
}

export function canUserManageVideo(room: WachyRoom, userId: string): boolean {
  return (
    room.roomType === 'WATCH_PARTY' &&
    (room.ownerId === userId ||
      room.admins.some((a) => a.userId === userId && a.permissions.canManageVideo))
  );
}

export function canUserControlPlayback(room: WachyRoom, userId: string): boolean {
  return (
    room.roomType === 'WATCH_PARTY' &&
    (room.allowHostOnlyPlayback === false || canUserManageVideo(room, userId))
  );
}

export function canUserUseMicrophone(room: WachyRoom, userId: string): boolean {
  return (
    room.roomType === 'HANGOUT' &&
    room.isVoiceEnabled !== false &&
    (room.ownerId === userId || room.allowParticipantMic !== false)
  );
}

export function canUserSendGroupChat(room: WachyRoom, userId: string): boolean {
  return (
    room.allowGroupChat !== false ||
    room.ownerId === userId ||
    room.admins.some((a) => a.userId === userId)
  );
}

export function canViewInPublicDiscover(room: WachyRoom): boolean {
  return room.status === 'ACTIVE' && room.privacy === 'PUBLIC';
}

export function hasPendingInviteForUser(
  invitations: RoomInvitation[],
  roomId: string,
  userId: string
): boolean {
  return invitations.some(
    (inv) => inv.roomId === roomId && inv.targetUserId === userId && inv.status === 'PENDING'
  );
}

export function hasApprovedRequestForUser(
  requests: PrivateJoinRequest[],
  roomId: string,
  userId: string
): boolean {
  return requests.some(
    (req) => req.roomId === roomId && req.requesterId === userId && req.status === 'APPROVED'
  );
}

export function canEnterRoomDirectly(
  room: WachyRoom,
  userId: string,
  invitations: RoomInvitation[],
  joinRequests: PrivateJoinRequest[]
): boolean {
  if (room.status !== 'ACTIVE') return false;
  if (room.privacy === 'PUBLIC') return true;
  if (room.ownerId === userId) return true;
  if (room.participants.some((p) => p.userId === userId)) return true;
  if (hasPendingInviteForUser(invitations, room.internalId, userId)) return true;
  if (hasApprovedRequestForUser(joinRequests, room.internalId, userId)) return true;
  return false;
}

export function getEffectivePermissionSummary(perms: RoomPermissionSet): string {
  const parts: string[] = [];
  if (perms.canApproveJoinRequests) parts.push('Approve Requests');
  if (perms.canInviteUsers) parts.push('Invite Users');
  if (perms.canManageVideo) parts.push('Manage Video');
  return parts.length > 0 ? parts.join(' • ') : 'No permissions';
}

export function createInitialRooms(nowMs: number = Date.now()): WachyRoom[] {
  return [
    {
      internalId: 'room_internal_001',
      roomCode: 'W0001',
      title: 'Interstellar 4K IMAX Party',
      roomType: 'WATCH_PARTY',
      videoSource: {
        rawUrl: 'https://www.youtube.com/watch?v=zSWdZVtXT7E',
        normalizedUrl: 'https://www.youtube.com/watch?v=zSWdZVtXT7E',
        platform: 'YouTube',
        title: 'Interstellar (2014) • 4K HDR',
        thumbnailUrl:
          'https://images.unsplash.com/photo-1534447677768-be436bb09401?w=600&auto=format&fit=crop&q=80'
      },
      privacy: 'PUBLIC',
      numericPassword: null,
      ownerId: 'user-aryan',
      ownerName: 'Aryan Sharma',
      ownerUsername: 'aryan_cine',
      ownerAvatarUrl:
        'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=120&auto=format&fit=crop&q=80',
      admins: [],
      participants: [
        {
          userId: 'user-aryan',
          displayName: 'Aryan Sharma',
          username: 'aryan_cine',
          avatarUrl:
            'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=120&auto=format&fit=crop&q=80',
          isOwner: true,
          isOnline: true
        },
        {
          userId: 'user-sophia',
          displayName: 'Sophia Lin',
          username: 'sophia_l',
          avatarUrl:
            'https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=120&auto=format&fit=crop&q=80',
          isOwner: false,
          isOnline: true
        },
        {
          userId: 'user-marcus',
          displayName: 'Marcus Cole',
          username: 'marcus_c',
          avatarUrl:
            'https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?w=120&auto=format&fit=crop&q=80',
          isOwner: false,
          isOnline: true
        }
      ],
      status: 'ACTIVE',
      hasFriendInside: true,
      isTrending: true,
      category: 'Movies',
      thumbnailUrl:
        'https://images.unsplash.com/photo-1534447677768-be436bb09401?w=600&auto=format&fit=crop&q=80',
      createdAtMs: nowMs - 3600_000
    },
    {
      internalId: 'room_internal_002',
      roomCode: 'W0004',
      title: 'Midnight Sci-Fi Hangout',
      roomType: 'HANGOUT',
      videoSource: null,
      privacy: 'PUBLIC',
      numericPassword: null,
      ownerId: 'user-sophia',
      ownerName: 'Sophia Lin',
      ownerUsername: 'sophia_l',
      ownerAvatarUrl:
        'https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=120&auto=format&fit=crop&q=80',
      admins: [],
      participants: [
        {
          userId: 'user-sophia',
          displayName: 'Sophia Lin',
          username: 'sophia_l',
          avatarUrl:
            'https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=120&auto=format&fit=crop&q=80',
          isOwner: true,
          isOnline: true
        },
        {
          userId: 'user-david',
          displayName: 'David Kim',
          username: 'david_k',
          avatarUrl:
            'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=120&auto=format&fit=crop&q=80',
          isOwner: false,
          isOnline: true
        }
      ],
      status: 'ACTIVE',
      hasFriendInside: true,
      isTrending: false,
      category: 'Hangout',
      thumbnailUrl:
        'https://images.unsplash.com/photo-1518709268805-4e9042af9f23?w=600&auto=format&fit=crop&q=80',
      createdAtMs: nowMs - 2400_000
    },
    {
      internalId: 'room_internal_003',
      roomCode: 'W0008',
      title: 'Premier League Watch Along',
      roomType: 'WATCH_PARTY',
      videoSource: {
        rawUrl: 'https://www.twitch.tv/wachy_sports',
        normalizedUrl: 'https://www.twitch.tv/wachy_sports',
        platform: 'Twitch',
        title: 'Premier League Matchday Live'
      },
      privacy: 'PUBLIC',
      numericPassword: null,
      ownerId: 'user-marcus',
      ownerName: 'Marcus Cole',
      ownerUsername: 'marcus_c',
      ownerAvatarUrl:
        'https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?w=120&auto=format&fit=crop&q=80',
      admins: [],
      participants: [
        {
          userId: 'user-marcus',
          displayName: 'Marcus Cole',
          username: 'marcus_c',
          avatarUrl:
            'https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?w=120&auto=format&fit=crop&q=80',
          isOwner: true,
          isOnline: true
        }
      ],
      status: 'ACTIVE',
      hasFriendInside: false,
      isTrending: true,
      category: 'Sports',
      thumbnailUrl:
        'https://images.unsplash.com/photo-1508098682722-e99c43a406b2?w=600&auto=format&fit=crop&q=80',
      createdAtMs: nowMs - 1800_000
    },
    // Private room where current user WAS explicitly invited (visible ONLY in Invited, NEVER in Discover)
    {
      internalId: 'room_internal_004',
      roomCode: 'W0010',
      title: 'Lo-Fi Study & Anime Chill',
      roomType: 'WATCH_PARTY',
      videoSource: {
        rawUrl: 'https://www.youtube.com/watch?v=jfKfPfyJRdk',
        normalizedUrl: 'https://www.youtube.com/watch?v=jfKfPfyJRdk',
        platform: 'YouTube',
        title: 'Lofi Girl - beats to relax/study to',
        thumbnailUrl:
          'https://images.unsplash.com/photo-1578632767115-351597cf2477?w=600&auto=format&fit=crop&q=80'
      },
      privacy: 'PRIVATE',
      numericPassword: '2468',
      ownerId: 'user-elena',
      ownerName: 'Elena Rostova',
      ownerUsername: 'elena_r',
      ownerAvatarUrl:
        'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=120&auto=format&fit=crop&q=80',
      admins: [],
      participants: [
        {
          userId: 'user-elena',
          displayName: 'Elena Rostova',
          username: 'elena_r',
          avatarUrl:
            'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=120&auto=format&fit=crop&q=80',
          isOwner: true,
          isOnline: true
        }
      ],
      status: 'ACTIVE',
      hasFriendInside: true,
      isTrending: false,
      category: 'Music',
      thumbnailUrl:
        'https://images.unsplash.com/photo-1578632767115-351597cf2477?w=600&auto=format&fit=crop&q=80',
      createdAtMs: nowMs - 900_000
    },
    // Unlisted Private Room for testing Code Lookup + Password + Approval (code: W0014, PIN: 1234)
    {
      internalId: 'room_internal_005',
      roomCode: 'W0014',
      title: 'Directors Cut Screening (Private)',
      roomType: 'WATCH_PARTY',
      videoSource: {
        rawUrl: 'https://vimeo.com/76979871',
        normalizedUrl: 'https://vimeo.com/76979871',
        platform: 'Vimeo',
        title: 'Indie Short Film Premiere'
      },
      privacy: 'PRIVATE',
      numericPassword: '1234',
      ownerId: 'user-david',
      ownerName: 'David Kim',
      ownerUsername: 'david_k',
      ownerAvatarUrl:
        'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=120&auto=format&fit=crop&q=80',
      admins: [
        {
          userId: 'user-sophia',
          displayName: 'Sophia Lin',
          username: 'sophia_l',
          permissions: {
            canApproveJoinRequests: true,
            canInviteUsers: false,
            canManageVideo: false
          },
          assignedByOwnerId: 'user-david'
        }
      ],
      participants: [
        {
          userId: 'user-david',
          displayName: 'David Kim',
          username: 'david_k',
          avatarUrl:
            'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=120&auto=format&fit=crop&q=80',
          isOwner: true,
          isOnline: true
        },
        {
          userId: 'user-sophia',
          displayName: 'Sophia Lin',
          username: 'sophia_l',
          avatarUrl:
            'https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=120&auto=format&fit=crop&q=80',
          isOwner: false,
          isOnline: true
        }
      ],
      status: 'ACTIVE',
      hasFriendInside: false,
      isTrending: false,
      category: 'Movies',
      thumbnailUrl:
        'https://images.unsplash.com/photo-1635805737707-575885ab0820?w=600&auto=format&fit=crop&q=80',
      createdAtMs: nowMs - 600_000
    }
  ];
}

export function createInitialInvitations(nowMs: number = Date.now()): RoomInvitation[] {
  return [
    {
      id: 'inv_001',
      roomId: 'room_internal_004',
      roomCode: 'W0010',
      roomTitle: 'Lo-Fi Study & Anime Chill',
      roomType: 'WATCH_PARTY',
      hostName: 'Elena Rostova',
      targetUserId: CURRENT_PREVIEW_USER.userId,
      targetUsername: CURRENT_PREVIEW_USER.username,
      invitedByUserId: 'user-elena',
      status: 'PENDING',
      createdAtMs: nowMs - 300_000
    }
  ];
}
