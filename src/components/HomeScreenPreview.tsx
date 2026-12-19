import React, { useState, useEffect, useRef, useCallback, useMemo } from 'react';
import {
  Menu,
  Settings,
  Bell,
  Search,
  X,
  Users,
  History,
  User,
  MessageSquare,
  Crown,
  CheckCircle,
  Globe,
  Lock,
  Tv,
  Copy,
  Eye,
  EyeOff,
  Hourglass,
  KeyRound,
  Headphones
} from 'lucide-react';
import { PermissionType } from './PermissionDialogPreview';
import { WachyBottomNav, MainNavRoute } from './WachyBottomNav';
import { WachyWordmark } from './WachyWordmark';
import {
  PrivateJoinRequest,
  RoomInvitation,
  WachyRoom
} from '../types/room';
import {
  hasApprovedRequestForUser,
  hasPendingInviteForUser,
  normalizeRoomCode,
  validateNumericPassword
} from '../utils/roomLifecycle';

export interface WatchPartyData {
  id: string;
  roomCode: string;
  title: string;
  hostName: string;
  hostUsername: string;
  hostAvatar: string;
  thumbnailUrl: string;
  category: string;
  videoTitle: string;
  source: string;
  privacy: 'Public' | 'Private';
  roomType: 'WATCH_PARTY' | 'HANGOUT';
  currentViewers: number;
  isLive: boolean;
  isPrivate: boolean;
  hasFriendInside: boolean;
  isTrending: boolean;
  isInvited: boolean;
  isApprovedPrivate: boolean;
  invitationId?: string;
  participants: Array<{
    userId: string;
    displayName: string;
    username: string;
    avatarUrl?: string;
    isOwner: boolean;
    isOnline: boolean;
  }>;
}

export type RoomCodeLookupResult =
  | { kind: 'not_found'; queryCode: string }
  | { kind: 'unavailable'; reason: string }
  | { kind: 'public_or_authorized'; room: WachyRoom }
  | { kind: 'already_pending'; roomCode: string; request: PrivateJoinRequest }
  | { kind: 'requires_password'; roomCode: string; hostDisplayName: string };

export type PrivatePasswordSubmitResult =
  | { kind: 'error'; message: string }
  | { kind: 'already_pending'; request: PrivateJoinRequest }
  | { kind: 'request_submitted'; request: PrivateJoinRequest };

interface HomeScreenPreviewProps {
  themeMode: 'dark' | 'light';
  rooms: WachyRoom[];
  invitations: RoomInvitation[];
  joinRequests: PrivateJoinRequest[];
  currentUserId: string;
  onNavigateToGlobalChat: () => void;
  onNavigateToNotifications: () => void;
  onNavigateToSettings: () => void;
  onNavigateToProfile: () => void;
  onNavigateToHistory?: () => void;
  onNavigateToChat?: () => void;
  onNavigateToRecents?: () => void;
  onNavigateToRoute?: (route: MainNavRoute) => void;
  onNavigateToCreateRoom: () => void;
  onEnterRoom: (roomId: string) => void;
  onDeclineInvitation: (invitationId: string) => void;
  onLookupRoomByCode: (rawCode: string) => RoomCodeLookupResult;
  onSubmitPrivatePassword: (roomCode: string, password: string) => PrivatePasswordSubmitResult;
  onRequestPermission: (type: PermissionType) => void;
  grantedPermissions: Set<PermissionType>;
  onShowToast: (msg: string) => void;
}

function PlatformLogoBadge({ source }: { source: string }) {
  const s = source.toLowerCase();

  if (s.includes('hangout')) {
    return (
      <span
        className="inline-flex items-center justify-center p-1.5 rounded-lg bg-black/40 backdrop-blur-xs border border-white/15 drop-shadow-xs text-slate-100"
        title="Hangout Room"
      >
        <Headphones className="w-[18px] h-[18px]" />
      </span>
    );
  }

  if (s.includes('youtube')) {
    return (
      <span
        className="inline-flex items-center justify-center p-1 rounded-lg bg-black/40 backdrop-blur-xs border border-white/15 drop-shadow-xs"
        title="YouTube"
      >
        <svg className="w-[22px] h-[22px]" viewBox="0 0 24 24" fill="none">
          <rect width="24" height="24" rx="6" fill="#FF0000" />
          <path d="M10 8L16 12L10 16V8Z" fill="white" />
        </svg>
      </span>
    );
  }

  if (s.includes('twitch')) {
    return (
      <span
        className="inline-flex items-center justify-center p-1 rounded-lg bg-black/40 backdrop-blur-xs border border-white/15 drop-shadow-xs"
        title="Twitch"
      >
        <svg className="w-[22px] h-[22px]" viewBox="0 0 24 24" fill="none">
          <rect width="24" height="24" rx="6" fill="#9146FF" />
          <path d="M5 4L4 7V17H8V20L11 17H14L19 12V4H5ZM17 11L15 13H12L10 15V13H7V6H17V11Z" fill="white" />
          <path d="M14 8H15.5V11H14V8ZM10.5 8H12V11H10.5V8Z" fill="#9146FF" />
        </svg>
      </span>
    );
  }

  return (
    <span
      className="inline-flex items-center justify-center p-1 rounded-lg bg-black/40 backdrop-blur-xs border border-white/15 drop-shadow-xs"
      title={source}
    >
      <svg className="w-[22px] h-[22px]" viewBox="0 0 24 24" fill="none">
        <rect width="24" height="24" rx="6" fill="#6C5CE7" />
        <path d="M10 8L16 12L10 16V8Z" fill="white" />
      </svg>
    </span>
  );
}

const FALLBACK_THUMBS = [
  'https://images.unsplash.com/photo-1534447677768-be436bb09401?w=600&auto=format&fit=crop&q=80',
  'https://images.unsplash.com/photo-1518709268805-4e9042af9f23?w=600&auto=format&fit=crop&q=80',
  'https://images.unsplash.com/photo-1508098682722-e99c43a406b2?w=600&auto=format&fit=crop&q=80'
];

