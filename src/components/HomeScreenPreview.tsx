import React, { useState, useEffect, useRef, useCallback, useMemo } from 'react';
import {
  Menu,
  Settings,
  Bell,
  Search,
  X,
  Plus,
  Users,
  History,
  Sparkles,
  User,
  Radio,
  Clock,
  MessageCircle,
  MessageSquare,
  Crown,
  CheckCircle,
  Globe,
  Lock,
  Tv,
  Copy,
  Mic,
  MicOff
} from 'lucide-react';
import { PermissionType } from './PermissionDialogPreview';
import { WachyBottomNav, MainNavRoute } from './WachyBottomNav';
import { WachyWordmark } from './WachyWordmark';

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
  privacy: 'Public' | 'Friends Only' | 'Private';
  duration: string;
  currentViewers: number;
  maxViewers: number;
  isLive: boolean;
  isPrivate: boolean;
  tags: string[];
  participantAvatars: string[];
}

interface HomeScreenPreviewProps {
  themeMode: 'dark' | 'light';
  onNavigateToGlobalChat: () => void;
  onNavigateToNotifications: () => void;
  onNavigateToSettings: () => void;
  onNavigateToProfile: () => void;
  onNavigateToHistory?: () => void;
  onNavigateToChat?: () => void;
  onNavigateToRecents?: () => void;
  onNavigateToRoute?: (route: MainNavRoute) => void;
  onRequestPermission: (type: PermissionType) => void;
  grantedPermissions: Set<PermissionType>;
  onShowToast: (msg: string) => void;
}

function PlatformLogoBadge({ source }: { source: string }) {
  const s = source.toLowerCase();

  if (s.includes('youtube')) {
    return (
      <span className="inline-flex items-center justify-center p-1 rounded-lg bg-black/40 backdrop-blur-xs border border-white/15 drop-shadow-xs" title="YouTube">
        <svg className="w-[22px] h-[22px]" viewBox="0 0 24 24" fill="none">
          <rect width="24" height="24" rx="6" fill="#FF0000"/>
          <path d="M10 8L16 12L10 16V8Z" fill="white"/>
        </svg>
      </span>
    );
  }

  if (s.includes('netflix')) {
    return (
      <span className="inline-flex items-center justify-center p-1 rounded-lg bg-black/40 backdrop-blur-xs border border-white/15 drop-shadow-xs" title="Netflix">
        <svg className="w-[22px] h-[22px]" viewBox="0 0 24 24" fill="none">
          <rect width="24" height="24" rx="6" fill="#141414"/>
          <path d="M7 4H9.6L14.4 17.2V4H17V20H14.4L9.6 6.8V20H7V4Z" fill="#E50914"/>
          <path d="M14.4 4H17V20H14.4V4Z" fill="#B81D24"/>
        </svg>
      </span>
    );
  }

  if (s.includes('prime') || s.includes('amazon')) {
    return (
      <span className="inline-flex items-center justify-center p-1 rounded-lg bg-black/40 backdrop-blur-xs border border-white/15 drop-shadow-xs" title="Prime Video">
        <svg className="w-[22px] h-[22px]" viewBox="0 0 24 24" fill="none">
          <rect width="24" height="24" rx="6" fill="#00A8E1"/>
          <path d="M6 15C9.5 17.5 14.5 17.5 18 15" stroke="white" strokeWidth="2" strokeLinecap="round"/>
          <path d="M15.5 14.5L18.5 15.5L17.5 12.5" stroke="white" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round"/>
          <path d="M7 7.5H10.5C11.8 7.5 12.5 8.2 12.5 9.3C12.5 10.5 11.7 11.2 10.3 11.2H8.8V13.5H7V7.5ZM8.8 8.9V9.9H10.3C10.9 8.9 11.2 8.6 11.2 8.3C11.2 8 10.9 7.9 10.3 7.9H8.8Z" fill="white"/>
        </svg>
      </span>
    );
  }

  if (s.includes('disney')) {
    return (
      <span className="inline-flex items-center justify-center p-1 rounded-lg bg-black/40 backdrop-blur-xs border border-white/15 drop-shadow-xs" title="Disney+">
        <svg className="w-[22px] h-[22px]" viewBox="0 0 24 24" fill="none">
          <rect width="24" height="24" rx="6" fill="#113CCF"/>
          <path d="M6 6.5H10.5C13.5 6.5 15 8 15 11C15 14 13.5 15.5 10.5 15.5H6V6.5ZM9 8.8V13.2H10.5C12 13.2 12.8 12.5 12.8 11C12.8 9.5 12 8.8 10.5 8.8H9Z" fill="white"/>
          <path d="M16 9.5V11.5H19V9.5H16ZM17.5 8V13H19V8H17.5Z" fill="#00D2FF"/>
        </svg>
      </span>
    );
  }

  if (s.includes('twitch')) {
    return (
      <span className="inline-flex items-center justify-center p-1 rounded-lg bg-black/40 backdrop-blur-xs border border-white/15 drop-shadow-xs" title="Twitch">
        <svg className="w-[22px] h-[22px]" viewBox="0 0 24 24" fill="none">
          <rect width="24" height="24" rx="6" fill="#9146FF"/>
          <path d="M5 4L4 7V17H8V20L11 17H14L19 12V4H5ZM17 11L15 13H12L10 15V13H7V6H17V11Z" fill="white"/>
          <path d="M14 8H15.5V11H14V8ZM10.5 8H12V11H10.5V8Z" fill="#9146FF"/>
        </svg>
      </span>
    );
  }

  // Fallback icon for custom or unrecognized video URLs
  return (
    <span className="inline-flex items-center justify-center p-1 rounded-lg bg-black/40 backdrop-blur-xs border border-white/15 drop-shadow-xs" title={source}>
      <svg className="w-[22px] h-[22px]" viewBox="0 0 24 24" fill="none">
        <rect width="24" height="24" rx="6" fill="#6C5CE7"/>
        <path d="M10 8L16 12L10 16V8Z" fill="white"/>
      </svg>
    </span>
  );
}

