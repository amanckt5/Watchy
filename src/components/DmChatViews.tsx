import React, { useEffect, useRef, useState } from 'react';
import {
  ArrowLeft,
  Bell,
  BellOff,
  Camera,
  Check,
  CheckCheck,
  Film,
  MailCheck,
  MessageCircle,
  MoreVertical,
  Paperclip,
  Plus,
  Search,
  Send,
  ShieldBan,
  Trash2,
  User,
  UserPlus,
  X
} from 'lucide-react';
import {
  ConnectionRequest,
  DmContactProfile,
  DmConversation,
  DmDeleteMode,
  DmMessage,
  DmMessageStatus,
  DmMessageType,
  formatDmPreview,
  shouldShowDmOnlineRing
} from '../types/dm';
import { MainNavRoute, WachyBottomNav } from './WachyBottomNav';

interface PendingDeleteTarget {
  conversationId: string;
  participantName: string;
}

interface PendingBlockTarget {
  userId: string;
  displayName: string;
  username: string;
  navigateBackOnConfirm?: boolean;
}

interface DmAvatarProps {
  name: string;
  src?: string;
  size?: 'sm' | 'md' | 'lg';
  showOnlineRing?: boolean;
  onClick?: (e: React.MouseEvent) => void;
}

/**
 * Circular avatar with a very thin (#72B58A, 1.5px) circular border ONLY when
 * the user is online and allows online status visibility.
 * No dot, no glow, no shadow, no animation.
 */
export const DmAvatar: React.FC<DmAvatarProps> = ({
  name,
  src,
  size = 'md',
  showOnlineRing = false,
  onClick
}) => {
  const [imgFailed, setImgFailed] = useState(false);

  const dims =
    size === 'sm'
      ? 'w-9 h-9 text-xs'
      : size === 'lg'
      ? 'w-16 h-16 text-xl'
      : 'w-12 h-12 text-base';

  const ringClass = showOnlineRing ? 'border-[1.5px] border-[#72B58A] p-[2px]' : '';
  const initial = name.trim().charAt(0).toUpperCase() || 'W';

  const content = (
    <div
      className={`${dims} rounded-full shrink-0 flex items-center justify-center overflow-hidden ${ringClass}`}
    >
      {src && !imgFailed ? (
        <img
          src={src}
          alt={name}
          onError={() => setImgFailed(true)}
          className="w-full h-full rounded-full object-cover"
        />
      ) : (
        <div className="w-full h-full rounded-full bg-gradient-to-tr from-wachy-accent-active to-wachy-accent-light flex items-center justify-center font-bold text-white">
          {initial}
        </div>
      )}
    </div>
  );

  if (onClick) {
    return (
      <button
        type="button"
        onClick={onClick}
        className="rounded-full focus:outline-none shrink-0"
        title={`View ${name}'s profile`}
      >
        {content}
      </button>
    );
  }

  return content;
};

/**
 * Strictly two outgoing message statuses:
 * - 'sent': single neutral grey tick
 * - 'read': double blue (#2563EB) ticks
 * Never shown for incoming messages.
 */
export const DmStatusTicks: React.FC<{ status?: DmMessageStatus }> = ({ status }) => {
  if (!status) return null;
  if (status === 'read') {
    return <CheckCheck className="w-3.5 h-3.5 text-[#2563EB] shrink-0" aria-label="Read" />;
  }
  return <Check className="w-3.5 h-3.5 text-[#8E8E9E] shrink-0" aria-label="Sent" />;
};

/**
 * Delete conversation confirmation modal with two deletion modes and a 3-second countdown.
 */
