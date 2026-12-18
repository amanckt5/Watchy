export const WACHY_DM_TOKENS = {
  onlineRingColor: '#72B58A',
  readTickBlue: '#2563EB',
  unreadBadgeBlue: '#2563EB',
  sentTickGrey: '#8E8E9E'
} as const;

/**
 * Strictly two message statuses for outgoing DM messages:
 * - 'sent': single neutral grey tick
 * - 'read': double blue (#2563EB) ticks
 */
export type DmMessageStatus = 'sent' | 'read';

export type DmMessageType = 'text' | 'image' | 'video' | 'attachment';

export type DmDeleteMode = 'self_only' | 'both_sides';

export interface DmDeletionRecord {
  conversationId: string;
  participantId: string;
  mode: DmDeleteMode;
  deletedAtMs: number;
}

export interface DmMessage {
  id: string;
  conversationId: string;
  senderId: string;
  isOutgoing: boolean;
  type: DmMessageType;
  content: string;
  attachmentLabel?: string;
  timestampLabel: string;
  timestampMs: number;
  status?: DmMessageStatus;
}

export interface DmConversation {
  id: string;
  participantId: string;
  participantName: string;
  participantUsername: string;
  participantAvatar: string;
  participantBio: string;
  isFriend: boolean;
  isOnline: boolean;
  participantAllowsOnlineStatus: boolean;
  latestMessageText: string;
  latestMessageType: DmMessageType;
  latestMessageAttachmentLabel?: string;
  latestMessageTimeLabel: string;
  latestMessageTimestampMs: number;
  unreadCount: number;
  isLatestOutgoing: boolean;
  latestMessageStatus?: DmMessageStatus;
  isMuted: boolean;
}

/**
 * Unified connection request model (Friend = DM Contact).
 * Accepting establishes friendship and enables one-to-one direct messaging.
 */
export interface ConnectionRequest {
  id: string;
  senderId: string;
  displayName: string;
  username: string;
  avatar: string;
  bio: string;
  introMessage?: string;
  requestedAtLabel: string;
  isOnline: boolean;
  allowsOnlineStatus: boolean;
}

export interface DmContactProfile {
  userId: string;
  displayName: string;
  username: string;
  avatar: string;
  bio: string;
  isFriend: boolean;
  isOnline: boolean;
  allowsOnlineStatus: boolean;
  canDirectMessage: boolean;
}

export function formatDmPreview(
  type: DmMessageType,
  text: string,
  attachmentLabel?: string
): string {
  switch (type) {
    case 'image':
      return 'Photo';
    case 'video':
      return 'Video';
    case 'attachment':
      return attachmentLabel || 'Attachment';
    case 'text':
    default:
      return text;
  }
}

export function shouldShowDmOnlineRing(
  isOnline: boolean,
  allowsOnlineStatus: boolean
): boolean {
  return isOnline && allowsOnlineStatus;
}

const NOW = 1_765_000_000_000;