export const HomeScreenPreview: React.FC<HomeScreenPreviewProps> = ({
  themeMode,
  rooms,
  invitations,
  joinRequests,
  currentUserId,
  onNavigateToGlobalChat,
  onNavigateToNotifications,
  onNavigateToSettings,
  onNavigateToProfile,
  onNavigateToHistory,
  onNavigateToChat,
  onNavigateToRecents,
  onNavigateToRoute,
  onNavigateToCreateRoom,
  onEnterRoom,
  onDeclineInvitation,
  onLookupRoomByCode,
  onSubmitPrivatePassword,
  onShowToast
}) => {
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedCategory, setSelectedCategory] = useState<'Invited' | 'Friends' | 'Trending' | 'All'>('Invited');
  const [emptyCategoryFilter, setEmptyCategoryFilter] = useState<'Invited' | 'Friends' | 'Trending' | 'All' | null>(null);
  const [isDrawerOpen, setIsDrawerOpen] = useState(false);
  const [isPremiumModalOpen, setIsPremiumModalOpen] = useState(false);
  const [confirmJoinParty, setConfirmJoinParty] = useState<WatchPartyData | null>(null);
  const [selectedPartyViewers, setSelectedPartyViewers] = useState<WatchPartyData | null>(null);
  const [showExitToast, setShowExitToast] = useState(false);

  // Room Code & Private Password Approval dialogs
  const [isCodeLookupOpen, setIsCodeLookupOpen] = useState(false);
  const [codeLookupInput, setCodeLookupInput] = useState('');
  const [codeLookupError, setCodeLookupError] = useState<string | null>(null);
  const [privatePasswordTargetCode, setPrivatePasswordTargetCode] = useState<string | null>(null);
  const [privatePasswordInput, setPrivatePasswordInput] = useState('');
  const [privatePasswordVisible, setPrivatePasswordVisible] = useState(false);
  const [privatePasswordError, setPrivatePasswordError] = useState<string | null>(null);
  const [pendingApprovalModalCode, setPendingApprovalModalCode] = useState<string | null>(null);

  const scrollContainerRef = useRef<HTMLDivElement | null>(null);
  const stickyTabsRef = useRef<HTMLDivElement | null>(null);
  const sectionRefs = useRef<Record<'Invited' | 'Friends' | 'Trending' | 'All', HTMLDivElement | null>>({
    Invited: null,
    Friends: null,
    Trending: null,
    All: null
  });
  const rafIdRef = useRef<number | null>(null);
  const programmaticTargetRef = useRef<'Invited' | 'Friends' | 'Trending' | 'All' | null>(null);
  const programmaticSafetyTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const scrollSettleTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const lastScrollWasManualRef = useRef<boolean>(true);

  useEffect(() => {
    let timer: ReturnType<typeof setTimeout>;
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        if (pendingApprovalModalCode) {
          setPendingApprovalModalCode(null);
          return;
        }
        if (privatePasswordTargetCode) {
          setPrivatePasswordTargetCode(null);
          return;
        }
        if (isCodeLookupOpen) {
          setIsCodeLookupOpen(false);
          return;
        }
        if (selectedPartyViewers) {
          setSelectedPartyViewers(null);
          return;
        }
        if (confirmJoinParty) {
          setConfirmJoinParty(null);
          return;
        }
        if (isDrawerOpen) {
          setIsDrawerOpen(false);
          return;
        }
        if (isPremiumModalOpen) {
          setIsPremiumModalOpen(false);
          return;
        }
        if (searchQuery) {
          handleSearchChange('');
          return;
        }

        if (showExitToast) {
          onShowToast('Exiting application...');
          setShowExitToast(false);
        } else {
          setShowExitToast(true);
          clearTimeout(timer);
          timer = setTimeout(() => {
            setShowExitToast(false);
          }, 2000);
        }
      }
    };

    window.addEventListener('keydown', handleKeyDown);
    return () => {
      window.removeEventListener('keydown', handleKeyDown);
      clearTimeout(timer);
    };
  }, [
    pendingApprovalModalCode,
    privatePasswordTargetCode,
    isCodeLookupOpen,
    selectedPartyViewers,
    confirmJoinParty,
    isDrawerOpen,
    isPremiumModalOpen,
    searchQuery,
    showExitToast,
    onShowToast
  ]);

  const categories: Array<{ id: 'Invited' | 'Friends' | 'Trending' | 'All'; label: string; description: string }> = [
    { id: 'Invited', label: 'Invited', description: "Parties you've been invited to" },
    { id: 'Friends', label: 'Friends', description: 'Parties your friends are watching' },
    { id: 'Trending', label: 'Trending', description: 'Trending watch parties' },
    { id: 'All', label: 'All', description: 'All watch parties' }
  ];

  // Strict projection of active WachyRooms -> WatchPartyData
  // PRIVATE rooms are NEVER projected for unauthorized users.
  const visibleWatchParties: WatchPartyData[] = useMemo(() => {
    return rooms
      .filter((r) => r.status === 'ACTIVE')
      .map((room, idx): WatchPartyData | null => {
        const pendingInvite = invitations.find(
          (inv) =>
            inv.roomId === room.internalId &&
            inv.targetUserId === currentUserId &&
            inv.status === 'PENDING'
        );
        const approvedPrivate = hasApprovedRequestForUser(
          joinRequests,
          room.internalId,
          currentUserId
        );
        const isOwnerOrMember =
          room.ownerId === currentUserId ||
          room.participants.some((p) => p.userId === currentUserId);

        if (
          room.privacy === 'PRIVATE' &&
          !pendingInvite &&
          !approvedPrivate &&
          !isOwnerOrMember
        ) {
          return null;
        }

        return {
          id: room.internalId,
          roomCode: room.roomCode,
          title: room.title,
          hostName: room.ownerName,
          hostUsername: room.ownerUsername,
          hostAvatar: room.ownerAvatarUrl || '',
          thumbnailUrl:
            room.videoSource?.thumbnailUrl ||
            room.thumbnailUrl ||
            FALLBACK_THUMBS[idx % FALLBACK_THUMBS.length],
          category: room.category,
          videoTitle: room.videoSource?.title || `${room.title} (Hangout)`,
          source: room.videoSource?.platform || 'Hangout',
          privacy: room.privacy === 'PRIVATE' ? 'Private' : 'Public',
          roomType: room.roomType,
          currentViewers: Math.max(1, room.participants.length),
          isLive: true,
          isPrivate: room.privacy === 'PRIVATE',
          hasFriendInside: room.hasFriendInside,
          isTrending: room.isTrending,
          isInvited: Boolean(pendingInvite) || approvedPrivate,
          isApprovedPrivate: approvedPrivate,
          invitationId: pendingInvite?.id,
          participants: room.participants
        };
      })
      .filter((item): item is WatchPartyData => item !== null);
  }, [rooms, invitations, joinRequests, currentUserId]);

  const userPendingRequests = useMemo(() => {
    const activeIds = new Set(rooms.filter((r) => r.status === 'ACTIVE').map((r) => r.internalId));
    return joinRequests.filter(
      (req) =>
        req.requesterId === currentUserId &&
        req.status === 'PENDING' &&
        activeIds.has(req.roomId)
    );
  }, [rooms, joinRequests, currentUserId]);

  const matchesSearch = useCallback(
    (party: WatchPartyData) => {
      const trimmed = searchQuery.trim();
      if (!trimmed) return true;

      if (trimmed.startsWith('@')) {
        const userTerm = trimmed.slice(1).trim().toLowerCase();
        if (!userTerm) return true;
        const hostNameLower = party.hostName.toLowerCase();
        const hostUserLower = (party.hostUsername || '').toLowerCase();
        return (
          hostNameLower.includes(userTerm) ||
          hostUserLower.includes(userTerm) ||
          `@${hostNameLower}`.includes(trimmed.toLowerCase()) ||
          `@${hostUserLower}`.includes(trimmed.toLowerCase())
        );
      }

      const q = trimmed.toLowerCase();
      const cleanCodeQuery = normalizeRoomCode(trimmed).toLowerCase();

      return (
        party.hostName.toLowerCase().includes(q) ||
        (party.hostUsername || '').toLowerCase().includes(q) ||
        party.title.toLowerCase().includes(q) ||
        party.videoTitle.toLowerCase().includes(q) ||
        party.category.toLowerCase().includes(q) ||
        party.source.toLowerCase().includes(q) ||
        party.roomCode.toLowerCase().includes(q) ||
        (cleanCodeQuery.length > 0 && party.roomCode.toLowerCase().includes(cleanCodeQuery))
      );
    },
    [searchQuery]
  );

  const searchMatchedParties = useMemo(
    () => visibleWatchParties.filter(matchesSearch),
    [visibleWatchParties, matchesSearch]
  );

  const searchCodeLookup = useMemo(() => {
    if (!searchQuery.trim()) return null;
    return onLookupRoomByCode(searchQuery);
  }, [searchQuery, onLookupRoomByCode]);

  const invitedParties = useMemo(
    () => searchMatchedParties.filter((p) => p.isInvited || p.isApprovedPrivate),
    [searchMatchedParties]
  );

  const friendsParties = useMemo(
    () => searchMatchedParties.filter((p) => !p.isPrivate && p.hasFriendInside && !p.isInvited),
    [searchMatchedParties]
  );

  const trendingParties = useMemo(
    () => searchMatchedParties.filter((p) => !p.isPrivate && (p.isTrending || p.currentViewers >= 20)),
    [searchMatchedParties]
  );

  const discoverParties = useMemo(
    () => searchMatchedParties.filter((p) => !p.isPrivate),
    [searchMatchedParties]
  );

  const feedSections = useMemo(() => {
    const allSections: Array<{
      id: 'Invited' | 'Friends' | 'Trending' | 'All';
      title: string;
      parties: WatchPartyData[];
    }> = [
      { id: 'Invited', title: 'Invited', parties: invitedParties },
      { id: 'Friends', title: 'Friends', parties: friendsParties },
      { id: 'Trending', title: 'Trending', parties: trendingParties },
      { id: 'All', title: 'All Watch Parties', parties: discoverParties }
    ];
    return allSections.filter((section) => section.parties.length > 0);
  }, [invitedParties, friendsParties, trendingParties, discoverParties]);

  const filteredParties = useMemo(() => {
    if (selectedCategory === 'All') return discoverParties;
    if (selectedCategory === 'Invited') return invitedParties;
    if (selectedCategory === 'Friends') return friendsParties;
    if (selectedCategory === 'Trending') return trendingParties;
    return discoverParties;
  }, [selectedCategory, discoverParties, invitedParties, friendsParties, trendingParties]);

  const hasTrimmedSearch = searchQuery.trim().length > 0;

  const computeVisibleCategory = useCallback((): 'Invited' | 'Friends' | 'Trending' | 'All' => {
    const container = scrollContainerRef.current;
    const fallbackId = feedSections[0]?.id ?? 'All';
    if (!container || feedSections.length === 0) return fallbackId;

    const containerRect = container.getBoundingClientRect();
    const stickyRect = stickyTabsRef.current?.getBoundingClientRect();
    const feedTop = stickyRect ? Math.max(containerRect.top, stickyRect.bottom) : containerRect.top;
    const feedHeight = Math.max(1, containerRect.bottom - feedTop);
    const thresholdY = feedTop + feedHeight * 0.25;

    let bestCategory: 'Invited' | 'Friends' | 'Trending' | 'All' | null = null;
    let firstVisibleCategory: 'Invited' | 'Friends' | 'Trending' | 'All' | null = null;

    for (const sec of feedSections) {
      const el = sectionRefs.current[sec.id];
      if (!el) continue;
      const rect = el.getBoundingClientRect();
      if (rect.bottom > feedTop && firstVisibleCategory === null) {
        firstVisibleCategory = sec.id;
      }
      if (rect.top <= thresholdY) {
        bestCategory = sec.id;
      }
    }

    const isAtBottom =
      container.scrollTop > 4 &&
      container.scrollTop + container.clientHeight >= container.scrollHeight - 4;
    if (isAtBottom && feedSections.length >= 2) {
      const lastSec = feedSections[feedSections.length - 1];
      const prevSec = feedSections[feedSections.length - 2];
      const lastEl = sectionRefs.current[lastSec.id];
      const prevEl = sectionRefs.current[prevSec.id];
      if (
        lastEl &&
        lastEl.getBoundingClientRect().top < containerRect.bottom &&
        (!prevEl || prevEl.getBoundingClientRect().top <= feedTop)
      ) {
        return lastSec.id;
      }
    }

    return bestCategory ?? firstVisibleCategory ?? fallbackId;
  }, [feedSections]);

  const handleSearchChange = useCallback(
    (newQuery: string) => {
      const wasBlank = searchQuery.trim().length === 0;
      const nowBlank = newQuery.trim().length === 0;
      if (wasBlank && !nowBlank) {
        if (programmaticSafetyTimerRef.current) clearTimeout(programmaticSafetyTimerRef.current);
        if (scrollSettleTimerRef.current) clearTimeout(scrollSettleTimerRef.current);
        programmaticTargetRef.current = null;
        lastScrollWasManualRef.current = false;
        setEmptyCategoryFilter(null);
        setSelectedCategory('All');
      } else if (!wasBlank && nowBlank) {
        setEmptyCategoryFilter(null);
        lastScrollWasManualRef.current = true;
      }
      setSearchQuery(newQuery);
    },
    [searchQuery]
  );

  const cancelProgrammaticOnUserScroll = useCallback(() => {
    if (programmaticTargetRef.current !== null) {
      programmaticTargetRef.current = null;
      if (programmaticSafetyTimerRef.current) {
        clearTimeout(programmaticSafetyTimerRef.current);
        programmaticSafetyTimerRef.current = null;
      }
      if (scrollSettleTimerRef.current) {
        clearTimeout(scrollSettleTimerRef.current);
        scrollSettleTimerRef.current = null;
      }
    }
    if (!hasTrimmedSearch && !emptyCategoryFilter) {
      lastScrollWasManualRef.current = true;
    }
  }, [hasTrimmedSearch, emptyCategoryFilter]);

  const handleFeedScroll = useCallback(() => {
    if (hasTrimmedSearch || emptyCategoryFilter) return;

    if (programmaticTargetRef.current !== null) {
      if (scrollSettleTimerRef.current) clearTimeout(scrollSettleTimerRef.current);
      scrollSettleTimerRef.current = setTimeout(() => {
        programmaticTargetRef.current = null;
        scrollSettleTimerRef.current = null;
        if (programmaticSafetyTimerRef.current) {
          clearTimeout(programmaticSafetyTimerRef.current);
          programmaticSafetyTimerRef.current = null;
        }
      }, 140);
      return;
    }

    lastScrollWasManualRef.current = true;
    if (rafIdRef.current !== null) return;
    rafIdRef.current = requestAnimationFrame(() => {
      rafIdRef.current = null;
      if (hasTrimmedSearch || emptyCategoryFilter || programmaticTargetRef.current !== null) return;
      const visibleCat = computeVisibleCategory();
      setSelectedCategory((prev) => (prev === visibleCat ? prev : visibleCat));
    });
  }, [hasTrimmedSearch, emptyCategoryFilter, computeVisibleCategory]);

  const handleCategoryClick = useCallback(
    (catId: 'Invited' | 'Friends' | 'Trending' | 'All') => {
      if (hasTrimmedSearch) {
        setSelectedCategory(catId);
        return;
      }

      const targetSectionExists = feedSections.some((sec) => sec.id === catId);
      if (!targetSectionExists) {
        if (programmaticSafetyTimerRef.current) clearTimeout(programmaticSafetyTimerRef.current);
        if (scrollSettleTimerRef.current) clearTimeout(scrollSettleTimerRef.current);
        programmaticTargetRef.current = null;
        lastScrollWasManualRef.current = false;
        setEmptyCategoryFilter(catId);
        setSelectedCategory(catId);
        scrollContainerRef.current?.scrollTo({ top: 0, behavior: 'auto' });
        return;
      }

      const wasEmptyMode = emptyCategoryFilter !== null;
      setEmptyCategoryFilter(null);
      lastScrollWasManualRef.current = false;
      programmaticTargetRef.current = catId;
      setSelectedCategory(catId);

      if (programmaticSafetyTimerRef.current) clearTimeout(programmaticSafetyTimerRef.current);
      programmaticSafetyTimerRef.current = setTimeout(() => {
        programmaticTargetRef.current = null;
        programmaticSafetyTimerRef.current = null;
      }, 1200);

      const scrollToSection = () => {
        const container = scrollContainerRef.current;
        const targetEl = sectionRefs.current[catId];
        if (!container || !targetEl) return;
        const containerRect = container.getBoundingClientRect();
        const stickyHeight = stickyTabsRef.current?.getBoundingClientRect().height ?? 44;
        const targetRect = targetEl.getBoundingClientRect();
        const desiredTop =
          container.scrollTop + (targetRect.top - containerRect.top) - stickyHeight - 6;
        container.scrollTo({
          top: Math.max(0, desiredTop),
          behavior: 'smooth'
        });
      };

      if (wasEmptyMode) {
        requestAnimationFrame(() => requestAnimationFrame(scrollToSection));
      } else {
        scrollToSection();
      }
    },
    [hasTrimmedSearch, feedSections, emptyCategoryFilter]
  );

  useEffect(() => {
    if (hasTrimmedSearch || emptyCategoryFilter || programmaticTargetRef.current !== null) return;
    if (!lastScrollWasManualRef.current) return;
    const frameId = requestAnimationFrame(() => {
      const visibleCat = computeVisibleCategory();
      setSelectedCategory((prev) => (prev === visibleCat ? prev : visibleCat));
    });
    return () => cancelAnimationFrame(frameId);
  }, [hasTrimmedSearch, emptyCategoryFilter, computeVisibleCategory]);

  useEffect(() => {
    return () => {
      if (rafIdRef.current !== null) cancelAnimationFrame(rafIdRef.current);
      if (programmaticSafetyTimerRef.current) clearTimeout(programmaticSafetyTimerRef.current);
      if (scrollSettleTimerRef.current) clearTimeout(scrollSettleTimerRef.current);
    };
  }, []);

  const handleHistoryClick = () => {
    if (onNavigateToHistory) {
      onNavigateToHistory();
    } else {
      onShowToast('Watched History: Screen will be designed in upcoming roadmap.');
    }
  };

  const handleBottomNavNavigate = (route: MainNavRoute) => {
    if (onNavigateToRoute) {
      onNavigateToRoute(route);
    } else {
      if (route === 'global_chat') onNavigateToGlobalChat();
      else if (route === 'chat' && onNavigateToChat) onNavigateToChat();
      else if (route === 'recent_people' && onNavigateToRecents) onNavigateToRecents();
    }
  };

  const openPasswordPromptForCode = (roomCode: string) => {
    setPrivatePasswordTargetCode(roomCode);
    setPrivatePasswordInput('');
    setPrivatePasswordVisible(false);
    setPrivatePasswordError(null);
  };

  const handleCodeLookupSubmit = () => {
    const res = onLookupRoomByCode(codeLookupInput);
    if (res.kind === 'public_or_authorized') {
      setIsCodeLookupOpen(false);
      setCodeLookupInput('');
      setCodeLookupError(null);
      onEnterRoom(res.room.internalId);
    } else if (res.kind === 'requires_password') {
      setIsCodeLookupOpen(false);
      setCodeLookupInput('');
      setCodeLookupError(null);
      openPasswordPromptForCode(res.roomCode);
    } else if (res.kind === 'already_pending') {
      setIsCodeLookupOpen(false);
      setCodeLookupInput('');
      setCodeLookupError(null);
      setPendingApprovalModalCode(res.roomCode);
    } else if (res.kind === 'unavailable') {
      setCodeLookupError(res.reason);
    } else {
      setCodeLookupError(`No active room found for code '${res.queryCode}'.`);
    }
  };

  const handlePasswordSubmit = () => {
    if (!privatePasswordTargetCode) return;
    const pwCheck = validateNumericPassword(privatePasswordInput);
    if (!pwCheck.valid) {
      setPrivatePasswordError(
        'errorMessage' in pwCheck ? pwCheck.errorMessage : 'Invalid password.'
      );
      return;
    }

    const res = onSubmitPrivatePassword(privatePasswordTargetCode, privatePasswordInput);
    if (res.kind === 'error') {
      setPrivatePasswordError(res.message);
      return;
    }

    const targetCode = privatePasswordTargetCode;
    setPrivatePasswordTargetCode(null);
    setPrivatePasswordInput('');
    setPrivatePasswordError(null);
    setPendingApprovalModalCode(targetCode);
  };

  const currentCategoryObj = categories.find((c) => c.id === selectedCategory) || categories[3];

  const renderPartyCard = (party: WatchPartyData, keyPrefix: string) => (
    <div
      key={`${keyPrefix}-${party.id}`}
      onClick={() => setConfirmJoinParty(party)}
      className={`relative w-full h-[148px] rounded-2xl overflow-hidden border transition shadow-xs hover:border-wachy-accent-active/50 cursor-pointer ${
        themeMode === 'light'
          ? 'border-slate-200/80 bg-slate-900'
          : 'border-[#242438] bg-[#161626]'
      }`}
    >
      <img
        src={party.thumbnailUrl}
        alt={party.videoTitle}
        referrerPolicy="no-referrer"
        className="absolute inset-0 w-full h-full object-cover object-center transform hover:scale-105 transition-transform duration-300"
      />
      <div className="absolute inset-0 bg-gradient-to-t from-black/55 via-transparent to-black/40 pointer-events-none" />

      <div className="absolute inset-0 p-2.5 flex flex-col justify-between pointer-events-none">
        {/* TOP ROW */}
        <div className="flex items-center justify-between gap-2">
          <div className="max-w-[70%] px-2.5 py-0.5 rounded-md bg-black/30 backdrop-blur-xs text-white text-[11px] font-medium truncate pointer-events-auto border border-white/10 drop-shadow-sm">
            {party.videoTitle}
          </div>

          <button
            type="button"
            onClick={(e) => {
              e.stopPropagation();
              setSelectedPartyViewers(party);
            }}
            className="flex items-center space-x-1 text-[11px] font-semibold px-2 py-0.5 rounded-md bg-black/30 backdrop-blur-xs text-white border border-white/10 drop-shadow-sm pointer-events-auto hover:bg-black/45 transition cursor-pointer"
            title="View active room members"
          >
            <Users className="w-3 h-3 text-slate-200" />
            <span>{party.currentViewers}</span>
          </button>
        </div>

        {/* BOTTOM ROW */}
        <div className="flex items-end justify-between gap-2">
          <div className="min-w-0 flex-1 space-y-1.5 pointer-events-auto">
            <button
              type="button"
              onClick={(e) => {
                e.stopPropagation();
                onNavigateToProfile();
              }}
              className="relative shrink-0 group focus:outline-none cursor-pointer block"
              title={`View ${party.hostName}'s profile`}
            >
              {party.hostAvatar ? (
                <img
                  src={party.hostAvatar}
                  alt={party.hostName}
                  referrerPolicy="no-referrer"
                  className="w-[44px] h-[44px] rounded-full object-cover border-1.5 border-white/80 shadow-md group-hover:scale-105 transition-transform duration-200"
                />
              ) : (
                <div className="w-[44px] h-[44px] rounded-full bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/60 border-1.5 border-white/80 flex items-center justify-center shadow-md">
                  <span className="text-[17px] font-bold text-white">
                    {party.hostName.charAt(0).toUpperCase()}
                  </span>
                </div>
              )}
            </button>

            <div className="flex items-center space-x-1.5">
              <span
                className="inline-flex items-center justify-center p-1.5 rounded-lg bg-black/40 backdrop-blur-xs text-slate-100 border border-white/15"
                title={party.privacy}
              >
                {party.privacy === 'Public' ? (
                  <Globe className="w-[18px] h-[18px] opacity-90" />
                ) : (
                  <Lock className="w-[18px] h-[18px] opacity-90" />
                )}
              </span>

              <PlatformLogoBadge source={party.source} />
            </div>
          </div>

          <button
            type="button"
            onClick={(e) => {
              e.stopPropagation();
              navigator.clipboard?.writeText(party.roomCode);
              onShowToast(`Room code copied: ${party.roomCode}`);
            }}
            title="Tap to copy room code"
            className="pointer-events-auto inline-flex items-center space-x-1 px-2.5 py-1 rounded-lg bg-black/35 hover:bg-black/55 backdrop-blur-xs border border-white/20 text-white text-[10.5px] font-mono font-semibold drop-shadow-sm transition active:scale-95 cursor-pointer shrink-0"
          >
            <Copy className="w-3 h-3 text-slate-200" />
            <span>{party.roomCode}</span>
          </button>
        </div>
      </div>
    </div>
  );

  return (
    <div
      className={`flex-1 flex flex-col relative select-none h-full min-h-[100dvh] overflow-hidden ${
        themeMode === 'light' ? 'wachy-gradient-bg-light text-slate-900' : 'bg-[#0E0E12] text-white'
      }`}
    >
      {/* Ambient Background */}
      <div className="absolute inset-0 pointer-events-none overflow-hidden z-0">
        {themeMode === 'light' ? (
          <>
            <div className="absolute -top-[15%] -left-[15%] w-[85%] h-[60%] rounded-full bg-[#EFEAFF]/70 blur-3xl" />
            <div className="absolute top-[40%] -right-[15%] w-[80%] h-[55%] rounded-full bg-[#E2EAFF]/55 blur-3xl" />
            <div className="absolute -bottom-[10%] left-[10%] w-[75%] h-[45%] rounded-full bg-[#FFF0EA]/45 blur-3xl" />
          </>
        ) : (
          <>
            <div className="absolute -top-[15%] -left-[15%] w-[85%] h-[60%] rounded-full bg-[#231A42]/50 blur-3xl" />
            <div className="absolute top-[40%] -right-[15%] w-[80%] h-[55%] rounded-full bg-[#151B33]/45 blur-3xl" />
            <div className="absolute -bottom-[10%] left-[10%] w-[75%] h-[45%] rounded-full bg-[#22142E]/35 blur-3xl" />
          </>
        )}
      </div>

      {/* 1. TOP BAR */}
      <header
        className={`px-4 py-1.5 border-b flex items-center justify-between shrink-0 relative z-10 transition-colors ${
          themeMode === 'light'
            ? 'bg-white/45 backdrop-blur-md border-white/50 text-slate-900'
            : 'bg-[#12101A]/60 backdrop-blur-md border-white/10 text-white'
        }`}
      >
        <div className="flex items-center space-x-2">
          <button
            type="button"
            onClick={() => setIsDrawerOpen(true)}
            className={`w-9 h-9 rounded-xl flex items-center justify-center transition active:scale-95 cursor-pointer ${
              themeMode === 'light' ? 'hover:bg-slate-100 text-slate-700' : 'hover:bg-white/10 text-slate-200'
            }`}
            title="Main Menu"
            aria-label="Open Navigation Menu"
          >
            <Menu className="w-5 h-5" />
          </button>

          <WachyWordmark size="md" themeMode={themeMode} />
        </div>

        <div className="flex items-center space-x-1.5">
          <button
            type="button"
            onClick={onNavigateToSettings}
            className={`w-8 h-8 rounded-xl flex items-center justify-center transition active:scale-95 cursor-pointer ${
              themeMode === 'light' ? 'hover:bg-slate-100 text-slate-600' : 'hover:bg-white/10 text-slate-300'
            }`}
            title="Home Settings"
          >
            <Settings className="w-4 h-4" />
          </button>

          <button
            type="button"
            onClick={onNavigateToNotifications}
            className={`w-8 h-8 rounded-xl flex items-center justify-center relative transition active:scale-95 cursor-pointer ${
              themeMode === 'light' ? 'hover:bg-slate-100 text-slate-600' : 'hover:bg-white/10 text-slate-300'
            }`}
            title="Notifications"
          >
            <Bell className="w-4 h-4" />
            <span className="absolute top-1.5 right-1.5 w-2 h-2 rounded-full bg-[#FF4757] ring-2 ring-white dark:ring-[#151522]" />
          </button>

          <button
            type="button"
            onClick={onNavigateToProfile}
            className="w-8 h-8 rounded-full border-2 border-wachy-accent-active bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/15 flex items-center justify-center ml-0.5 active:scale-95 transition cursor-pointer overflow-hidden"
            title="My Profile"
          >
            <User className="w-4 h-4 text-wachy-accent-active" />
          </button>
        </div>
      </header>

      {/* 2. MAIN SCROLLABLE BODY */}
      <div
        ref={scrollContainerRef}
        onScroll={handleFeedScroll}
        onWheel={cancelProgrammaticOnUserScroll}
        onTouchStart={(e) => {
          if (stickyTabsRef.current?.contains(e.target as Node)) return;
          cancelProgrammaticOnUserScroll();
        }}
        onPointerDown={(e) => {
          if (stickyTabsRef.current?.contains(e.target as Node)) return;
          cancelProgrammaticOnUserScroll();
        }}
        className="flex-1 overflow-y-auto custom-scrollbar px-4 pt-2.5 pb-28 space-y-3.5"
      >
        {/* Search Bar + History Button */}
        <div className="flex items-center space-x-2">
          <div
            className={`flex-1 flex items-center px-3.5 h-11 rounded-[24px] transition-all ${
              themeMode === 'light'
                ? 'frosted-glass-light focus-within:bg-white/70 focus-within:border-wachy-accent-active text-slate-800'
                : 'frosted-glass-dark focus-within:bg-white/10 focus-within:border-wachy-accent-active text-white'
            }`}
          >
            <Search className="w-4 h-4 text-slate-500 shrink-0 mr-2" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => handleSearchChange(e.target.value)}
              placeholder="Search @username, room title, or code..."
              className="w-full bg-transparent text-[11.5px] sm:text-xs font-medium outline-none placeholder:text-slate-500"
            />
            {searchQuery && (
              <button
                type="button"
                onClick={() => handleSearchChange('')}
                className="text-slate-400 hover:text-white p-0.5 cursor-pointer"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            )}
          </div>

          <button
            type="button"
            onClick={handleHistoryClick}
            className={`h-11 px-3.5 rounded-[24px] flex items-center space-x-1.5 text-xs font-semibold shrink-0 transition active:scale-95 cursor-pointer ${
              themeMode === 'light'
                ? 'frosted-glass-light hover:bg-white/70 text-slate-800'
                : 'frosted-glass-dark hover:bg-white/10 text-slate-200'
            }`}
            title="Watched History"
          >
            <History className="w-4 h-4 text-wachy-accent-active" />
            <span>History</span>
          </button>
        </div>

        {/* Sticky Category Filters */}
        <div
          ref={stickyTabsRef}
          className={`sticky top-0 z-20 -mx-4 px-4 py-1.5 flex items-center space-x-2 overflow-x-auto no-scrollbar backdrop-blur-md transition-colors ${
            themeMode === 'light' ? 'bg-[#F6F5FB]/80' : 'bg-[#0E0E12]/80'
          }`}
        >
          {categories.map((cat) => {
            const isSelected = selectedCategory === cat.id;
            return (
              <button
                key={cat.id}
                type="button"
                onClick={() => handleCategoryClick(cat.id)}
                className={`px-4 py-2 rounded-[22px] text-xs font-semibold whitespace-nowrap transition active:scale-95 cursor-pointer ${
                  isSelected
                    ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent border border-wachy-accent-active shadow-sm shadow-wachy-accent-active/30'
                    : themeMode === 'light'
                    ? 'frosted-glass-light hover:bg-white/75 text-slate-700'
                    : 'frosted-glass-dark hover:bg-white/12 text-slate-300'
                }`}
              >
                {cat.label}
              </button>
            );
          })}
        </div>

        {/* Feed */}
        {!hasTrimmedSearch && !emptyCategoryFilter ? (
          <>
            {/* Pending Private Join Requests Banner */}
            {userPendingRequests.length > 0 && (
              <div className="space-y-1.5">
                {userPendingRequests.map((req) => (
                  <div
                    key={req.id}
                    className={`p-3 rounded-xl border flex items-center space-x-2.5 ${
                      themeMode === 'light'
                        ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10 border-wachy-accent-active/30 text-slate-900'
                        : 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/15 border-wachy-accent-active/35 text-white'
                    }`}
                  >
                    <Hourglass className="w-4 h-4 text-wachy-accent-active shrink-0" />
                    <div className="min-w-0 flex-1">
                      <div className="text-xs font-bold">
                        Pending Approval • Room {req.roomCode}
                      </div>
                      <div className="text-[10.5px] text-slate-400">
                        Waiting for owner or authorized admin approval
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            )}

            {feedSections.length === 0 ? (
              <div
                className={`rounded-2xl p-8 text-center border ${
                  themeMode === 'light' ? 'bg-white border-slate-200' : 'bg-[#151524] border-[#222238]'
                }`}
              >
                <Users className="w-10 h-10 mx-auto text-slate-400 mb-2 opacity-50" />
                <p className="text-xs font-bold text-slate-700 dark:text-slate-300">
                  No live parties in this category
                </p>
                <p className="text-[11px] text-slate-400 mt-1">
                  Be the first to host a party and invite your friends!
                </p>
                <button
                  type="button"
                  onClick={onNavigateToCreateRoom}
                  className="mt-4 px-4 py-2 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end hover:brightness-95 text-wachy-on-accent text-xs font-semibold shadow-md shadow-wachy-accent-active/30 transition active:scale-95 cursor-pointer"
                >
                  Create Room
                </button>
              </div>
            ) : (
              <div className="space-y-4">
                {feedSections.map((section) => (
                  <div
                    key={section.id}
                    ref={(el) => {
                      sectionRefs.current[section.id] = el;
                    }}
                    className="space-y-2.5"
                  >
                    <div className="flex items-center justify-between pt-1">
                      <div className="flex items-center space-x-2">
                        <span className="w-2 h-2 rounded-full bg-emerald-500" />
                        <h3 className="text-xs font-bold tracking-tight text-slate-800 dark:text-slate-100">
                          {section.title}
                        </h3>
                      </div>
                      <span className="text-[11px] font-medium text-slate-400">
                        {section.parties.length} Live
                      </span>
                    </div>

                    <div className="space-y-2.5">
                      {section.parties.map((party) => renderPartyCard(party, section.id))}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </>
        ) : (
          <>
            {/* Protected Private Room Code Match (hides private room details before approval) */}
            {hasTrimmedSearch && searchCodeLookup?.kind === 'requires_password' && (
              <div
                className={`p-3.5 rounded-2xl border flex items-center justify-between ${
                  themeMode === 'light'
                    ? 'bg-white border-wachy-accent-active/40 text-slate-900'
                    : 'bg-[#17172A] border-wachy-accent-active/40 text-white'
                }`}
              >
                <div className="flex items-center space-x-3">
                  <div className="w-9 h-9 rounded-full bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/15 text-wachy-accent-active flex items-center justify-center">
                    <Lock className="w-4 h-4" />
                  </div>
                  <div>
                    <div className="text-xs font-bold">
                      Private Room • {searchCodeLookup.roomCode}
                    </div>
                    <div className="text-[10.5px] text-slate-400">
                      Password & owner approval required
                    </div>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => openPasswordPromptForCode(searchCodeLookup.roomCode)}
                  className="px-3 py-1.5 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent text-xs font-bold cursor-pointer"
                >
                  Unlock
                </button>
              </div>
            )}

            {hasTrimmedSearch && searchCodeLookup?.kind === 'already_pending' && (
              <div
                className={`p-3 rounded-xl border flex items-center space-x-2.5 ${
                  themeMode === 'light'
                    ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10 border-wachy-accent-active/30'
                    : 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/15 border-wachy-accent-active/35'
                }`}
              >
                <Hourglass className="w-4 h-4 text-wachy-accent-active" />
                <div className="text-xs font-semibold">
                  Pending Approval • Room {searchCodeLookup.roomCode}
                </div>
              </div>
            )}

            {hasTrimmedSearch && searchCodeLookup?.kind === 'unavailable' && (
              <p className="text-xs text-slate-400 px-1">{searchCodeLookup.reason}</p>
            )}

            {(emptyCategoryFilter || filteredParties.length === 0) ? (
              !(
                hasTrimmedSearch &&
                (searchCodeLookup?.kind === 'requires_password' ||
                  searchCodeLookup?.kind === 'already_pending' ||
                  searchCodeLookup?.kind === 'unavailable')
              ) && (
                <div
                  className={`rounded-2xl p-8 text-center border ${
                    themeMode === 'light' ? 'bg-white border-slate-200' : 'bg-[#151524] border-[#222238]'
                  }`}
                >
                  {hasTrimmedSearch ? (
                    <Search className="w-10 h-10 mx-auto text-slate-400 mb-2 opacity-50" />
                  ) : (
                    <Users className="w-10 h-10 mx-auto text-slate-400 mb-2 opacity-50" />
                  )}
                  <p className="text-xs font-bold text-slate-700 dark:text-slate-300">
                    {hasTrimmedSearch
                      ? `No rooms or users found matching '${searchQuery}'`
                      : 'No live parties in this category'}
                  </p>
                  <p className="text-[11px] text-slate-400 mt-1">
                    {hasTrimmedSearch
                      ? 'Try searching for a different @username, room title, or party code.'
                      : 'Be the first to host a party and invite your friends!'}
                  </p>
                  {hasTrimmedSearch ? (
                    <button
                      type="button"
                      onClick={() => handleSearchChange('')}
                      className="mt-4 px-4 py-2 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end hover:brightness-95 text-wachy-on-accent text-xs font-semibold cursor-pointer"
                    >
                      Clear search
                    </button>
                  ) : (
                    <button
                      type="button"
                      onClick={onNavigateToCreateRoom}
                      className="mt-4 px-4 py-2 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end hover:brightness-95 text-wachy-on-accent text-xs font-semibold cursor-pointer"
                    >
                      Create Room
                    </button>
                  )}
                </div>
              )
            ) : (
              <div className="space-y-2.5">
                <div className="flex items-center justify-between pt-1">
                  <div className="flex items-center space-x-2">
                    <span className="w-2 h-2 rounded-full bg-emerald-500" />
                    <h3 className="text-xs font-bold tracking-tight text-slate-800 dark:text-slate-100">
                      {hasTrimmedSearch
                        ? 'Search Results'
                        : currentCategoryObj.id === 'All'
                        ? 'All Watch Parties'
                        : currentCategoryObj.label}
                    </h3>
                  </div>
                  <span className="text-[11px] font-medium text-slate-400">
                    {filteredParties.length} Live
                  </span>
                </div>
                {filteredParties.map((party) => renderPartyCard(party, 'filtered'))}
              </div>
            )}
          </>
        )}
      </div>

      {/* Double-Tap Exit Badge */}
      {showExitToast && (
        <div className="absolute bottom-24 left-1/2 -translate-x-1/2 z-50 pointer-events-none">
          <div className="px-4 py-2 rounded-full shadow-2xl flex items-center space-x-2 border text-xs font-semibold bg-[#181824]/95 text-white border-white/15">
            <span className="w-2 h-2 rounded-full bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end animate-pulse" />
            <span>Press back again to exit</span>
          </div>
        </div>
      )}

      {/* 3. BOTTOM NAVIGATION */}
      <WachyBottomNav
        currentRoute="home"
        themeMode={themeMode}
        onNavigate={handleBottomNavNavigate}
        onCreateParty={onNavigateToCreateRoom}
      />

      {/* 4. SLIDING HAMBURGER DRAWER */}
      {isDrawerOpen && (
        <div className="absolute inset-0 bg-black/70 backdrop-blur-xs z-50 flex">
          <div
            className={`w-64 h-full p-4 flex flex-col justify-between border-r shadow-2xl ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 text-slate-900'
                : 'bg-[#131324] border-[#222238] text-white'
            }`}
          >
            <div>
              <div className="flex items-center justify-between pb-4 border-b border-slate-200 dark:border-white/10 mb-4">
                <WachyWordmark size="md" themeMode={themeMode} />
                <button
                  type="button"
                  onClick={() => setIsDrawerOpen(false)}
                  className="w-7 h-7 rounded-full flex items-center justify-center text-slate-400 hover:text-white cursor-pointer"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>

              <div className="space-y-1">
                <button
                  type="button"
                  onClick={() => {
                    setIsDrawerOpen(false);
                    setIsCodeLookupOpen(true);
                    setCodeLookupInput('');
                    setCodeLookupError(null);
                  }}
                  className="w-full p-2.5 rounded-xl text-left hover:bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10 flex items-center space-x-2.5 text-xs font-semibold cursor-pointer"
                >
                  <KeyRound className="w-4 h-4 text-wachy-accent-active" />
                  <span>Enter Room Code</span>
                </button>

                <button
                  type="button"
                  onClick={() => {
                    setIsDrawerOpen(false);
                    onNavigateToProfile();
                  }}
                  className="w-full p-2.5 rounded-xl text-left hover:bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10 flex items-center space-x-2.5 text-xs font-semibold cursor-pointer"
                >
                  <User className="w-4 h-4 text-wachy-accent-active" />
                  <span>My Profile</span>
                </button>

                <button
                  type="button"
                  onClick={() => {
                    setIsDrawerOpen(false);
                    onNavigateToGlobalChat();
                  }}
                  className="w-full p-2.5 rounded-xl text-left hover:bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10 flex items-center space-x-2.5 text-xs font-semibold cursor-pointer"
                >
                  <MessageSquare className="w-4 h-4 text-wachy-accent-active" />
                  <span>Global Chat Lounge</span>
                </button>

                <button
                  type="button"
                  onClick={() => {
                    setIsDrawerOpen(false);
                    onNavigateToNotifications();
                  }}
                  className="w-full p-2.5 rounded-xl text-left hover:bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10 flex items-center space-x-2.5 text-xs font-semibold cursor-pointer"
                >
                  <Bell className="w-4 h-4 text-wachy-accent-active" />
                  <span>Notifications</span>
                </button>

                <button
                  type="button"
                  onClick={() => {
                    setIsDrawerOpen(false);
                    onNavigateToSettings();
                  }}
                  className="w-full p-2.5 rounded-xl text-left hover:bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10 flex items-center space-x-2.5 text-xs font-semibold cursor-pointer"
                >
                  <Settings className="w-4 h-4 text-wachy-accent-active" />
                  <span>Application Settings</span>
                </button>

                <button
                  type="button"
                  onClick={() => {
                    setIsDrawerOpen(false);
                    setIsPremiumModalOpen(true);
                  }}
                  className="w-full p-2.5 rounded-xl text-left hover:bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10 flex items-center space-x-2.5 text-xs font-semibold text-wachy-accent-active cursor-pointer"
                >
                  <Crown className="w-4 h-4" />
                  <span>Wachy Premium</span>
                </button>
              </div>
            </div>

            <div className="text-[10px] text-slate-500 text-center py-2">
              Wachy v1.0.0 (Build 42)
            </div>
          </div>
        </div>
      )}

      {/* PREMIUM MODAL */}
      {isPremiumModalOpen && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <div
            className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl text-center ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 text-slate-900'
                : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <div className="w-12 h-12 rounded-2xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/20 mx-auto mb-3 flex items-center justify-center text-wachy-accent-active">
              <Crown className="w-6 h-6" />
            </div>
            <h4 className="text-base font-bold mb-1">Wachy Premium</h4>
            <p className="text-xs text-slate-400 mb-4">
              Enjoy an ad-free watch party experience with high-fidelity audio sync and custom party badges.
            </p>
            <div className="space-y-2 mb-5 text-left text-xs">
              <div className="flex items-center space-x-2 text-slate-300">
                <CheckCircle className="w-4 h-4 text-wachy-accent-active" />
                <span>4K Ultra HD & Spatial Audio</span>
              </div>
              <div className="flex items-center space-x-2 text-slate-300">
                <CheckCircle className="w-4 h-4 text-wachy-accent-active" />
                <span>Priority Sub-second Room Sync</span>
              </div>
            </div>
            <button
              type="button"
              onClick={() => {
                setIsPremiumModalOpen(false);
                onShowToast('Premium subscriptions will be available in future release!');
              }}
              className="w-full h-11 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent text-xs font-bold cursor-pointer"
            >
              Get Premium (Preview)
            </button>
            <button
              type="button"
              onClick={() => setIsPremiumModalOpen(false)}
              className="w-full mt-2 h-9 text-xs text-slate-400 cursor-pointer"
            >
              Maybe Later
            </button>
          </div>
        </div>
      )}

      {/* JOIN ROOM CONFIRMATION MODAL (Handles both regular rooms & Invited Join Room / Decline) */}
      {confirmJoinParty && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <div
            className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl text-center ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 text-slate-900'
                : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <div className="w-12 h-12 rounded-2xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/20 mx-auto mb-3 flex items-center justify-center text-wachy-accent-active">
              {confirmJoinParty.roomType === 'HANGOUT' ? (
                <Headphones className="w-6 h-6" />
              ) : (
                <Tv className="w-6 h-6" />
              )}
            </div>

            <h4 className="text-base font-bold mb-1">
              {confirmJoinParty.invitationId
                ? 'Room Invitation'
                : confirmJoinParty.roomType === 'HANGOUT'
                ? 'Join Hangout Room?'
                : 'Join Watch Party?'}
            </h4>
            <p className="text-xs text-slate-400 mb-3">
              {confirmJoinParty.invitationId
                ? `${confirmJoinParty.hostName} invited you to "${confirmJoinParty.videoTitle}". Enter directly without password.`
                : `Do you want to join "${confirmJoinParty.videoTitle}" hosted by ${confirmJoinParty.hostName}?`}
            </p>

            <div
              className={`p-2.5 rounded-2xl mb-4 text-left border ${
                themeMode === 'light'
                  ? 'bg-slate-50 border-slate-200/80'
                  : 'bg-white/5 border-white/5'
              }`}
            >
              <div className="flex items-center justify-between text-[11px]">
                <span className="font-medium text-slate-500 dark:text-slate-400">
                  In Room ({confirmJoinParty.roomCode})
                </span>
                <span className="font-bold text-wachy-accent-active">
                  {confirmJoinParty.currentViewers} active
                </span>
              </div>
            </div>

            <div className="space-y-2">
              <button
                type="button"
                onClick={() => {
                  const target = confirmJoinParty;
                  setConfirmJoinParty(null);
                  onEnterRoom(target.id);
                }}
                className="w-full h-11 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end hover:brightness-95 text-wachy-on-accent text-xs font-bold cursor-pointer"
              >
                Join Room
              </button>
              {confirmJoinParty.invitationId ? (
                <button
                  type="button"
                  onClick={() => {
                    const invId = confirmJoinParty.invitationId!;
                    setConfirmJoinParty(null);
                    onDeclineInvitation(invId);
                  }}
                  className="w-full h-9 text-xs font-semibold text-rose-500 cursor-pointer"
                >
                  Decline
                </button>
              ) : (
                <button
                  type="button"
                  onClick={() => setConfirmJoinParty(null)}
                  className="w-full h-9 text-xs text-slate-400 cursor-pointer"
                >
                  Cancel
                </button>
              )}
            </div>
          </div>
        </div>
      )}

      {/* ROOM VIEWERS MODAL */}
      {selectedPartyViewers && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-end sm:items-center justify-center p-0 sm:p-4">
          <div
            className={`w-full max-w-xs rounded-t-3xl sm:rounded-3xl p-5 border shadow-2xl ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 text-slate-900'
                : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <div className="flex items-center justify-between pb-3 border-b border-slate-200 dark:border-white/10 mb-4">
              <div>
                <h4 className="text-sm font-bold flex items-center gap-1.5">
                  <Users className="w-4 h-4 text-wachy-accent-active" />
                  <span>Room Viewers ({selectedPartyViewers.currentViewers})</span>
                </h4>
                <p className="text-[11px] text-slate-400 truncate max-w-[200px]">
                  {selectedPartyViewers.videoTitle}
                </p>
              </div>
              <button
                type="button"
                onClick={() => setSelectedPartyViewers(null)}
                className="w-7 h-7 rounded-full flex items-center justify-center text-slate-400 hover:text-white cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="space-y-2 max-h-60 overflow-y-auto pr-1">
              {selectedPartyViewers.participants.map((p) => (
                <div
                  key={p.userId}
                  onClick={() => {
                    setSelectedPartyViewers(null);
                    onNavigateToProfile();
                  }}
                  className="flex items-center justify-between p-2 rounded-xl hover:bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10 transition cursor-pointer"
                >
                  <div className="flex items-center space-x-2.5">
                    {p.avatarUrl ? (
                      <img
                        src={p.avatarUrl}
                        alt={p.displayName}
                        referrerPolicy="no-referrer"
                        className="w-9 h-9 rounded-full object-cover border border-wachy-accent-active"
                      />
                    ) : (
                      <div className="w-9 h-9 rounded-full bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/40 flex items-center justify-center text-white font-bold text-xs">
                        {p.displayName.charAt(0).toUpperCase()}
                      </div>
                    )}
                    <div>
                      <div className="text-xs font-semibold">{p.displayName}</div>
                      <div className="text-[10px] text-slate-400">@{p.username}</div>
                    </div>
                  </div>
                  {p.isOwner ? (
                    <span className="px-2 py-0.5 rounded-md bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/20 text-wachy-accent-active text-[10px] font-bold">
                      Host
                    </span>
                  ) : (
                    <span className="w-2 h-2 rounded-full bg-emerald-500" />
                  )}
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* ENTER ROOM CODE MODAL */}
      {isCodeLookupOpen && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <div
            className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl space-y-3 ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 text-slate-900'
                : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <h4 className="text-sm font-bold">Enter Room Code</h4>
            <p className="text-xs text-slate-400">
              Enter a room code such as <span className="font-mono font-bold">W0014</span> to look up a public or private room.
            </p>
            <input
              type="text"
              value={codeLookupInput}
              onChange={(e) => {
                setCodeLookupInput(e.target.value.toUpperCase());
                setCodeLookupError(null);
              }}
              placeholder="e.g. W0014"
              className={`w-full h-10 px-3 rounded-xl border text-xs font-mono uppercase outline-none ${
                themeMode === 'light'
                  ? 'bg-slate-50 border-slate-200'
                  : 'bg-[#1E1E34] border-[#2E2E4E]'
              }`}
            />
            {codeLookupError && <p className="text-[11px] text-rose-500">{codeLookupError}</p>}
            <div className="flex space-x-2">
              <button
                type="button"
                onClick={() => setIsCodeLookupOpen(false)}
                className="flex-1 h-10 rounded-xl text-xs font-semibold text-slate-400 cursor-pointer"
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={!codeLookupInput.trim()}
                onClick={handleCodeLookupSubmit}
                className="flex-1 h-10 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent text-xs font-bold cursor-pointer disabled:opacity-50"
              >
                Continue
              </button>
            </div>
          </div>
        </div>
      )}

      {/* PRIVATE ROOM NUMERIC PASSWORD MODAL */}
      {privatePasswordTargetCode && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <div
            className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl space-y-3 ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 text-slate-900'
                : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <div className="flex items-center space-x-2">
              <Lock className="w-4 h-4 text-wachy-accent-active" />
              <h4 className="text-sm font-bold">Private Room {privatePasswordTargetCode}</h4>
            </div>
            <p className="text-xs text-slate-400">
              Enter the numeric password to submit a join request. Entering does not auto-join until approved.
            </p>
            <div
              className={`flex items-center px-3 h-10 rounded-xl border ${
                privatePasswordError
                  ? 'border-rose-500'
                  : themeMode === 'light'
                  ? 'bg-slate-50 border-slate-200'
                  : 'bg-[#1E1E34] border-[#2E2E4E]'
              }`}
            >
              <input
                type={privatePasswordVisible ? 'text' : 'password'}
                inputMode="numeric"
                pattern="[0-9]*"
                value={privatePasswordInput}
                onChange={(e) => {
                  setPrivatePasswordInput(e.target.value.replace(/\D/g, '').slice(0, 8));
                  setPrivatePasswordError(null);
                }}
                placeholder="Numeric password"
                className="w-full bg-transparent text-xs font-mono outline-none"
              />
              <button
                type="button"
                onClick={() => setPrivatePasswordVisible((v) => !v)}
                className="p-1 text-slate-400 cursor-pointer"
              >
                {privatePasswordVisible ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
              </button>
            </div>
            {privatePasswordError && (
              <p className="text-[11px] text-rose-500">{privatePasswordError}</p>
            )}
            <div className="flex space-x-2">
              <button
                type="button"
                onClick={() => setPrivatePasswordTargetCode(null)}
                className="flex-1 h-10 rounded-xl text-xs font-semibold text-slate-400 cursor-pointer"
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={!privatePasswordInput}
                onClick={handlePasswordSubmit}
                className="flex-1 h-10 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent text-xs font-bold cursor-pointer disabled:opacity-50"
              >
                Request Join
              </button>
            </div>
          </div>
        </div>
      )}

      {/* PENDING APPROVAL MODAL */}
      {pendingApprovalModalCode && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <div
            className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl text-center space-y-3 ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 text-slate-900'
                : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <div className="w-11 h-11 rounded-full bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/15 text-wachy-accent-active mx-auto flex items-center justify-center">
              <Hourglass className="w-5 h-5" />
            </div>
            <h4 className="text-sm font-bold">Pending Approval</h4>
            <p className="text-xs text-slate-400 leading-relaxed">
              Your join request for private room{' '}
              <span className="font-mono font-bold text-white">{pendingApprovalModalCode}</span>{' '}
              was submitted. You can enter once the room owner or an authorized admin approves your request.
            </p>
            <button
              type="button"
              onClick={() => setPendingApprovalModalCode(null)}
              className="w-full h-10 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent text-xs font-bold cursor-pointer"
            >
              OK
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