export const DeleteConversationModal: React.FC<{
  themeMode: 'dark' | 'light';
  target: PendingDeleteTarget;
  onCancel: () => void;
  onConfirmDelete: (conversationId: string, mode: DmDeleteMode) => void;
}> = ({ themeMode, target, onCancel, onConfirmDelete }) => {
  const [deleteForBothSides, setDeleteForBothSides] = useState(false);
  const [isCountingDown, setIsCountingDown] = useState(false);
  const [countdownSeconds, setCountdownSeconds] = useState(3);
  const hasExecutedRef = useRef(false);

  useEffect(() => {
    if (!isCountingDown) return;

    setCountdownSeconds(3);
    const interval = setInterval(() => {
      setCountdownSeconds((prev) => {
        if (prev <= 1) {
          clearInterval(interval);
          if (!hasExecutedRef.current) {
            hasExecutedRef.current = true;
            onConfirmDelete(
              target.conversationId,
              deleteForBothSides ? 'both_sides' : 'self_only'
            );
          }
          return 0;
        }
        return prev - 1;
      });
    }, 1000);

    return () => clearInterval(interval);
  }, [isCountingDown, target.conversationId, deleteForBothSides, onConfirmDelete]);

  return (
    <div
      onClick={onCancel}
      className="absolute inset-0 bg-black/70 backdrop-blur-xs z-50 flex items-center justify-center p-4"
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl ${
          themeMode === 'light'
            ? 'bg-white border-slate-200 text-slate-900'
            : 'bg-[#151528] border-[#2A2A44] text-white'
        }`}
      >
        <h4 className="text-base font-bold">Delete conversation?</h4>

        <label
          className={`mt-3.5 flex items-center space-x-2.5 text-xs font-medium select-none ${
            isCountingDown ? 'opacity-60 cursor-not-allowed' : 'cursor-pointer'
          }`}
        >
          <input
            type="checkbox"
            checked={deleteForBothSides}
            disabled={isCountingDown}
            onChange={(e) => {
              if (!isCountingDown) setDeleteForBothSides(e.target.checked);
            }}
            className="w-4 h-4 rounded accent-wachy-accent-active"
          />
          <span>Also delete for both sides</span>
        </label>

        <div
          className={`mt-3 rounded-xl p-3 text-[11px] leading-relaxed ${
            themeMode === 'light'
              ? 'bg-slate-100 text-slate-600'
              : 'bg-[#1D1D33] text-slate-300'
          }`}
        >
          {deleteForBothSides ? (
            <span>
              <strong className={themeMode === 'light' ? 'text-slate-900' : 'text-white'}>
                Both sides:
              </strong>{' '}
              Deletes this conversation and its message history for both you and{' '}
              {target.participantName}.
            </span>
          ) : (
            <span>
              <strong className={themeMode === 'light' ? 'text-slate-900' : 'text-white'}>
                Your side only:
              </strong>{' '}
              Deletes this conversation from your DM list. {target.participantName}'s copy remains
              unaffected.
            </span>
          )}
        </div>

        {isCountingDown && (
          <div className="mt-3 rounded-xl p-2.5 border border-rose-500/40 bg-rose-500/10 text-rose-500 text-[11px]">
            <div className="font-semibold">
              {deleteForBothSides
                ? 'Selected: Delete for both sides'
                : 'Selected: Delete from your side only'}
            </div>
            <div className="font-bold mt-0.5">
              Deleting in {countdownSeconds}s... Tap Cancel to stop.
            </div>
          </div>
        )}

        <div className="mt-4 flex items-center space-x-2">
          <button
            type="button"
            onClick={onCancel}
            className={`flex-1 h-9 rounded-xl text-xs font-semibold transition ${
              themeMode === 'light'
                ? 'bg-slate-100 hover:bg-slate-200 text-slate-700'
                : 'bg-white/10 hover:bg-white/15 text-slate-200'
            }`}
          >
            Cancel
          </button>
          <button
            type="button"
            disabled={isCountingDown}
            onClick={() => {
              if (!isCountingDown) setIsCountingDown(true);
            }}
            className={`flex-1 h-9 rounded-xl text-xs font-semibold text-white transition ${
              isCountingDown
                ? 'bg-rose-500/60 cursor-not-allowed'
                : 'bg-rose-600 hover:bg-rose-500'
            }`}
          >
            {isCountingDown ? `Deleting (${countdownSeconds}s)` : 'Delete'}
          </button>
        </div>
      </div>
    </div>
  );
};

/**
 * Block confirmation modal. Immediate execution on confirmation — NO countdown.
 */
export const BlockUserConfirmModal: React.FC<{
  themeMode: 'dark' | 'light';
  target: PendingBlockTarget;
  onCancel: () => void;
  onConfirmBlock: () => void;
}> = ({ themeMode, target, onCancel, onConfirmBlock }) => {
  return (
    <div
      onClick={onCancel}
      className="absolute inset-0 bg-black/70 backdrop-blur-xs z-50 flex items-center justify-center p-4"
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl ${
          themeMode === 'light'
            ? 'bg-white border-slate-200 text-slate-900'
            : 'bg-[#151528] border-[#2A2A44] text-white'
        }`}
      >
        <h4 className="text-base font-bold">Block {target.displayName}?</h4>
        <p
          className={`mt-2.5 text-xs leading-relaxed ${
            themeMode === 'light' ? 'text-slate-600' : 'text-slate-300'
          }`}
        >
          Blocking @{target.username} removes your friendship, stops all direct messages, and
          prevents them from joining or interacting in your watch parties.
        </p>

        <div className="mt-4 flex items-center space-x-2">
          <button
            type="button"
            onClick={onCancel}
            className={`flex-1 h-9 rounded-xl text-xs font-semibold transition ${
              themeMode === 'light'
                ? 'bg-slate-100 hover:bg-slate-200 text-slate-700'
                : 'bg-white/10 hover:bg-white/15 text-slate-200'
            }`}
          >
            Cancel
          </button>
          <button
            type="button"
            onClick={onConfirmBlock}
            className="flex-1 h-9 rounded-xl bg-rose-600 hover:bg-rose-500 text-white text-xs font-semibold transition"
          >
            Block
          </button>
        </div>
      </div>
    </div>
  );
};

interface DmListScreenProps {
  themeMode: 'dark' | 'light';
  conversations: DmConversation[];
  pendingRequestsCount: number;
  onOpenConversation: (conversationId: string) => void;
  onOpenRequests: () => void;
  onOpenProfile: (profile: DmContactProfile) => void;
  onToggleMute: (conversationId: string) => void;
  onDeleteConversation: (conversationId: string, mode: DmDeleteMode) => void;
  onNavigateRoute: (route: MainNavRoute) => void;
  onCreateParty: () => void;
}