export const INITIAL_DM_CONVERSATIONS: DmConversation[] = [
  {
    id: 'dm_elena',
    participantId: 'user_elena',
    participantName: 'Elena Rostova',
    participantUsername: 'elena_films',
    participantAvatar:
      'https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=100&auto=format&fit=crop&q=60',
    participantBio: 'Sci-fi & A24 marathon host. Always down for late-night director cuts.',
    isFriend: true,
    isOnline: true,
    participantAllowsOnlineStatus: true,
    latestMessageText: 'Are we starting Dune Part Two at 9:30 tonight?',
    latestMessageType: 'text',
    latestMessageTimeLabel: '2m',
    latestMessageTimestampMs: NOW - 2 * 60_000,
    unreadCount: 2,
    isLatestOutgoing: false,
    isMuted: false
  },
  {
    id: 'dm_kai',
    participantId: 'user_kai',
    participantName: 'Kai Tanaka',
    participantUsername: 'kai_cinema',
    participantAvatar:
      'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=100&auto=format&fit=crop&q=60',
    participantBio: 'IMAX & anime soundtracks enthusiast.',
    isFriend: true,
    isOnline: true,
    participantAllowsOnlineStatus: true,
    latestMessageText: 'Sounds good, see you in the lobby!',
    latestMessageType: 'text',
    latestMessageTimeLabel: '18m',
    latestMessageTimestampMs: NOW - 18 * 60_000,
    unreadCount: 0,
    isLatestOutgoing: true,
    latestMessageStatus: 'read',
    isMuted: false
  },
  {
    id: 'dm_sneha',
    participantId: 'user_sneha',
    participantName: 'Sneha Patel',
    participantUsername: 'sneha_p',
    participantAvatar:
      'https://images.unsplash.com/photo-1517841905240-472988babdf9?w=100&auto=format&fit=crop&q=60',
    participantBio: 'Indie cinema curator and weekend thriller host.',
    isFriend: true,
    isOnline: false,
    participantAllowsOnlineStatus: true,
    latestMessageText: '',
    latestMessageType: 'image',
    latestMessageTimeLabel: '1h',
    latestMessageTimestampMs: NOW - 60 * 60_000,
    unreadCount: 1,
    isLatestOutgoing: false,
    isMuted: false
  },
  {
    id: 'dm_aryan',
    participantId: 'user_aryan',
    participantName: 'Aryan Mehta',
    participantUsername: 'aryan_m',
    participantAvatar:
      'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=100&auto=format&fit=crop&q=60',
    participantBio: 'Nolan & Villeneuve stan.',
    isFriend: true,
    isOnline: false,
    participantAllowsOnlineStatus: true,
    latestMessageText: 'Sent you the watchlist queue for Friday.',
    latestMessageType: 'text',
    latestMessageTimeLabel: '3h',
    latestMessageTimestampMs: NOW - 3 * 60 * 60_000,
    unreadCount: 0,
    isLatestOutgoing: true,
    latestMessageStatus: 'sent',
    isMuted: false
  },
  {
    id: 'dm_marcus',
    participantId: 'user_marcus',
    participantName: 'Marcus Vance',
    participantUsername: 'marcus_v',
    participantAvatar:
      'https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?w=100&auto=format&fit=crop&q=60',
    participantBio: 'Anime & horror movie nights.',
    isFriend: true,
    isOnline: true,
    participantAllowsOnlineStatus: true,
    latestMessageText: '',
    latestMessageType: 'video',
    latestMessageTimeLabel: 'Yesterday',
    latestMessageTimestampMs: NOW - 24 * 60 * 60_000,
    unreadCount: 0,
    isLatestOutgoing: false,
    isMuted: true
  },
  {
    id: 'dm_kenji',
    participantId: 'user_kenji',
    participantName: 'Kenji Sato',
    participantUsername: 'kenji_sato',
    participantAvatar:
      'https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=100&auto=format&fit=crop&q=60',
    participantBio: 'Classic Japanese cinema collector.',
    isFriend: true,
    // Intentionally online, but privacy setting disabled: online ring MUST NOT render.
    isOnline: true,
    participantAllowsOnlineStatus: false,
    latestMessageText: 'Let me know when you finish Akira.',
    latestMessageType: 'attachment',
    latestMessageAttachmentLabel: 'Voice note',
    latestMessageTimeLabel: 'Tue',
    latestMessageTimestampMs: NOW - 48 * 60 * 60_000,
    unreadCount: 0,
    isLatestOutgoing: false,
    isMuted: false
  }
];