export const HomeScreenPreview: React.FC<HomeScreenPreviewProps> = ({
  themeMode,
  onNavigateToGlobalChat,
  onNavigateToNotifications,
  onNavigateToSettings,
  onNavigateToProfile,
  onNavigateToHistory,
  onNavigateToChat,
  onNavigateToRecents,
  onNavigateToRoute,
  onRequestPermission,
  grantedPermissions,
  onShowToast
}) => {
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedCategory, setSelectedCategory] = useState<'Invited' | 'Friends' | 'Trending' | 'All'>('Invited');
  const [emptyCategoryFilter, setEmptyCategoryFilter] = useState<'Invited' | 'Friends' | 'Trending' | 'All' | null>(null);
  const [isDrawerOpen, setIsDrawerOpen] = useState(false);
  const [isPremiumModalOpen, setIsPremiumModalOpen] = useState(false);
  const [isCreatePartyModalOpen, setIsCreatePartyModalOpen] = useState(false);
  const [newPartyTitle, setNewPartyTitle] = useState('');
  const [isFriendsOnlyParty, setIsFriendsOnlyParty] = useState(false);
  const [confirmJoinParty, setConfirmJoinParty] = useState<WatchPartyData | null>(null);
  const [selectedPartyViewers, setSelectedPartyViewers] = useState<WatchPartyData | null>(null);
  const [activeRoomParty, setActiveRoomParty] = useState<WatchPartyData | null>(null);
  const [isMicMuted, setIsMicMuted] = useState(true);
  const [pendingUnmute, setPendingUnmute] = useState(false);
  const [showExitToast, setShowExitToast] = useState(false);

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

  // Keyboard / Back-Gesture Exit Confirmation Handling for Root Home Screen
  useEffect(() => {
    let timer: ReturnType<typeof setTimeout>;
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        // Priority 1: Close active overlays / search first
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
        if (isCreatePartyModalOpen) {
          setIsCreatePartyModalOpen(false);
          return;
        }
        if (searchQuery) {
          handleSearchChange('');
          return;
        }

        // Priority 2: At clean root Home screen - require double back/ESC within 2s to exit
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
  }, [confirmJoinParty, isDrawerOpen, isPremiumModalOpen, isCreatePartyModalOpen, searchQuery, showExitToast, onShowToast]);

  // Strictly 4 categories with specific dynamic heading descriptions
  const categories: Array<{ id: 'Invited' | 'Friends' | 'Trending' | 'All'; label: string; description: string }> = [
    { id: 'Invited', label: 'Invited', description: "Parties you've been invited to" },
    { id: 'Friends', label: 'Friends', description: 'Parties your friends are watching' },
    { id: 'Trending', label: 'Trending', description: 'Trending watch parties' },
    { id: 'All', label: 'All', description: 'All watch parties' }
  ];

  const watchParties: WatchPartyData[] = [
    {
      id: 'party-1',
      roomCode: '849201',
      title: 'Interstellar 4K IMAX Party',
      hostName: 'Aryan Sharma',
      hostUsername: 'aryan_cine',
      hostAvatar: 'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=120&auto=format&fit=crop&q=80',
      thumbnailUrl: 'https://images.unsplash.com/photo-1534447677768-be436bb09401?w=600&auto=format&fit=crop&q=80',
      category: 'Movies',
      videoTitle: 'Interstellar (2014) • 4K HDR',
      source: 'YouTube',
      privacy: 'Public',
      duration: '01:24:18 / 02:49:00',
      currentViewers: 13,
      maxViewers: 50,
      isLive: true,
      isPrivate: false,
      tags: ['Public', '4K HDR', 'Sci-Fi'],
      participantAvatars: [
        'https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=80&auto=format&fit=crop&q=60',
        'https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?w=80&auto=format&fit=crop&q=60',
        'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=80&auto=format&fit=crop&q=60',
        'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=80&auto=format&fit=crop&q=60'
      ]
    },
    {
      id: 'party-2',
      roomCode: '592810',
      title: 'Cyberpunk Edgerunners Ep 1-4',
      hostName: 'Sophia Lin',
      hostUsername: 'sophia_l',
      hostAvatar: 'https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=120&auto=format&fit=crop&q=80',
      thumbnailUrl: 'https://images.unsplash.com/photo-1578632767115-351597cf2477?w=600&auto=format&fit=crop&q=80',
      category: 'Anime',
      videoTitle: 'Cyberpunk: Edgerunners • Episode 4',
      source: 'Netflix',
      privacy: 'Friends Only',
      duration: '18:42 / 24:15',
      currentViewers: 18,
      maxViewers: 30,
      isLive: true,
      isPrivate: false,
      tags: ['Friends', 'Anime', 'Sub'],
      participantAvatars: [
        'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=80&auto=format&fit=crop&q=60',
        'https://images.unsplash.com/photo-1517841905240-472988babdf9?w=80&auto=format&fit=crop&q=60',
        'https://images.unsplash.com/photo-1539571696357-5a69c17a67c6?w=80&auto=format&fit=crop&q=60'
      ]
    },
    {
      id: 'party-3',
      roomCode: '310492',
      title: 'Premier League: Arsenal vs City',
      hostName: 'Marcus Cole',
      hostUsername: 'marcus_c',
      hostAvatar: 'https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?w=120&auto=format&fit=crop&q=80',
      thumbnailUrl: 'https://images.unsplash.com/photo-1508098682722-e99c43a406b2?w=600&auto=format&fit=crop&q=80',
      category: 'Sports',
      videoTitle: 'Premier League Matchday 28 Live',
      source: 'Web',
      privacy: 'Public',
      duration: '72:10 Live',
      currentViewers: 42,
      maxViewers: 100,
      isLive: true,
      isPrivate: false,
      tags: ['Trending', 'Sports', 'Live'],
      participantAvatars: [
        'https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=80&auto=format&fit=crop&q=60',
        'https://images.unsplash.com/photo-1522075469751-3a6694fb2f61?w=80&auto=format&fit=crop&q=60',
        'https://images.unsplash.com/photo-1492562080023-ab3db95bfbce?w=80&auto=format&fit=crop&q=60',
        'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=80&auto=format&fit=crop&q=60'
      ]
    },
    {
      id: 'party-4',
      roomCode: '772910',
      title: 'Lo-Fi Chill & Code Late Night',
      hostName: 'Elena Rostova',
      hostUsername: 'elena_r',
      hostAvatar: 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=120&auto=format&fit=crop&q=80',
      thumbnailUrl: 'https://images.unsplash.com/photo-1518709268805-4e9042af9f23?w=600&auto=format&fit=crop&q=80',
      category: 'Music',
      videoTitle: 'Lofi Girl - beats to relax/study to',
      source: 'YouTube',
      privacy: 'Private',
      duration: '24/7 Live Stream',
      currentViewers: 5,
      maxViewers: 25,
      isLive: true,
      isPrivate: true,
      tags: ['Invited', 'Music', 'Chill'],
      participantAvatars: [
        'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=80&auto=format&fit=crop&q=60',
        'https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=80&auto=format&fit=crop&q=60'
      ]
    },
    {
      id: 'party-5',
      roomCode: '901234',
      title: 'Spider-Man: Spider-Verse Watch Along',
      hostName: 'David Kim',
      hostUsername: 'david_k',
      hostAvatar: 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=120&auto=format&fit=crop&q=80',
      thumbnailUrl: 'https://images.unsplash.com/photo-1635805737707-575885ab0820?w=600&auto=format&fit=crop&q=80',
      category: 'Movies',
      videoTitle: 'Across the Spider-Verse • 4K',
      source: 'Netflix',
      privacy: 'Friends Only',
      duration: '48:30 / 02:20:00',
      currentViewers: 31,
      maxViewers: 60,
      isLive: true,
      isPrivate: false,
      tags: ['Friends', 'Movies', 'Animation'],
      participantAvatars: [
        'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=80&auto=format&fit=crop&q=60',
        'https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?w=80&auto=format&fit=crop&q=60',
        'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=80&auto=format&fit=crop&q=60'
      ]
    }
  ];

  // Filtering by search query (dynamic multi-entity) and category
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
      const cleanCodeQuery = q.replace(/^wachy-?/i, '').trim();

      const hostNameLower = party.hostName.toLowerCase();
      const hostUserLower = (party.hostUsername || '').toLowerCase();
      const titleLower = party.title.toLowerCase();
      const videoTitleLower = party.videoTitle.toLowerCase();
      const categoryLower = party.category.toLowerCase();
      const sourceLower = party.source.toLowerCase();
      const roomCodeLower = party.roomCode.toLowerCase();
      const fullCodeLower = `wachy-${roomCodeLower}`;

      return (
        hostNameLower.includes(q) ||
        hostUserLower.includes(q) ||
        titleLower.includes(q) ||
        videoTitleLower.includes(q) ||
        categoryLower.includes(q) ||
        sourceLower.includes(q) ||
        roomCodeLower.includes(q) ||
        (cleanCodeQuery.length > 0 && roomCodeLower.includes(cleanCodeQuery)) ||
        fullCodeLower.includes(q)
      );
    },
    [searchQuery]
  );

  const searchMatchedParties = useMemo(
    () => watchParties.filter(matchesSearch),
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [matchesSearch]
  );

  const invitedParties = useMemo(
    () => searchMatchedParties.filter((party) => party.tags.includes('Invited') || party.isPrivate),
    [searchMatchedParties]
  );

  const friendsParties = useMemo(
    () => searchMatchedParties.filter((party) => party.tags.includes('Friends')),
    [searchMatchedParties]
  );

  const trendingParties = useMemo(
    () => searchMatchedParties.filter((party) => party.currentViewers >= 20),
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
      { id: 'All', title: 'All Watch Parties', parties: searchMatchedParties }
    ];
    return allSections.filter((section) => section.parties.length > 0);
  }, [invitedParties, friendsParties, trendingParties, searchMatchedParties]);

  const filteredParties = useMemo(() => {
    return searchMatchedParties.filter((party) => {
      if (selectedCategory === 'All') return true;
      if (selectedCategory === 'Invited') return party.tags.includes('Invited') || party.isPrivate;
      if (selectedCategory === 'Friends') return party.tags.includes('Friends');
      if (selectedCategory === 'Trending') return party.currentViewers >= 20;
      return true;
    });
  }, [searchMatchedParties, selectedCategory]);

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
        const desiredTop = container.scrollTop + (targetRect.top - containerRect.top) - stickyHeight - 6;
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

  // Sync initial active category and resync when clearing search
  useEffect(() => {
    if (hasTrimmedSearch || emptyCategoryFilter || programmaticTargetRef.current !== null) return;
    if (!lastScrollWasManualRef.current) return;
    const frameId = requestAnimationFrame(() => {
      const visibleCat = computeVisibleCategory();
      setSelectedCategory((prev) => (prev === visibleCat ? prev : visibleCat));
    });
    return () => cancelAnimationFrame(frameId);
  }, [hasTrimmedSearch, emptyCategoryFilter, computeVisibleCategory]);

  // Clean up any pending animation frames or timers on unmount
  useEffect(() => {
    return () => {
      if (rafIdRef.current !== null) cancelAnimationFrame(rafIdRef.current);
      if (programmaticSafetyTimerRef.current) clearTimeout(programmaticSafetyTimerRef.current);
      if (scrollSettleTimerRef.current) clearTimeout(scrollSettleTimerRef.current);
    };
  }, []);

  const handleJoinParty = (party: WatchPartyData) => {
    // Silent Join: Mic is MUTED by default upon room entry.
    // Do NOT trigger system microphone permission dialog on room entry.
    setIsMicMuted(true);
    setActiveRoomParty(party);
    onShowToast(`Joined "${party.title}" hosted by ${party.hostName}!`);
  };

  const handleToggleMic = () => {
    if (isMicMuted) {
      if (!grantedPermissions.has('microphone')) {
        setPendingUnmute(true);
        onRequestPermission('microphone');
        return;
      }
      setIsMicMuted(false);
      onShowToast('Microphone unmuted - Voice active');
    } else {
      setIsMicMuted(true);
      onShowToast('Microphone muted');
    }
  };

  useEffect(() => {
    if (pendingUnmute) {
      if (grantedPermissions.has('microphone')) {
        setIsMicMuted(false);
        onShowToast('Microphone unmuted - Voice active');
      } else {
        setIsMicMuted(true);
        onShowToast('Microphone permission is required to speak in party rooms.');
      }
      setPendingUnmute(false);
    }
  }, [grantedPermissions, pendingUnmute, onShowToast]);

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
      else if (route === 'recents' && onNavigateToRecents) onNavigateToRecents();
      else if (route === 'home') { /* already here */ }
    }
  };

  const currentCategoryObj = categories.find((c) => c.id === selectedCategory) || categories[3];

  return (
    <div
      className={`flex-1 flex flex-col relative select-none h-full min-h-[100dvh] overflow-hidden ${
        themeMode === 'light' ? 'wachy-gradient-bg-light text-slate-900' : 'bg-[#0E0E12] text-white'
      }`}
    >
      {/* Moving Ambient Atmospheric Background */}
      <div className="absolute inset-0 pointer-events-none overflow-hidden z-0">
        {themeMode === 'light' ? (
          <>
            {/* Light Mode Soft Lavender Glow */}
            <div className="absolute -top-[15%] -left-[15%] w-[85%] h-[60%] rounded-full bg-[#EFEAFF]/70 blur-3xl" />
            {/* Light Mode Subtle Pastel Blue */}
            <div className="absolute top-[40%] -right-[15%] w-[80%] h-[55%] rounded-full bg-[#E2EAFF]/55 blur-3xl" />
            {/* Light Mode Soft Warm Peach */}
            <div className="absolute -bottom-[10%] left-[10%] w-[75%] h-[45%] rounded-full bg-[#FFF0EA]/45 blur-3xl" />
          </>
        ) : (
          <>
            {/* Dark Mode Subtle Violet Glow */}
            <div className="absolute -top-[15%] -left-[15%] w-[85%] h-[60%] rounded-full bg-[#231A42]/50 blur-3xl" />
            {/* Dark Mode Deep Sapphire Glow */}
            <div className="absolute top-[40%] -right-[15%] w-[80%] h-[55%] rounded-full bg-[#151B33]/45 blur-3xl" />
            {/* Dark Mode Warm Plum Glow */}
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
        {/* LEFT: Hamburger Drawer Trigger + "WACHY" Bold Brand Wordmark */}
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

        {/* RIGHT: 1. Home Settings (⚙️), 2. Notifications (🔔), 3. User Avatar */}
        <div className="flex items-center space-x-1.5">
          {/* 1. Home Settings Icon */}
          <button
            type="button"
            onClick={onNavigateToSettings}
            className={`w-8 h-8 rounded-xl flex items-center justify-center transition active:scale-95 cursor-pointer ${
              themeMode === 'light' ? 'hover:bg-slate-100 text-slate-600' : 'hover:bg-white/10 text-slate-300'
            }`}
            title="Home Settings"
            aria-label="Home Settings"
          >
            <Settings className="w-4 h-4" />
          </button>

          {/* 2. Global Notifications Bell */}
          <button
            type="button"
            onClick={onNavigateToNotifications}
            className={`w-8 h-8 rounded-xl flex items-center justify-center relative transition active:scale-95 cursor-pointer ${
              themeMode === 'light' ? 'hover:bg-slate-100 text-slate-600' : 'hover:bg-white/10 text-slate-300'
            }`}
            title="Notifications"
            aria-label="Notifications"
          >
            <Bell className="w-4 h-4" />
            <span className="absolute top-1.5 right-1.5 w-2 h-2 rounded-full bg-[#FF4757] ring-2 ring-white dark:ring-[#151522]" />
          </button>

          {/* 3. User Profile Avatar */}
          <button
            type="button"
            onClick={onNavigateToProfile}
            className="w-8 h-8 rounded-full border-2 border-[#6C5CE7] bg-[#6C5CE7]/15 flex items-center justify-center ml-0.5 active:scale-95 transition cursor-pointer overflow-hidden"
            title="My Profile"
            aria-label="My Profile"
          >
            <User className="w-4 h-4 text-[#6C5CE7]" />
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
        {/* Search Bar + Dedicated History Button Row */}
        <div className="flex items-center space-x-2">
          {/* Search Bar */}
          <div
            className={`flex-1 flex items-center px-3.5 h-11 rounded-[24px] transition-all ${
              themeMode === 'light'
                ? 'frosted-glass-light focus-within:bg-white/70 focus-within:border-[#6C5CE7] text-slate-800'
                : 'frosted-glass-dark focus-within:bg-white/10 focus-within:border-[#6C5CE7] text-white'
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
                className="text-slate-400 hover:text-white p-0.5"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            )}
          </div>

          {/* Dedicated History Button beside Search */}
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
            <History className="w-4 h-4 text-[#6C5CE7]" />
            <span>History</span>
          </button>
        </div>

        {/* Category Filters: Strictly Invited | Friends | Trending | All (Sticky on scroll) */}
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
                    ? 'bg-[#6C5CE7] text-white border border-[#6C5CE7] shadow-sm shadow-[#6C5CE7]/30'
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

        {/* Watch Parties Feed (Sectioned by category when browsing, filtered when searching/empty-category) */}
        {!hasTrimmedSearch && !emptyCategoryFilter ? (
          feedSections.length === 0 ? (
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
                onClick={() => setIsCreatePartyModalOpen(true)}
                className="mt-4 px-4 py-2 rounded-xl bg-[#6C5CE7] hover:bg-[#5849DF] text-white text-xs font-semibold shadow-md shadow-[#6C5CE7]/30 transition active:scale-95 cursor-pointer"
              >
                Start Watch Party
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
                    {section.parties.map((party) => (
                      <div
                        key={`${section.id}-${party.id}`}
                        onClick={() => setConfirmJoinParty(party)}
                        className={`relative w-full h-[148px] rounded-2xl overflow-hidden border transition shadow-xs hover:border-[#6C5CE7]/50 cursor-pointer ${
                          themeMode === 'light'
                            ? 'border-slate-200/80 bg-slate-900'
                            : 'border-[#242438] bg-[#161626]'
                        }`}
                      >
                        {/* 1. Full-bleed Video Thumbnail (visual background of the ENTIRE card) */}
                        <img
                          src={party.thumbnailUrl}
                          alt={party.videoTitle}
                          referrerPolicy="no-referrer"
                          className="absolute inset-0 w-full h-full object-cover object-center transform hover:scale-105 transition-transform duration-300"
                        />

                        {/* 2. Soft, ultra-subtle Gradient Scrim for gentle legibility without hiding thumbnail */}
                        <div className="absolute inset-0 bg-gradient-to-t from-black/50 via-transparent to-black/40 pointer-events-none" />

                        {/* 3. Overlaid Content Container */}
                        <div className="absolute inset-0 p-2.5 flex flex-col justify-between pointer-events-none">
                          {/* TOP ROW: Video Title (Left) & Current Viewer Count (Right) */}
                          <div className="flex items-center justify-between gap-2">
                            {/* Top-Left: Video Title with subtle translucent glass backing */}
                            <div className="max-w-[70%] px-2.5 py-0.5 rounded-md bg-black/30 backdrop-blur-xs text-white text-[11px] font-medium truncate pointer-events-auto border border-white/10 drop-shadow-sm">
                              {party.videoTitle}
                            </div>

                            {/* Top-Right: Current Viewer Count (👥 count only) - Opens Room Viewers List */}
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

                          {/* BOTTOM ROW: Host Info, Privacy, Source, & Room Code */}
                          <div className="flex items-end justify-between gap-2">
                            {/* Bottom-Left: Host Avatar, Privacy & Generic Source */}
                            <div className="min-w-0 flex-1 space-y-1.5 pointer-events-auto">
                              {/* Host Profile Picture (Interactive Touch Target -> Navigates to Host Profile) */}
                              <button
                                type="button"
                                onClick={(e) => {
                                  e.stopPropagation();
                                  onNavigateToProfile();
                                }}
                                className="relative shrink-0 group focus:outline-none cursor-pointer block"
                                title={`View ${party.hostName}'s profile`}
                                aria-label={`View ${party.hostName}'s profile`}
                              >
                                {party.hostAvatar ? (
                                  <img
                                    src={party.hostAvatar}
                                    alt={party.hostName}
                                    referrerPolicy="no-referrer"
                                    className="w-[44px] h-[44px] rounded-full object-cover border-1.5 border-white/80 shadow-md group-hover:scale-105 group-active:scale-95 transition-transform duration-200"
                                  />
                                ) : (
                                  <div className="w-[44px] h-[44px] rounded-full bg-[#6C5CE7]/60 border-1.5 border-white/80 flex items-center justify-center shadow-md group-hover:scale-105 group-active:scale-95 transition-transform duration-200">
                                    <span className="text-[17px] font-bold text-white">
                                      {party.hostName.charAt(0).toUpperCase()}
                                    </span>
                                  </div>
                                )}
                              </button>

                              {/* Chips: Privacy & Source */}
                              <div className="flex items-center space-x-1.5">
                                {/* Privacy Chip (Icon-Only Badge) */}
                                <span className="inline-flex items-center justify-center p-1.5 rounded-lg bg-black/40 backdrop-blur-xs text-slate-100 border border-white/15 drop-shadow-xs" title={party.privacy}>
                                  {party.privacy === 'Public' && <Globe className="w-[19px] h-[19px] opacity-90" />}
                                  {party.privacy === 'Friends Only' && <Users className="w-[19px] h-[19px] opacity-90" />}
                                  {party.privacy === 'Private' && <Lock className="w-[19px] h-[19px] opacity-90" />}
                                </span>

                                {/* Official Colored Platform Logo Badge (Icon-Only) */}
                                <PlatformLogoBadge source={party.source} />
                              </div>
                            </div>

                            {/* Bottom-Right: Room Code (Copy on Tap instead of Join Button) */}
                            <button
                              type="button"
                              onClick={(e) => {
                                e.stopPropagation();
                                navigator.clipboard?.writeText(`WACHY-${party.roomCode}`);
                                onShowToast(`Room code copied: WACHY-${party.roomCode}`);
                              }}
                              title="Tap to copy room code"
                              className="pointer-events-auto inline-flex items-center space-x-1 px-2.5 py-1 rounded-lg bg-black/35 hover:bg-black/55 backdrop-blur-xs border border-white/20 text-white text-[10.5px] font-mono font-semibold drop-shadow-sm transition active:scale-95 cursor-pointer shrink-0"
                            >
                              <Copy className="w-3 h-3 text-slate-200" />
                              <span>WACHY-{party.roomCode}</span>
                            </button>
                          </div>
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              ))}
            </div>
          )
        ) : (
          <>
            {/* Dynamic Category Section Heading (Search or Empty Category) */}
            <div className="flex items-center justify-between pt-1">
              <div className="flex items-center space-x-2">
                <span className="w-2 h-2 rounded-full bg-emerald-500" />
                <h3 className="text-xs font-bold tracking-tight text-slate-800 dark:text-slate-100">
                  {hasTrimmedSearch ? 'Search Results' : (currentCategoryObj.id === 'All' ? 'All Watch Parties' : currentCategoryObj.label)}
                </h3>
              </div>
              <span className="text-[11px] font-medium text-slate-400">
                {emptyCategoryFilter ? 0 : filteredParties.length} Live
              </span>
            </div>

            {emptyCategoryFilter || filteredParties.length === 0 ? (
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
                  {hasTrimmedSearch ? `No rooms or users found matching '${searchQuery}'` : 'No live parties in this category'}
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
                    className="mt-4 px-4 py-2 rounded-xl bg-[#6C5CE7] hover:bg-[#5849DF] text-white text-xs font-semibold shadow-md shadow-[#6C5CE7]/30 transition active:scale-95 cursor-pointer"
                  >
                    Clear search
                  </button>
                ) : (
                  <button
                    type="button"
                    onClick={() => setIsCreatePartyModalOpen(true)}
                    className="mt-4 px-4 py-2 rounded-xl bg-[#6C5CE7] hover:bg-[#5849DF] text-white text-xs font-semibold shadow-md shadow-[#6C5CE7]/30 transition active:scale-95 cursor-pointer"
                  >
                    Start Watch Party
                  </button>
                )}
              </div>
            ) : (
              <div className="space-y-2.5">
                {filteredParties.map((party) => (
                  <div
                    key={party.id}
                    onClick={() => setConfirmJoinParty(party)}
                    className={`relative w-full h-[148px] rounded-2xl overflow-hidden border transition shadow-xs hover:border-[#6C5CE7]/50 cursor-pointer ${
                      themeMode === 'light'
                        ? 'border-slate-200/80 bg-slate-900'
                        : 'border-[#242438] bg-[#161626]'
                    }`}
                  >
                    {/* 1. Full-bleed Video Thumbnail (visual background of the ENTIRE card) */}
                    <img
                      src={party.thumbnailUrl}
                      alt={party.videoTitle}
                      referrerPolicy="no-referrer"
                      className="absolute inset-0 w-full h-full object-cover object-center transform hover:scale-105 transition-transform duration-300"
                    />

                    {/* 2. Soft, ultra-subtle Gradient Scrim for gentle legibility without hiding thumbnail */}
                    <div className="absolute inset-0 bg-gradient-to-t from-black/50 via-transparent to-black/40 pointer-events-none" />

                    {/* 3. Overlaid Content Container */}
                    <div className="absolute inset-0 p-2.5 flex flex-col justify-between pointer-events-none">
                      {/* TOP ROW: Video Title (Left) & Current Viewer Count (Right) */}
                      <div className="flex items-center justify-between gap-2">
                        {/* Top-Left: Video Title with subtle translucent glass backing */}
                        <div className="max-w-[70%] px-2.5 py-0.5 rounded-md bg-black/30 backdrop-blur-xs text-white text-[11px] font-medium truncate pointer-events-auto border border-white/10 drop-shadow-sm">
                          {party.videoTitle}
                        </div>

                        {/* Top-Right: Current Viewer Count (👥 count only) - Opens Room Viewers List */}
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

                      {/* BOTTOM ROW: Host Info, Privacy, Source, & Room Code */}
                      <div className="flex items-end justify-between gap-2">
                        {/* Bottom-Left: Host Avatar, Privacy & Generic Source */}
                        <div className="min-w-0 flex-1 space-y-1.5 pointer-events-auto">
                          {/* Host Profile Picture (Interactive Touch Target -> Navigates to Host Profile) */}
                          <button
                            type="button"
                            onClick={(e) => {
                              e.stopPropagation();
                              onNavigateToProfile();
                            }}
                            className="relative shrink-0 group focus:outline-none cursor-pointer block"
                            title={`View ${party.hostName}'s profile`}
                            aria-label={`View ${party.hostName}'s profile`}
                          >
                            {party.hostAvatar ? (
                              <img
                                src={party.hostAvatar}
                                alt={party.hostName}
                                referrerPolicy="no-referrer"
                                className="w-[44px] h-[44px] rounded-full object-cover border-1.5 border-white/80 shadow-md group-hover:scale-105 group-active:scale-95 transition-transform duration-200"
                              />
                            ) : (
                              <div className="w-[44px] h-[44px] rounded-full bg-[#6C5CE7]/60 border-1.5 border-white/80 flex items-center justify-center shadow-md group-hover:scale-105 group-active:scale-95 transition-transform duration-200">
                                <span className="text-[17px] font-bold text-white">
                                  {party.hostName.charAt(0).toUpperCase()}
                                </span>
                              </div>
                            )}
                          </button>

                          {/* Chips: Privacy & Source */}
                          <div className="flex items-center space-x-1.5">
                            {/* Privacy Chip (Icon-Only Badge) */}
                            <span className="inline-flex items-center justify-center p-1.5 rounded-lg bg-black/40 backdrop-blur-xs text-slate-100 border border-white/15 drop-shadow-xs" title={party.privacy}>
                              {party.privacy === 'Public' && <Globe className="w-[19px] h-[19px] opacity-90" />}
                              {party.privacy === 'Friends Only' && <Users className="w-[19px] h-[19px] opacity-90" />}
                              {party.privacy === 'Private' && <Lock className="w-[19px] h-[19px] opacity-90" />}
                            </span>

                            {/* Official Colored Platform Logo Badge (Icon-Only) */}
                            <PlatformLogoBadge source={party.source} />
                          </div>
                        </div>

                        {/* Bottom-Right: Room Code (Copy on Tap instead of Join Button) */}
                        <button
                          type="button"
                          onClick={(e) => {
                            e.stopPropagation();
                            navigator.clipboard?.writeText(`WACHY-${party.roomCode}`);
                            onShowToast(`Room code copied: WACHY-${party.roomCode}`);
                          }}
                          title="Tap to copy room code"
                          className="pointer-events-auto inline-flex items-center space-x-1 px-2.5 py-1 rounded-lg bg-black/35 hover:bg-black/55 backdrop-blur-xs border border-white/20 text-white text-[10.5px] font-mono font-semibold drop-shadow-sm transition active:scale-95 cursor-pointer shrink-0"
                        >
                          <Copy className="w-3 h-3 text-slate-200" />
                          <span>WACHY-{party.roomCode}</span>
                        </button>
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </>
        )}
      </div>

      {/* Floating Double-Tap Back Exit Confirmation Pill Badge */}
      {showExitToast && (
        <div className="absolute bottom-24 left-1/2 -translate-x-1/2 z-50 pointer-events-none transition-all duration-300 animate-in fade-in slide-in-from-bottom-2">
          <div className={`px-4 py-2 rounded-full shadow-2xl flex items-center space-x-2 border text-xs font-semibold select-none ${
            themeMode === 'light'
              ? 'bg-slate-900/95 text-white border-slate-700/80 shadow-black/30'
              : 'bg-[#181824]/95 text-white border-white/15 shadow-black/50'
          }`}>
            <span className="w-2 h-2 rounded-full bg-[#6C5CE7] animate-pulse" />
            <span>Press back again to exit</span>
          </div>
        </div>
      )}

      {/* 3. FLOATING TRANSLUCENT GLASS BOTTOM NAVIGATION BAR */}
      <WachyBottomNav
        currentRoute="home"
        themeMode={themeMode}
        onNavigate={handleBottomNavNavigate}
        onCreateParty={() => setIsCreatePartyModalOpen(true)}
      />

      {/* 4. SLIDING DRAWER / HAMBURGER MENU */}
      {isDrawerOpen && (
        <div className="absolute inset-0 bg-black/70 backdrop-blur-xs z-50 flex">
          <div
            className={`w-64 h-full p-4 flex flex-col justify-between border-r shadow-2xl animate-in slide-in-from-left duration-200 ${
              themeMode === 'light' ? 'bg-white border-slate-200 text-slate-900' : 'bg-[#131324] border-[#222238] text-white'
            }`}
          >
            <div>
              <div className="flex items-center justify-between pb-4 border-b border-slate-200 dark:border-white/10 mb-4">
                <WachyWordmark size="md" themeMode={themeMode} />
                <button
                  type="button"
                  onClick={() => setIsDrawerOpen(false)}
                  className="w-7 h-7 rounded-full flex items-center justify-center text-slate-400 hover:text-white"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>

              {/* Navigation Items */}
              <div className="space-y-1">
                <button
                  type="button"
                  onClick={() => {
                    setIsDrawerOpen(false);
                    onNavigateToProfile();
                  }}
                  className="w-full p-2.5 rounded-xl text-left hover:bg-[#6C5CE7]/10 flex items-center space-x-2.5 text-xs font-semibold cursor-pointer"
                >
                  <User className="w-4 h-4 text-[#6C5CE7]" />
                  <span>My Profile</span>
                </button>

                <button
                  type="button"
                  onClick={() => {
                    setIsDrawerOpen(false);
                    onNavigateToGlobalChat();
                  }}
                  className="w-full p-2.5 rounded-xl text-left hover:bg-[#6C5CE7]/10 flex items-center space-x-2.5 text-xs font-semibold cursor-pointer"
                >
                  <MessageSquare className="w-4 h-4 text-[#6C5CE7]" />
                  <span>Global Chat Lounge</span>
                </button>

                <button
                  type="button"
                  onClick={() => {
                    setIsDrawerOpen(false);
                    onNavigateToNotifications();
                  }}
                  className="w-full p-2.5 rounded-xl text-left hover:bg-[#6C5CE7]/10 flex items-center space-x-2.5 text-xs font-semibold cursor-pointer"
                >
                  <Bell className="w-4 h-4 text-[#6C5CE7]" />
                  <span>Notifications</span>
                </button>

                <button
                  type="button"
                  onClick={() => {
                    setIsDrawerOpen(false);
                    onNavigateToSettings();
                  }}
                  className="w-full p-2.5 rounded-xl text-left hover:bg-[#6C5CE7]/10 flex items-center space-x-2.5 text-xs font-semibold cursor-pointer"
                >
                  <Settings className="w-4 h-4 text-[#6C5CE7]" />
                  <span>Application Settings</span>
                </button>

                <button
                  type="button"
                  onClick={() => {
                    setIsDrawerOpen(false);
                    setIsPremiumModalOpen(true);
                  }}
                  className="w-full p-2.5 rounded-xl text-left hover:bg-[#6C5CE7]/10 flex items-center space-x-2.5 text-xs font-semibold text-[#6C5CE7] cursor-pointer"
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

      {/* 5. CREATE PARTY MODAL */}
      {isCreatePartyModalOpen && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <div
            className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl ${
              themeMode === 'light' ? 'bg-white border-slate-200 text-slate-900' : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <div className="flex items-center justify-between pb-3 border-b border-slate-200 dark:border-white/10 mb-3">
              <h4 className="text-sm font-bold">Create Watch Party</h4>
              <button
                type="button"
                onClick={() => setIsCreatePartyModalOpen(false)}
                className="text-slate-400 hover:text-white"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="space-y-3">
              <div>
                <label className="text-[11px] font-semibold text-slate-400 mb-1 block">Party Title / Movie</label>
                <input
                  type="text"
                  value={newPartyTitle}
                  onChange={(e) => setNewPartyTitle(e.target.value)}
                  placeholder="e.g. Interstellar Watch Party"
                  className={`w-full h-10 px-3 rounded-xl border text-xs font-medium outline-none ${
                    themeMode === 'light'
                      ? 'bg-slate-50 border-slate-200 text-slate-900'
                      : 'bg-[#1E1E34] border-[#2E2E4E] text-white'
                  }`}
                />
              </div>

              <div className="flex items-center justify-between p-2.5 rounded-xl bg-black/5 dark:bg-white/5">
                <div>
                  <div className="text-xs font-semibold">Friends Only</div>
                  <div className="text-[10px] text-slate-400">Only invited friends can enter</div>
                </div>
                <button
                  type="button"
                  onClick={() => setIsFriendsOnlyParty(!isFriendsOnlyParty)}
                  className={`w-9 h-5 rounded-full transition-colors relative cursor-pointer ${
                    isFriendsOnlyParty ? 'bg-[#6C5CE7]' : 'bg-slate-600'
                  }`}
                >
                  <span
                    className={`w-3.5 h-3.5 rounded-full bg-white absolute top-0.75 transition-transform ${
                      isFriendsOnlyParty ? 'right-0.75' : 'left-0.75'
                    }`}
                  />
                </button>
              </div>

              <button
                type="button"
                onClick={() => {
                  setIsCreatePartyModalOpen(false);
                  onShowToast(`Created party "${newPartyTitle || 'My Watch Party'}"!`);
                }}
                className="w-full h-10 rounded-xl bg-[#6C5CE7] hover:bg-[#5849DF] text-white text-xs font-bold shadow-md shadow-[#6C5CE7]/30 transition active:scale-95 cursor-pointer"
              >
                Start Watch Party
              </button>
            </div>
          </div>
        </div>
      )}

      {/* 6. PREMIUM PREVIEW MODAL */}
      {isPremiumModalOpen && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <div
            className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl text-center ${
              themeMode === 'light' ? 'bg-white border-slate-200 text-slate-900' : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <div className="w-12 h-12 rounded-2xl bg-[#6C5CE7]/20 mx-auto mb-3 flex items-center justify-center text-[#6C5CE7] shadow-md">
              <Crown className="w-6 h-6" />
            </div>

            <h4 className="text-base font-bold mb-1">Wachy Premium</h4>
            <p className="text-xs text-slate-400 mb-4">
              Enjoy an ad-free watch party experience with high-fidelity audio sync and custom party badges.
            </p>

            <div className="space-y-2 mb-5 text-left text-xs">
              <div className="flex items-center space-x-2 text-slate-300">
                <CheckCircle className="w-4 h-4 text-[#6C5CE7]" />
                <span>4K Ultra HD & Spatial Audio</span>
              </div>
              <div className="flex items-center space-x-2 text-slate-300">
                <CheckCircle className="w-4 h-4 text-[#6C5CE7]" />
                <span>Priority Sub-second Room Sync</span>
              </div>
              <div className="flex items-center space-x-2 text-slate-300">
                <CheckCircle className="w-4 h-4 text-[#6C5CE7]" />
                <span>Zero Interruptions & Exclusive Badges</span>
              </div>
            </div>

            <button
              type="button"
              onClick={() => {
                setIsPremiumModalOpen(false);
                onShowToast('Premium subscriptions will be available in future release!');
              }}
              className="w-full h-11 rounded-xl bg-[#6C5CE7] hover:bg-[#5849DF] text-white text-xs font-bold shadow-lg shadow-[#6C5CE7]/20 transition active:scale-95 cursor-pointer"
            >
              Get Premium (Preview)
            </button>
            <button
              type="button"
              onClick={() => setIsPremiumModalOpen(false)}
              className="w-full mt-2 h-9 text-xs text-slate-400 hover:text-white cursor-pointer"
            >
              Maybe Later
            </button>
          </div>
        </div>
      )}
      {/* ACTIVE WATCH PARTY ROOM BAR */}
      {activeRoomParty && (
        <div className="fixed bottom-20 inset-x-4 z-40 max-w-md mx-auto bg-slate-900/95 dark:bg-[#1A1A2E]/95 backdrop-blur-md border border-purple-500/30 rounded-2xl p-3 shadow-2xl flex items-center justify-between text-white animate-in slide-in-from-bottom-4">
          <div className="flex items-center space-x-3 overflow-hidden">
            <div className="relative shrink-0">
              {activeRoomParty.hostAvatar ? (
                <img
                  src={activeRoomParty.hostAvatar}
                  alt={activeRoomParty.hostName}
                  referrerPolicy="no-referrer"
                  className="w-10 h-10 rounded-full object-cover border border-purple-400/40"
                />
              ) : (
                <div className="w-10 h-10 rounded-full bg-purple-600 flex items-center justify-center font-bold text-xs text-white">
                  {activeRoomParty.hostName.charAt(0)}
                </div>
              )}
              <div className={`absolute -bottom-0.5 -right-0.5 w-3 h-3 rounded-full border-2 border-slate-900 ${isMicMuted ? 'bg-rose-500' : 'bg-emerald-500'}`} />
            </div>
            <div className="min-w-0">
              <div className="flex items-center space-x-1.5">
                <span className="text-xs font-semibold truncate text-slate-100">{activeRoomParty.title}</span>
                <span className={`text-[10px] px-1.5 py-0.5 rounded font-mono font-medium ${
                  isMicMuted ? 'bg-rose-500/20 text-rose-300' : 'bg-emerald-500/20 text-emerald-300'
                }`}>
                  {isMicMuted ? 'Mic Muted' : 'Voice Active'}
                </span>
              </div>
              <p className="text-[11px] text-slate-400 truncate">Host: {activeRoomParty.hostName}</p>
            </div>
          </div>

          <div className="flex items-center space-x-2 shrink-0 ml-2">
            <button
              type="button"
              onClick={handleToggleMic}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold transition-all flex items-center space-x-1.5 cursor-pointer ${
                isMicMuted
                  ? 'bg-rose-500/20 text-rose-300 border border-rose-500/30 hover:bg-rose-500/30'
                  : 'bg-emerald-500 text-slate-950 hover:bg-emerald-400'
              }`}
            >
              {isMicMuted ? (
                <>
                  <MicOff className="w-3.5 h-3.5 text-rose-400" />
                  <span>Unmute Mic</span>
                </>
              ) : (
                <>
                  <Mic className="w-3.5 h-3.5 text-slate-950" />
                  <span>Mute Mic</span>
                </>
              )}
            </button>

            <button
              type="button"
              onClick={() => {
                setActiveRoomParty(null);
                setIsMicMuted(true);
                onShowToast('Left watch party room.');
              }}
              className="p-1.5 rounded-xl bg-slate-800 text-slate-400 hover:text-white hover:bg-slate-700 transition-colors cursor-pointer"
              title="Leave Room"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        </div>
      )}

      {/* 7. JOIN ROOM CONFIRMATION MODAL */}
      {confirmJoinParty && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <div
            className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl text-center ${
              themeMode === 'light' ? 'bg-white border-slate-200 text-slate-900' : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <div className="w-12 h-12 rounded-2xl bg-[#6C5CE7]/20 mx-auto mb-3 flex items-center justify-center text-[#6C5CE7] shadow-md">
              <Tv className="w-6 h-6" />
            </div>

            <h4 className="text-base font-bold mb-1">Join Watch Party?</h4>
            <p className="text-xs text-slate-400 mb-3">
              Do you want to join <span className="font-semibold text-slate-700 dark:text-slate-200">"{confirmJoinParty.videoTitle}"</span> hosted by {confirmJoinParty.hostName}?
            </p>

            {/* Currently Watching Users Preview */}
            <div className={`p-2.5 rounded-2xl mb-4 text-left border ${
              themeMode === 'light' ? 'bg-slate-50 border-slate-200/80' : 'bg-white/5 border-white/5'
            }`}>
              <div className="flex items-center justify-between text-[11px] mb-2">
                <span className="font-medium text-slate-500 dark:text-slate-400">Watching Now</span>
                <span className="font-bold text-[#6C5CE7]">{confirmJoinParty.currentViewers} viewers</span>
              </div>
              <div className="flex items-center space-x-2">
                <div className="flex items-center -space-x-1.5 overflow-hidden">
                  {confirmJoinParty.participantAvatars.slice(0, 4).map((avatar, idx) => (
                    <img
                      key={idx}
                      src={avatar}
                      alt="Viewer"
                      referrerPolicy="no-referrer"
                      className="inline-block w-5 h-5 rounded-full ring-2 ring-white dark:ring-[#151528] object-cover"
                    />
                  ))}
                </div>
                <span className="text-[10px] font-medium text-slate-400">
                  +{Math.max(0, confirmJoinParty.currentViewers - Math.min(4, confirmJoinParty.participantAvatars.length))} in room
                </span>
              </div>
            </div>

            <div className="space-y-2">
              <button
                type="button"
                onClick={() => {
                  const partyToJoin = confirmJoinParty;
                  setConfirmJoinParty(null);
                  handleJoinParty(partyToJoin);
                }}
                className="w-full h-11 rounded-xl bg-[#6C5CE7] hover:bg-[#5849DF] text-white text-xs font-bold shadow-lg shadow-[#6C5CE7]/20 transition active:scale-95 cursor-pointer"
              >
                Join Room
              </button>
              <button
                type="button"
                onClick={() => setConfirmJoinParty(null)}
                className="w-full h-9 text-xs text-slate-400 hover:text-slate-200 cursor-pointer"
              >
                Cancel
              </button>
            </div>
          </div>
        </div>
      )}

      {/* 8. ROOM VIEWERS / ACTIVE PARTICIPANTS MODAL */}
      {selectedPartyViewers && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-end sm:items-center justify-center p-0 sm:p-4 animate-in fade-in duration-200">
          <div
            className={`w-full max-w-xs rounded-t-3xl sm:rounded-3xl p-5 border shadow-2xl animate-in slide-in-from-bottom-5 duration-200 ${
              themeMode === 'light' ? 'bg-white border-slate-200 text-slate-900' : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            {/* Header */}
            <div className="flex items-center justify-between pb-3 border-b border-slate-200 dark:border-white/10 mb-4">
              <div>
                <h4 className="text-sm font-bold flex items-center gap-1.5">
                  <Users className="w-4 h-4 text-[#6C5CE7]" />
                  <span>Room Viewers ({selectedPartyViewers.currentViewers})</span>
                </h4>
                <p className="text-[11px] text-slate-400 truncate max-w-[200px]">
                  {selectedPartyViewers.videoTitle}
                </p>
              </div>
              <button
                type="button"
                onClick={() => setSelectedPartyViewers(null)}
                className="w-7 h-7 rounded-full flex items-center justify-center text-slate-400 hover:text-white hover:bg-white/10 transition cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {/* Viewers List */}
            <div className="space-y-2 max-h-60 overflow-y-auto pr-1">
              {/* Host Entry */}
              <div
                onClick={() => {
                  setSelectedPartyViewers(null);
                  onNavigateToProfile();
                }}
                className="flex items-center justify-between p-2 rounded-xl hover:bg-[#6C5CE7]/10 transition cursor-pointer group"
              >
                <div className="flex items-center space-x-2.5">
                  {selectedPartyViewers.hostAvatar ? (
                    <img
                      src={selectedPartyViewers.hostAvatar}
                      alt={selectedPartyViewers.hostName}
                      referrerPolicy="no-referrer"
                      className="w-9 h-9 rounded-full object-cover border border-[#6C5CE7]"
                    />
                  ) : (
                    <div className="w-9 h-9 rounded-full bg-[#6C5CE7]/40 flex items-center justify-center text-white font-bold text-xs">
                      {selectedPartyViewers.hostName.charAt(0).toUpperCase()}
                    </div>
                  )}
                  <div>
                    <div className="text-xs font-semibold group-hover:text-[#6C5CE7] transition">
                      {selectedPartyViewers.hostName}
                    </div>
                    <div className="text-[10px] text-slate-400">
                      @{selectedPartyViewers.hostUsername || selectedPartyViewers.hostName.toLowerCase().replace(/\s+/g, '_')}
                    </div>
                  </div>
                </div>
                <span className="px-2 py-0.5 rounded-md bg-[#6C5CE7]/20 text-[#6C5CE7] text-[10px] font-bold border border-[#6C5CE7]/30">
                  Host
                </span>
              </div>

              {/* Other Active Viewers */}
              {selectedPartyViewers.participantAvatars.map((avatar, idx) => (
                <div
                  key={idx}
                  onClick={() => {
                    setSelectedPartyViewers(null);
                    onNavigateToProfile();
                  }}
                  className="flex items-center justify-between p-2 rounded-xl hover:bg-white/5 dark:hover:bg-white/5 transition cursor-pointer group"
                >
                  <div className="flex items-center space-x-2.5">
                    <img
                      src={avatar}
                      alt="Viewer"
                      referrerPolicy="no-referrer"
                      className="w-9 h-9 rounded-full object-cover border border-slate-300 dark:border-slate-700"
                    />
                    <div>
                      <div className="text-xs font-semibold group-hover:text-[#6C5CE7] transition">
                        {['Kenji Sato', 'Elena Rostova', 'Marcus Vance', 'Chloe Bennett'][idx % 4]}
                      </div>
                      <div className="text-[10px] text-slate-400">
                        {['@kenji_s', '@elena_chill', '@marcus_v', '@chloe_b'][idx % 4]}
                      </div>
                    </div>
                  </div>
                  <span className="w-2 h-2 rounded-full bg-emerald-500" title="Online" />
                </div>
              ))}
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