export const DmListScreen: React.FC<DmListScreenProps> = ({
  themeMode,
  conversations,
  pendingRequestsCount,
  onOpenConversation,
  onOpenRequests,
  onOpenProfile,
  onToggleMute,
  onDeleteConversation,
  onNavigateRoute,
  onCreateParty
}) => {
  const [searchQuery, setSearchQuery] = useState('');
  const [openMenuId, setOpenMenuId] = useState<string | null>(null);
  const [pendingDeleteTarget, setPendingDeleteTarget] = useState<PendingDeleteTarget | null>(null);

  const trimmed = searchQuery.trim().toLowerCase();

  const visibleConversations = [...conversations]
    .filter((c) => {
      if (!trimmed) return true;
      const clean = trimmed.startsWith('@') ? trimmed.slice(1) : trimmed;
      const preview = formatDmPreview(
        c.latestMessageType,
        c.latestMessageText,
        c.latestMessageAttachmentLabel
      ).toLowerCase();
      return (
        c.participantName.toLowerCase().includes(clean) ||
        c.participantUsername.toLowerCase().includes(clean) ||
        preview.includes(trimmed)
      );
    })
    .sort((a, b) => b.latestMessageTimestampMs - a.latestMessageTimestampMs);

  return (
    <div
      className={`flex-1 flex flex-col justify-between relative select-none h-full overflow-hidden ${
        themeMode === 'light' ? 'bg-[#F8F9FD] text-slate-900' : 'bg-[#0E0E12] text-white'
      }`}
      onClick={() => openMenuId && setOpenMenuId(null)}
    >
      {/* Top Bar */}
      <header
        className={`px-4 py-3 border-b flex items-center justify-between shrink-0 ${
          themeMode === 'light' ? 'bg-white border-slate-200' : 'bg-[#151522] border-[#222234]'
        }`}
      >
        <div>
          <h3 className="text-base font-bold tracking-tight">Chats</h3>
          <p className={`text-[10px] ${themeMode === 'light' ? 'text-slate-500' : 'text-slate-400'}`}>
            Direct Messages
          </p>
        </div>

        {/* Single unified Requests Action in Upper-Right */}
        <button
          type="button"
          onClick={onOpenRequests}
          className={`px-2.5 py-1.5 rounded-xl flex items-center space-x-1.5 text-xs font-semibold transition ${
            themeMode === 'light'
              ? 'hover:bg-slate-100 text-slate-800'
              : 'hover:bg-white/10 text-slate-100'
          }`}
        >
          <UserPlus className="w-4 h-4 text-wachy-accent-active" />
          <span>Requests</span>
          {pendingRequestsCount > 0 && (
            <span className="min-w-[18px] h-[18px] px-1 rounded-full bg-[#2563EB] text-white text-[10px] font-bold flex items-center justify-center">
              {pendingRequestsCount > 99 ? '99+' : pendingRequestsCount}
            </span>
          )}
        </button>
      </header>

      {/* Search + Conversations */}
      <div className="flex-1 flex flex-col overflow-hidden">
        {/* Search Bar */}
        <div className="px-4 pt-3 pb-2 shrink-0">
          <div
            className={`h-10 rounded-full border px-3.5 flex items-center space-x-2 ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 text-slate-900'
                : 'bg-[#151526] border-[#25253C] text-white'
            }`}
          >
            <Search className="w-4 h-4 text-slate-400 shrink-0" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search chats or @username..."
              className="flex-1 bg-transparent text-xs focus:outline-none placeholder:text-slate-400"
            />
            {searchQuery && (
              <button
                type="button"
                onClick={() => setSearchQuery('')}
                className="text-slate-400 hover:text-slate-200"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            )}
          </div>
        </div>

        {/* List */}
        <div className="flex-1 overflow-y-auto pb-24 custom-scrollbar">
          {visibleConversations.length === 0 ? (
            <div className="h-full flex flex-col items-center justify-center px-6 text-center pb-16">
              <div className="w-12 h-12 rounded-full bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10 text-wachy-accent-active flex items-center justify-center mb-3">
                {searchQuery.trim() ? (
                  <Search className="w-6 h-6" />
                ) : (
                  <MessageCircle className="w-6 h-6" />
                )}
              </div>
              <div className="text-sm font-semibold mb-1">
                {searchQuery.trim()
                  ? `No chats matching "${searchQuery}"`
                  : 'No direct messages yet'}
              </div>
              <p className="text-xs text-slate-400 max-w-[240px]">
                {searchQuery.trim()
                  ? 'Try a different name, @username, or keyword.'
                  : 'Accept a connection request to start messaging.'}
              </p>
            </div>
          ) : (
            <div
              className={`divide-y ${
                themeMode === 'light' ? 'divide-slate-200/70' : 'divide-[#1E1E30]'
              }`}
            >
              {visibleConversations.map((conv) => {
                const preview = formatDmPreview(
                  conv.latestMessageType,
                  conv.latestMessageText,
                  conv.latestMessageAttachmentLabel
                );
                const showRing = shouldShowDmOnlineRing(
                  conv.isOnline,
                  conv.participantAllowsOnlineStatus
                );

                const openUserProfile = (e: React.MouseEvent) => {
                  e.stopPropagation();
                  onOpenProfile({
                    userId: conv.participantId,
                    displayName: conv.participantName,
                    username: conv.participantUsername,
                    avatar: conv.participantAvatar,
                    bio: conv.participantBio,
                    isFriend: conv.isFriend,
                    isOnline: conv.isOnline,
                    allowsOnlineStatus: conv.participantAllowsOnlineStatus,
                    canDirectMessage: true
                  });
                };

                return (
                  <div
                    key={conv.id}
                    onClick={() => onOpenConversation(conv.id)}
                    className={`px-4 py-2.5 flex items-center space-x-3 cursor-pointer transition relative ${
                      themeMode === 'light' ? 'hover:bg-slate-100/70' : 'hover:bg-white/[0.04]'
                    }`}
                  >
                    <DmAvatar
                      name={conv.participantName}
                      src={conv.participantAvatar}
                      size="md"
                      showOnlineRing={showRing}
                      onClick={openUserProfile}
                    />

                    <div className="flex-1 min-w-0">
                      <div className="flex items-center space-x-1.5">
                        <button
                          type="button"
                          onClick={openUserProfile}
                          className={`text-sm truncate text-left hover:underline ${
                            conv.unreadCount > 0 ? 'font-bold' : 'font-semibold'
                          }`}
                        >
                          {conv.participantName}
                        </button>
                        {conv.isMuted && <BellOff className="w-3 h-3 text-slate-400 shrink-0" />}
                      </div>

                      <div className="flex items-center space-x-1 mt-0.5 min-w-0">
                        {conv.isLatestOutgoing && (
                          <DmStatusTicks status={conv.latestMessageStatus} />
                        )}
                        {conv.latestMessageType === 'image' && (
                          <Camera className="w-3 h-3 text-slate-400 shrink-0" />
                        )}
                        {conv.latestMessageType === 'video' && (
                          <Film className="w-3 h-3 text-slate-400 shrink-0" />
                        )}
                        {conv.latestMessageType === 'attachment' && (
                          <Paperclip className="w-3 h-3 text-slate-400 shrink-0" />
                        )}
                        <span
                          className={`text-xs truncate ${
                            conv.unreadCount > 0
                              ? themeMode === 'light'
                                ? 'text-slate-900 font-semibold'
                                : 'text-white font-semibold'
                              : 'text-slate-400'
                          }`}
                        >
                          {preview}
                        </span>
                      </div>
                    </div>

                    <div className="flex flex-col items-end space-y-1 shrink-0">
                      <span
                        className={`text-[10px] ${
                          conv.unreadCount > 0 ? 'text-[#2563EB] font-semibold' : 'text-slate-400'
                        }`}
                      >
                        {conv.latestMessageTimeLabel}
                      </span>

                      <div className="flex items-center space-x-1">
                        {conv.unreadCount > 0 && (
                          <span className="min-w-[19px] h-[19px] px-1.5 rounded-full bg-[#2563EB] text-white text-[10px] font-bold flex items-center justify-center">
                            {conv.unreadCount > 99 ? '99+' : conv.unreadCount}
                          </span>
                        )}

                        <div className="relative">
                          <button
                            type="button"
                            onClick={(e) => {
                              e.stopPropagation();
                              setOpenMenuId(openMenuId === conv.id ? null : conv.id);
                            }}
                            className={`w-6 h-6 rounded-full flex items-center justify-center transition ${
                              themeMode === 'light'
                                ? 'hover:bg-slate-200 text-slate-500'
                                : 'hover:bg-white/10 text-slate-400'
                            }`}
                            aria-label="Conversation actions"
                          >
                            <MoreVertical className="w-3.5 h-3.5" />
                          </button>

                          {openMenuId === conv.id && (
                            <div
                              onClick={(e) => e.stopPropagation()}
                              className={`absolute right-0 top-7 w-44 rounded-xl border shadow-xl z-30 py-1 text-xs ${
                                themeMode === 'light'
                                  ? 'bg-white border-slate-200 text-slate-800'
                                  : 'bg-[#19192D] border-[#2C2C4A] text-slate-100'
                              }`}
                            >
                              <button
                                type="button"
                                onClick={() => {
                                  setOpenMenuId(null);
                                  onToggleMute(conv.id);
                                }}
                                className={`w-full px-3 py-2 flex items-center space-x-2 text-left ${
                                  themeMode === 'light' ? 'hover:bg-slate-100' : 'hover:bg-white/5'
                                }`}
                              >
                                {conv.isMuted ? (
                                  <Bell className="w-3.5 h-3.5" />
                                ) : (
                                  <BellOff className="w-3.5 h-3.5" />
                                )}
                                <span>
                                  {conv.isMuted ? 'Unmute notifications' : 'Mute notifications'}
                                </span>
                              </button>
                              <button
                                type="button"
                                onClick={() => {
                                  setOpenMenuId(null);
                                  setPendingDeleteTarget({
                                    conversationId: conv.id,
                                    participantName: conv.participantName
                                  });
                                }}
                                className={`w-full px-3 py-2 flex items-center space-x-2 text-left text-rose-500 ${
                                  themeMode === 'light' ? 'hover:bg-rose-50' : 'hover:bg-rose-500/10'
                                }`}
                              >
                                <Trash2 className="w-3.5 h-3.5" />
                                <span>Delete chat</span>
                              </button>
                            </div>
                          )}
                        </div>
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>

      {/* Unchanged Floating Translucent Bottom Navigation Bar */}
      <WachyBottomNav
        currentRoute="chat"
        themeMode={themeMode}
        onNavigate={onNavigateRoute}
        onCreateParty={onCreateParty}
      />

      {pendingDeleteTarget && (
        <DeleteConversationModal
          themeMode={themeMode}
          target={pendingDeleteTarget}
          onCancel={() => setPendingDeleteTarget(null)}
          onConfirmDelete={(convId, mode) => {
            onDeleteConversation(convId, mode);
            setPendingDeleteTarget(null);
          }}
        />
      )}
    </div>
  );
};

interface DmThreadScreenProps {
  themeMode: 'dark' | 'light';
  conversation: DmConversation;
  messages: DmMessage[];
  onNavigateBack: () => void;
  onSendMessage: (
    conversationId: string,
    content: string,
    type?: DmMessageType,
    attachmentLabel?: string
  ) => void;
  onOpenProfile: (profile: DmContactProfile) => void;
  onToggleMute: (conversationId: string) => void;
  onBlockUser: (userId: string, username: string) => void;
  onDeleteConversation: (conversationId: string, mode: DmDeleteMode) => void;
}

export const DmThreadScreen: React.FC<DmThreadScreenProps> = ({
  themeMode,
  conversation,
  messages,
  onNavigateBack,
  onSendMessage,
  onOpenProfile,
  onToggleMute,
  onBlockUser,
  onDeleteConversation
}) => {
  const [inputText, setInputText] = useState('');
  const [showTopMenu, setShowTopMenu] = useState(false);
  const [showAttachMenu, setShowAttachMenu] = useState(false);
  const [pendingDeleteTarget, setPendingDeleteTarget] = useState<PendingDeleteTarget | null>(null);
  const [pendingBlockTarget, setPendingBlockTarget] = useState<PendingBlockTarget | null>(null);
  const bottomRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages.length]);

  const showRing = shouldShowDmOnlineRing(
    conversation.isOnline,
    conversation.participantAllowsOnlineStatus
  );

  const openContactProfile = () => {
    onOpenProfile({
      userId: conversation.participantId,
      displayName: conversation.participantName,
      username: conversation.participantUsername,
      avatar: conversation.participantAvatar,
      bio: conversation.participantBio,
      isFriend: conversation.isFriend,
      isOnline: conversation.isOnline,
      allowsOnlineStatus: conversation.participantAllowsOnlineStatus,
      canDirectMessage: true
    });
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!inputText.trim()) return;
    onSendMessage(conversation.id, inputText.trim(), 'text');
    setInputText('');
  };

  return (
    <div
      className={`flex-1 flex flex-col justify-between relative select-none h-full overflow-hidden ${
        themeMode === 'light' ? 'bg-[#F8F9FD] text-slate-900' : 'bg-[#0E0E12] text-white'
      }`}
      onClick={() => {
        if (showTopMenu) setShowTopMenu(false);
        if (showAttachMenu) setShowAttachMenu(false);
      }}
    >
      {/* Top Bar */}
      <header
        className={`px-3 py-2.5 border-b flex items-center justify-between shrink-0 ${
          themeMode === 'light' ? 'bg-white border-slate-200' : 'bg-[#151522] border-[#222234]'
        }`}
      >
        <div className="flex items-center space-x-2 min-w-0">
          <button
            type="button"
            onClick={onNavigateBack}
            className={`w-8 h-8 rounded-full flex items-center justify-center shrink-0 transition ${
              themeMode === 'light'
                ? 'hover:bg-slate-100 text-slate-700'
                : 'hover:bg-white/10 text-slate-200'
            }`}
            title="Back"
          >
            <ArrowLeft className="w-4 h-4" />
          </button>

          <button
            type="button"
            onClick={openContactProfile}
            className="flex items-center space-x-2.5 min-w-0 text-left rounded-xl pr-2 py-0.5"
          >
            <DmAvatar
              name={conversation.participantName}
              src={conversation.participantAvatar}
              size="sm"
              showOnlineRing={showRing}
            />
            <div className="min-w-0">
              <div className="text-sm font-bold truncate leading-tight">
                {conversation.participantName}
              </div>
              <div className="text-[10px] text-slate-400 truncate">
                @{conversation.participantUsername}
              </div>
            </div>
          </button>
        </div>

        <div className="relative">
          <button
            type="button"
            onClick={(e) => {
              e.stopPropagation();
              setShowTopMenu((v) => !v);
            }}
            className={`w-8 h-8 rounded-full flex items-center justify-center transition ${
              themeMode === 'light'
                ? 'hover:bg-slate-100 text-slate-700'
                : 'hover:bg-white/10 text-slate-200'
            }`}
            title="More options"
          >
            <MoreVertical className="w-4 h-4" />
          </button>

          {showTopMenu && (
            <div
              onClick={(e) => e.stopPropagation()}
              className={`absolute right-0 top-9 w-48 rounded-xl border shadow-xl z-30 py-1 text-xs ${
                themeMode === 'light'
                  ? 'bg-white border-slate-200 text-slate-800'
                  : 'bg-[#19192D] border-[#2C2C4A] text-slate-100'
              }`}
            >
              <button
                type="button"
                onClick={() => {
                  setShowTopMenu(false);
                  openContactProfile();
                }}
                className={`w-full px-3 py-2 flex items-center space-x-2 text-left ${
                  themeMode === 'light' ? 'hover:bg-slate-100' : 'hover:bg-white/5'
                }`}
              >
                <User className="w-3.5 h-3.5" />
                <span>View profile</span>
              </button>
              <button
                type="button"
                onClick={() => {
                  setShowTopMenu(false);
                  onToggleMute(conversation.id);
                }}
                className={`w-full px-3 py-2 flex items-center space-x-2 text-left ${
                  themeMode === 'light' ? 'hover:bg-slate-100' : 'hover:bg-white/5'
                }`}
              >
                {conversation.isMuted ? (
                  <Bell className="w-3.5 h-3.5" />
                ) : (
                  <BellOff className="w-3.5 h-3.5" />
                )}
                <span>{conversation.isMuted ? 'Unmute notifications' : 'Mute notifications'}</span>
              </button>
              <button
                type="button"
                onClick={() => {
                  setShowTopMenu(false);
                  setPendingBlockTarget({
                    userId: conversation.participantId,
                    displayName: conversation.participantName,
                    username: conversation.participantUsername,
                    navigateBackOnConfirm: true
                  });
                }}
                className={`w-full px-3 py-2 flex items-center space-x-2 text-left text-rose-500 ${
                  themeMode === 'light' ? 'hover:bg-rose-50' : 'hover:bg-rose-500/10'
                }`}
              >
                <ShieldBan className="w-3.5 h-3.5" />
                <span>Block @{conversation.participantUsername}</span>
              </button>
              <button
                type="button"
                onClick={() => {
                  setShowTopMenu(false);
                  setPendingDeleteTarget({
                    conversationId: conversation.id,
                    participantName: conversation.participantName
                  });
                }}
                className={`w-full px-3 py-2 flex items-center space-x-2 text-left text-rose-500 ${
                  themeMode === 'light' ? 'hover:bg-rose-50' : 'hover:bg-rose-500/10'
                }`}
              >
                <Trash2 className="w-3.5 h-3.5" />
                <span>Delete chat</span>
              </button>
            </div>
          )}
        </div>
      </header>

      {/* Messages Feed */}
      <div className="flex-1 overflow-y-auto px-3.5 py-3 space-y-2.5 custom-scrollbar">
        {messages.map((msg) => {
          const isOutgoing = msg.isOutgoing;
          const isMedia = msg.type !== 'text';
          return (
            <div key={msg.id} className={`flex flex-col ${isOutgoing ? 'items-end' : 'items-start'}`}>
              <div
                className={`max-w-[78%] px-3.5 py-2 rounded-2xl text-xs leading-relaxed ${
                  isOutgoing
                    ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent rounded-br-sm'
                    : themeMode === 'light'
                    ? 'bg-white border border-slate-200 text-slate-900 rounded-bl-sm'
                    : 'bg-[#171728] border border-[#26263E] text-slate-100 rounded-bl-sm'
                }`}
              >
                {isMedia ? (
                  <div className="flex items-center space-x-2 font-medium">
                    {msg.type === 'image' && <Camera className="w-4 h-4 shrink-0" />}
                    {msg.type === 'video' && <Film className="w-4 h-4 shrink-0" />}
                    {msg.type === 'attachment' && <Paperclip className="w-4 h-4 shrink-0" />}
                    <span>{formatDmPreview(msg.type, msg.content, msg.attachmentLabel)}</span>
                  </div>
                ) : (
                  <span>{msg.content}</span>
                )}
              </div>

              <div className="flex items-center space-x-1 mt-1 px-1">
                <span className="text-[10px] text-slate-400">{msg.timestampLabel}</span>
                {isOutgoing && <DmStatusTicks status={msg.status} />}
              </div>
            </div>
          );
        })}
        <div ref={bottomRef} />
      </div>

      {/* Message Composer */}
      <form
        onSubmit={handleSubmit}
        className={`px-3 py-2.5 border-t flex items-center space-x-2 shrink-0 relative ${
          themeMode === 'light' ? 'bg-white border-slate-200' : 'bg-[#141422] border-[#222234]'
        }`}
      >
        <div className="relative">
          <button
            type="button"
            onClick={(e) => {
              e.stopPropagation();
              setShowAttachMenu((v) => !v);
            }}
            className={`w-9 h-9 rounded-full flex items-center justify-center transition ${
              themeMode === 'light'
                ? 'bg-slate-100 hover:bg-slate-200 text-slate-700'
                : 'bg-[#1E1E32] hover:bg-white/10 text-slate-300'
            }`}
            title="Attach media"
          >
            <Plus className="w-4 h-4" />
          </button>

          {showAttachMenu && (
            <div
              onClick={(e) => e.stopPropagation()}
              className={`absolute left-0 bottom-11 w-40 rounded-xl border shadow-xl z-30 py-1 text-xs ${
                themeMode === 'light'
                  ? 'bg-white border-slate-200 text-slate-800'
                  : 'bg-[#19192D] border-[#2C2C4A] text-slate-100'
              }`}
            >
              <button
                type="button"
                onClick={() => {
                  setShowAttachMenu(false);
                  onSendMessage(conversation.id, '', 'image');
                }}
                className={`w-full px-3 py-2 flex items-center space-x-2 text-left ${
                  themeMode === 'light' ? 'hover:bg-slate-100' : 'hover:bg-white/5'
                }`}
              >
                <Camera className="w-3.5 h-3.5" />
                <span>Send Photo</span>
              </button>
              <button
                type="button"
                onClick={() => {
                  setShowAttachMenu(false);
                  onSendMessage(conversation.id, '', 'video');
                }}
                className={`w-full px-3 py-2 flex items-center space-x-2 text-left ${
                  themeMode === 'light' ? 'hover:bg-slate-100' : 'hover:bg-white/5'
                }`}
              >
                <Film className="w-3.5 h-3.5" />
                <span>Send Video</span>
              </button>
              <button
                type="button"
                onClick={() => {
                  setShowAttachMenu(false);
                  onSendMessage(conversation.id, '', 'attachment', 'Voice note');
                }}
                className={`w-full px-3 py-2 flex items-center space-x-2 text-left ${
                  themeMode === 'light' ? 'hover:bg-slate-100' : 'hover:bg-white/5'
                }`}
              >
                <Paperclip className="w-3.5 h-3.5" />
                <span>Voice note</span>
              </button>
            </div>
          )}
        </div>

        <input
          type="text"
          value={inputText}
          onChange={(e) => setInputText(e.target.value)}
          placeholder="Message..."
          className={`flex-1 h-9 rounded-full border px-3.5 text-xs focus:outline-none ${
            themeMode === 'light'
              ? 'bg-slate-50 border-slate-200 text-slate-900 placeholder:text-slate-400'
              : 'bg-[#19192A] border-[#292942] text-white placeholder:text-slate-400'
          }`}
        />

        <button
          type="submit"
          disabled={!inputText.trim()}
          className={`w-9 h-9 rounded-full flex items-center justify-center transition shrink-0 ${
            inputText.trim()
              ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent hover:bg-wachy-accent'
              : themeMode === 'light'
              ? 'bg-slate-200 text-slate-400'
              : 'bg-[#222236] text-slate-500'
          }`}
          title="Send"
        >
          <Send className="w-4 h-4" />
        </button>
      </form>

      {pendingDeleteTarget && (
        <DeleteConversationModal
          themeMode={themeMode}
          target={pendingDeleteTarget}
          onCancel={() => setPendingDeleteTarget(null)}
          onConfirmDelete={(convId, mode) => {
            onDeleteConversation(convId, mode);
            setPendingDeleteTarget(null);
            onNavigateBack();
          }}
        />
      )}

      {pendingBlockTarget && (
        <BlockUserConfirmModal
          themeMode={themeMode}
          target={pendingBlockTarget}
          onCancel={() => setPendingBlockTarget(null)}
          onConfirmBlock={() => {
            onBlockUser(pendingBlockTarget.userId, pendingBlockTarget.username);
            setPendingBlockTarget(null);
            if (pendingBlockTarget.navigateBackOnConfirm) {
              onNavigateBack();
            }
          }}
        />
      )}
    </div>
  );
};

interface DmRequestsScreenProps {
  themeMode: 'dark' | 'light';
  connectionRequests: ConnectionRequest[];
  friendIds: string[];
  onNavigateBack: () => void;
  onAcceptRequest: (requestId: string) => void;
  onDeclineRequest: (requestId: string) => void;
  onBlockUser: (userId: string, username: string) => void;
  onOpenProfile: (profile: DmContactProfile) => void;
}

export const DmRequestsScreen: React.FC<DmRequestsScreenProps> = ({
  themeMode,
  connectionRequests,
  friendIds,
  onNavigateBack,
  onAcceptRequest,
  onDeclineRequest,
  onBlockUser,
  onOpenProfile
}) => {
  const [pendingBlockTarget, setPendingBlockTarget] = useState<PendingBlockTarget | null>(null);

  return (
    <div
      className={`flex-1 flex flex-col relative select-none h-full overflow-hidden ${
        themeMode === 'light' ? 'bg-[#F8F9FD] text-slate-900' : 'bg-[#0E0E12] text-white'
      }`}
    >
      {/* Top Bar */}
      <header
        className={`px-3 py-3 border-b flex items-center space-x-2 shrink-0 ${
          themeMode === 'light' ? 'bg-white border-slate-200' : 'bg-[#151522] border-[#222234]'
        }`}
      >
        <button
          type="button"
          onClick={onNavigateBack}
          className={`w-8 h-8 rounded-full flex items-center justify-center transition ${
            themeMode === 'light'
              ? 'hover:bg-slate-100 text-slate-700'
              : 'hover:bg-white/10 text-slate-200'
          }`}
          title="Back to Chats"
        >
          <ArrowLeft className="w-4 h-4" />
        </button>
        <div>
          <h3 className="text-base font-bold tracking-tight">Connection Requests</h3>
          <p className={`text-[10px] ${themeMode === 'light' ? 'text-slate-500' : 'text-slate-400'}`}>
            {connectionRequests.length} pending
          </p>
        </div>
      </header>

      {/* Unified Helper Text */}
      <div className="px-4 pt-3 pb-1 text-[11px] text-slate-400 shrink-0">
        Accepting a request makes you friends and unlocks direct messaging.
      </div>

      {/* Unified Request Cards */}
      <div className="flex-1 overflow-y-auto px-4 py-2 space-y-3 custom-scrollbar">
        {connectionRequests.length === 0 ? (
          <div className="h-full flex flex-col items-center justify-center text-center pb-12">
            <MailCheck className="w-10 h-10 text-slate-400/60 mb-2" />
            <div className="text-sm font-semibold">No pending requests</div>
            <p className="text-xs text-slate-400 mt-1">
              Incoming connection requests will appear here.
            </p>
          </div>
        ) : (
          connectionRequests.map((req) => {
            const openUserProfile = () =>
              onOpenProfile({
                userId: req.senderId,
                displayName: req.displayName,
                username: req.username,
                avatar: req.avatar,
                bio: req.bio,
                isFriend: friendIds.includes(req.senderId),
                isOnline: req.isOnline,
                allowsOnlineStatus: req.allowsOnlineStatus,
                canDirectMessage: friendIds.includes(req.senderId)
              });

            return (
              <div
                key={req.id}
                className={`rounded-2xl p-3.5 border ${
                  themeMode === 'light'
                    ? 'bg-white border-slate-200'
                    : 'bg-[#151526] border-[#25253C]'
                }`}
              >
                <div className="flex items-center space-x-3">
                  <DmAvatar
                    name={req.displayName}
                    src={req.avatar}
                    size="md"
                    showOnlineRing={shouldShowDmOnlineRing(req.isOnline, req.allowsOnlineStatus)}
                    onClick={openUserProfile}
                  />
                  <div className="min-w-0 flex-1">
                    <button
                      type="button"
                      onClick={openUserProfile}
                      className="text-sm font-bold truncate hover:underline block text-left"
                    >
                      {req.displayName}
                    </button>
                    <div className="text-[11px] text-slate-400 truncate">
                      @{req.username} · {req.requestedAtLabel}
                    </div>
                  </div>
                </div>

                {req.introMessage && (
                  <p
                    className={`mt-2.5 text-xs line-clamp-2 ${
                      themeMode === 'light' ? 'text-slate-600' : 'text-slate-300'
                    }`}
                  >
                    "{req.introMessage}"
                  </p>
                )}

                <div className="mt-3 flex items-center space-x-2">
                  <button
                    type="button"
                    onClick={() => onAcceptRequest(req.id)}
                    className="flex-1 h-9 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end hover:brightness-95 text-wachy-on-accent text-xs font-semibold transition"
                  >
                    Accept
                  </button>
                  <button
                    type="button"
                    onClick={() => onDeclineRequest(req.id)}
                    className={`flex-1 h-9 rounded-xl border text-xs font-semibold transition ${
                      themeMode === 'light'
                        ? 'border-slate-200 hover:bg-slate-100 text-slate-700'
                        : 'border-[#2D2D48] hover:bg-white/5 text-slate-200'
                    }`}
                  >
                    Decline
                  </button>
                  <button
                    type="button"
                    onClick={() =>
                      setPendingBlockTarget({
                        userId: req.senderId,
                        displayName: req.displayName,
                        username: req.username
                      })
                    }
                    className="px-3 h-9 rounded-xl border border-rose-500/40 text-rose-500 hover:bg-rose-500/10 text-xs font-semibold transition"
                  >
                    Block
                  </button>
                </div>
              </div>
            );
          })
        )}
      </div>

      {pendingBlockTarget && (
        <BlockUserConfirmModal
          themeMode={themeMode}
          target={pendingBlockTarget}
          onCancel={() => setPendingBlockTarget(null)}
          onConfirmBlock={() => {
            onBlockUser(pendingBlockTarget.userId, pendingBlockTarget.username);
            setPendingBlockTarget(null);
          }}
        />
      )}
    </div>
  );
};

interface DmContactProfileModalProps {
  themeMode: 'dark' | 'light';
  profile: DmContactProfile;
  onDismiss: () => void;
  onMessage: (profile: DmContactProfile) => void;
  onBlock: (userId: string, username: string) => void;
}

export const DmContactProfileModal: React.FC<DmContactProfileModalProps> = ({
  themeMode,
  profile,
  onDismiss,
  onMessage,
  onBlock
}) => {
  const [confirmingBlock, setConfirmingBlock] = useState(false);
  const showRing = shouldShowDmOnlineRing(profile.isOnline, profile.allowsOnlineStatus);

  if (confirmingBlock) {
    return (
      <BlockUserConfirmModal
        themeMode={themeMode}
        target={{
          userId: profile.userId,
          displayName: profile.displayName,
          username: profile.username
        }}
        onCancel={() => setConfirmingBlock(false)}
        onConfirmBlock={() => {
          setConfirmingBlock(false);
          onBlock(profile.userId, profile.username);
        }}
      />
    );
  }

  return (
    <div
      onClick={onDismiss}
      className="absolute inset-0 bg-black/70 backdrop-blur-xs z-50 flex items-center justify-center p-4"
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl ${
          themeMode === 'light'
            ? 'bg-white border-slate-200 text-slate-900'
            : 'bg-[#151528] border-[#2A2A44] text-white'
        }`}
      >
        <div className="flex flex-col items-center text-center">
          <DmAvatar
            name={profile.displayName}
            src={profile.avatar}
            size="lg"
            showOnlineRing={showRing}
          />
          <h4 className="mt-3 text-base font-bold">{profile.displayName}</h4>
          <p className="text-xs font-medium text-wachy-accent-active">@{profile.username}</p>
        </div>

        <div
          className={`my-3.5 border-t pt-3 ${
            themeMode === 'light' ? 'border-slate-200' : 'border-[#25253E]'
          }`}
        >
          <p
            className={`text-xs leading-relaxed ${
              themeMode === 'light' ? 'text-slate-600' : 'text-slate-300'
            }`}
          >
            {profile.bio}
          </p>
          <div className="mt-3 flex items-center justify-between text-[11px]">
            <span className="text-slate-400">Connection</span>
            <span className="font-semibold">
              {profile.isFriend ? 'Friends' : 'Not connected'}
            </span>
          </div>
        </div>

        <div className="flex items-center space-x-2">
          <button
            type="button"
            onClick={() => setConfirmingBlock(true)}
            className="px-3.5 h-9 rounded-xl border border-rose-500/40 text-rose-500 hover:bg-rose-500/10 text-xs font-semibold transition"
          >
            Block
          </button>
          {profile.canDirectMessage || profile.isFriend ? (
            <button
              type="button"
              onClick={() => onMessage(profile)}
              className="flex-1 h-9 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end hover:brightness-95 text-wachy-on-accent text-xs font-semibold transition"
            >
              Message
            </button>
          ) : (
            <button
              type="button"
              onClick={onDismiss}
              className={`flex-1 h-9 rounded-xl text-xs font-semibold transition ${
                themeMode === 'light'
                  ? 'bg-slate-100 hover:bg-slate-200 text-slate-700'
                  : 'bg-white/10 hover:bg-white/15 text-slate-200'
              }`}
            >
              Close
            </button>
          )}
        </div>
      </div>
    </div>
  );
};