export const INITIAL_DM_MESSAGES: Record<string, DmMessage[]> = {
  dm_elena: [
    {
      id: 'm1',
      conversationId: 'dm_elena',
      senderId: 'me',
      isOutgoing: true,
      type: 'text',
      content: 'Hey Elena! Loved the Interstellar session last night.',
      timestampLabel: '9:10 PM',
      timestampMs: NOW - 30 * 60_000,
      status: 'read'
    },
    {
      id: 'm2',
      conversationId: 'dm_elena',
      senderId: 'user_elena',
      isOutgoing: false,
      type: 'text',
      content: 'Same! The docking scene audio sync was spotless.',
      timestampLabel: '9:12 PM',
      timestampMs: NOW - 15 * 60_000
    },
    {
      id: 'm3',
      conversationId: 'dm_elena',
      senderId: 'user_elena',
      isOutgoing: false,
      type: 'text',
      content: 'Are we starting Dune Part Two at 9:30 tonight?',
      timestampLabel: '9:28 PM',
      timestampMs: NOW - 2 * 60_000
    }
  ],
  dm_kai: [
    {
      id: 'm4',
      conversationId: 'dm_kai',
      senderId: 'user_kai',
      isOutgoing: false,
      type: 'text',
      content: 'Got the 4K stream buffered and ready.',
      timestampLabel: '8:55 PM',
      timestampMs: NOW - 25 * 60_000
    },
    {
      id: 'm5',
      conversationId: 'dm_kai',
      senderId: 'me',
      isOutgoing: true,
      type: 'text',
      content: 'Sounds good, see you in the lobby!',
      timestampLabel: '9:02 PM',
      timestampMs: NOW - 18 * 60_000,
      status: 'read'
    }
  ],
  dm_sneha: [
    {
      id: 'm6',
      conversationId: 'dm_sneha',
      senderId: 'user_sneha',
      isOutgoing: false,
      type: 'image',
      content: 'Poster mockup for Sunday cinema club',
      timestampLabel: '8:15 PM',
      timestampMs: NOW - 60 * 60_000
    }
  ],
  dm_aryan: [
    {
      id: 'm7',
      conversationId: 'dm_aryan',
      senderId: 'me',
      isOutgoing: true,
      type: 'text',
      content: 'Sent you the watchlist queue for Friday.',
      timestampLabel: '6:14 PM',
      timestampMs: NOW - 3 * 60 * 60_000,
      status: 'sent'
    }
  ],
  dm_marcus: [
    {
      id: 'm8',
      conversationId: 'dm_marcus',
      senderId: 'user_marcus',
      isOutgoing: false,
      type: 'video',
      content: 'Trailer clip',
      timestampLabel: 'Yesterday',
      timestampMs: NOW - 24 * 60 * 60_000
    }
  ],
  dm_kenji: [
    {
      id: 'm9',
      conversationId: 'dm_kenji',
      senderId: 'user_kenji',
      isOutgoing: false,
      type: 'attachment',
      content: 'Quick thoughts on the restoration',
      attachmentLabel: 'Voice note',
      timestampLabel: 'Tue',
      timestampMs: NOW - 48 * 60 * 60_000
    }
  ]
};

export const INITIAL_CONNECTION_REQUESTS: ConnectionRequest[] = [
  {
    id: 'conn_req_1',
    senderId: 'user_nora',
    displayName: 'Nora Lindqvist',
    username: 'nora_l',
    avatar:
      'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=100&auto=format&fit=crop&q=60',
    bio: 'Nordic noir & documentary fan.',
    introMessage: 'Hi! Saw your comment in Global Chat about Arrival—would love to connect!',
    requestedAtLabel: '10m ago',
    isOnline: true,
    allowsOnlineStatus: true
  },
  {
    id: 'conn_req_2',
    senderId: 'user_maya',
    displayName: 'Maya Lin',
    username: 'maya_cinema',
    avatar:
      'https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=100&auto=format&fit=crop&q=60',
    bio: 'Studio Ghibli weekend host.',
    requestedAtLabel: '25m ago',
    isOnline: true,
    allowsOnlineStatus: true
  },
  {
    id: 'conn_req_3',
    senderId: 'user_liam',
    displayName: "Liam O'Connor",
    username: 'liam_oc',
    avatar:
      'https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?w=100&auto=format&fit=crop&q=60',
    bio: 'Cozy comedy marathons.',
    introMessage: 'Hey, could you share the playlist from the Blade Runner room?',
    requestedAtLabel: '1d ago',
    isOnline: true,
    allowsOnlineStatus: false
  }
];
