import React, { useState } from 'react';
import {
  Ban,
  Bell,
  Check,
  ChevronRight,
  Clock,
  UserCheck,
  UserPlus,
  X
} from 'lucide-react';
import { ConnectionRequest } from '../types/dm';
import { RecentPersonInteraction } from '../types/recentPeople';
import { formatRecentTimeLabel } from '../utils/recentPeople';
import { BlockUserConfirmModal } from './DmChatViews';
import { WachyBottomNav, MainNavRoute } from './WachyBottomNav';
import { WachyRecentPeopleNavIcon } from './WachyNavIcons';

interface RecentPeopleScreenProps {
  themeMode: 'dark' | 'light';
  recentPeople: RecentPersonInteraction[];
  friendIds: string[];
  connectionRequests: ConnectionRequest[];
  outgoingRequestUserIds: string[];
  blockedUserIds: string[];
  blockedByUserIds?: string[];
  onOpenProfile: (person: RecentPersonInteraction) => void;
  onSendFriendRequest: (userId: string, displayName: string) => void;
  onAcceptRequest: (requestId: string) => void;
  onDeclineRequest: (requestId: string) => void;
  onRemoveRecentPerson: (userId: string) => void;
  onBlockUser: (userId: string, username: string) => void;
  onClearHistory: () => void;
  onNavigateNotifications: () => void;
  onNavigateRoute: (route: MainNavRoute) => void;
  onCreateParty: () => void;
}

const AVATAR_TONES = [
  'from-wachy-accent-active to-[#8E7DF8]',
  'from-[#00B894] to-[#00CEC9]',
  'from-[#0984E3] to-[#74B9FF]',
  'from-[#E17055] to-[#FAB1A0]',
  'from-[#D63031] to-[#FF7675]',
  'from-wachy-accent-active to-[#00CEC9]'
];

function avatarToneFor(userId: string): string {
  let hash = 0;
  for (let i = 0; i < userId.length; i++) {
    hash = (hash * 31 + userId.charCodeAt(i)) | 0;
  }
  return AVATAR_TONES[Math.abs(hash) % AVATAR_TONES.length];
}

/**
 * Custom dedicated History-with-Minus icon for "Remove from Recent People".
 * Visually distinct from the X icon used to decline friend requests.
 */
const HistoryMinusIcon: React.FC<{ className?: string }> = ({ className = 'w-4 h-4' }) => (
  <svg
    viewBox="0 0 24 24"
    fill="none"
    stroke="currentColor"
    strokeWidth={2}
    strokeLinecap="round"
    strokeLinejoin="round"
    className={className}
    aria-hidden="true"
  >
    <path d="M3 12a9 9 0 1 0 3-6.7L3 8" />
    <path d="M3 3v5h5" />
    <path d="M12 7v5l3 2" />
    <path d="M16 19h6" />
  </svg>
);

const RecentAvatar: React.FC<{
  person: RecentPersonInteraction;
  onClick: () => void;
}> = ({ person, onClick }) => {
  const [imgError, setImgError] = useState(false);

  return (
    <button
      type="button"
      onClick={onClick}
      className="w-11 h-11 rounded-full shrink-0 overflow-hidden focus:outline-none cursor-pointer active:scale-95 transition-transform"
      title={`Open ${person.displayName}'s profile`}
      aria-label={`Open ${person.displayName}'s profile`}
    >
      {person.avatarUrl && !imgError ? (
        <img
          src={person.avatarUrl}
          alt={person.displayName}
          referrerPolicy="no-referrer"
          onError={() => setImgError(true)}
          className="w-full h-full object-cover"
        />
      ) : (
        <div
          className={`w-full h-full bg-gradient-to-br ${avatarToneFor(
            person.userId
          )} flex items-center justify-center text-white font-bold text-sm`}
        >
          {person.displayName.charAt(0).toUpperCase()}
        </div>
      )}
    </button>
  );
};

export const RecentPeopleScreen: React.FC<RecentPeopleScreenProps> = ({
  themeMode,
  recentPeople,
  friendIds,
  connectionRequests,
  outgoingRequestUserIds,
  blockedUserIds,
  blockedByUserIds = [],
  onOpenProfile,
  onSendFriendRequest,
  onAcceptRequest,
  onDeclineRequest,
  onRemoveRecentPerson,
  onBlockUser,
  onClearHistory,
  onNavigateNotifications,
  onNavigateRoute,
  onCreateParty
}) => {
  const [pendingRemoveTarget, setPendingRemoveTarget] =
    useState<RecentPersonInteraction | null>(null);
  const [pendingBlockTarget, setPendingBlockTarget] =
    useState<RecentPersonInteraction | null>(null);

  return (
    <div
      className={`flex-1 flex flex-col justify-between relative select-none h-full min-h-[100dvh] overflow-hidden ${
        themeMode === 'light' ? 'bg-[#F8F9FD] text-slate-900' : 'bg-[#0E0E12] text-white'
      }`}
    >
      {/* Top App Bar */}
      <header
        className={`px-4 py-3 border-b flex items-center justify-between shrink-0 ${
          themeMode === 'light'
            ? 'bg-white border-slate-200 text-slate-900'
            : 'bg-[#141424] border-[#222238] text-white'
        }`}
      >
        <div>
          <h3 className="text-sm font-bold tracking-tight">Recent People</h3>
          <p className={`text-[10.5px] ${themeMode === 'light' ? 'text-slate-500' : 'text-slate-400'}`}>
            Random room interactions
          </p>
        </div>

        <div className="flex items-center space-x-1.5">
          {recentPeople.length > 0 && (
            <button
              type="button"
              onClick={onClearHistory}
              className="px-2.5 py-1 rounded-lg text-[11px] font-semibold text-wachy-accent-active dark:text-wachy-accent-light hover:bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10 transition whitespace-nowrap cursor-pointer"
            >
              Clear
            </button>
          )}
          <button
            type="button"
            onClick={onNavigateNotifications}
            className={`w-8 h-8 rounded-xl flex items-center justify-center transition cursor-pointer ${
              themeMode === 'light'
                ? 'hover:bg-slate-100 text-slate-600'
                : 'hover:bg-white/10 text-slate-300'
            }`}
            title="Notifications"
            aria-label="Notifications"
          >
            <Bell className="w-4 h-4" />
          </button>
        </div>
      </header>

      {/* Scrollable Body */}
      <div className="flex-1 overflow-y-auto custom-scrollbar px-3.5 pt-3 pb-28">
        {recentPeople.length === 0 ? (
          <div className="h-full min-h-[380px] flex flex-col items-center justify-center px-6 text-center">
            <div className="w-16 h-16 rounded-full bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/12 text-wachy-accent-active dark:text-wachy-accent-light flex items-center justify-center mb-3.5">
              <WachyRecentPeopleNavIcon selected={false} className="w-7 h-7" />
            </div>
            <h4 className="text-sm font-bold mb-1">No recent interactions yet</h4>
            <p
              className={`text-xs max-w-[260px] leading-relaxed ${
                themeMode === 'light' ? 'text-slate-500' : 'text-slate-400'
              }`}
            >
              People you interact with in random rooms will appear here. Simply entering a room will not add someone.
            </p>
          </div>
        ) : (
          <div className="space-y-2.5">
            <div
              className={`px-1 text-[11px] font-medium ${
                themeMode === 'light' ? 'text-slate-500' : 'text-slate-400'
              }`}
            >
              {recentPeople.length} recent {recentPeople.length === 1 ? 'profile' : 'profiles'} · Up to 100 saved
            </div>

            {recentPeople.map((person) => {
              const isBlocked =
                blockedUserIds.includes(person.userId) ||
                blockedByUserIds.includes(person.userId);
              const isFriend = !isBlocked && friendIds.includes(person.userId);
              const incomingReq =
                !isBlocked && !isFriend
                  ? connectionRequests.find((r) => r.senderId === person.userId)
                  : undefined;
              const isOutgoingRequested =
                !isBlocked &&
                !isFriend &&
                !incomingReq &&
                outgoingRequestUserIds.includes(person.userId);

              return (
                <div
                  key={person.userId}
                  className={`p-3 rounded-2xl border space-y-2.5 transition ${
                    themeMode === 'light'
                      ? 'bg-white border-slate-200/80 shadow-xs'
                      : 'bg-[#151524] border-[#242438]'
                  }`}
                >
                  {/* Top Identity Row (only Avatar, Name, and Profile chevron open Profile) */}
                  <div className="flex items-center space-x-3">
                    <RecentAvatar person={person} onClick={() => onOpenProfile(person)} />

                    <div className="min-w-0 flex-1">
                      <button
                        type="button"
                        onClick={() => onOpenProfile(person)}
                        className="text-xs font-bold truncate hover:text-wachy-accent-active dark:hover:text-wachy-accent-light transition-colors cursor-pointer text-left block max-w-full"
                      >
                        {person.displayName}
                      </button>

                      <div className="text-[10.5px] text-[#00CEC9] font-medium truncate">
                        @{person.username}
                      </div>

                      <div
                        className={`text-[11px] truncate mt-0.5 ${
                          themeMode === 'light' ? 'text-slate-500' : 'text-slate-400'
                        }`}
                      >
                        {person.lastInteractionText} · {formatRecentTimeLabel(person.lastInteractedAtMs)}
                      </div>
                    </div>

                    <button
                      type="button"
                      onClick={() => onOpenProfile(person)}
                      className={`w-9 h-9 rounded-full flex items-center justify-center shrink-0 transition cursor-pointer ${
                        themeMode === 'light'
                          ? 'hover:bg-slate-100 text-slate-400'
                          : 'hover:bg-white/10 text-slate-500'
                      }`}
                      title={`View ${person.displayName} profile`}
                      aria-label={`View ${person.displayName} profile`}
                    >
                      <ChevronRight className="w-4 h-4" />
                    </button>
                  </div>

                  {/* Independent Relationship + History Remove + Block Action Strip */}
                  <div
                    className={`pt-2 border-t flex items-center justify-between gap-2 ${
                      themeMode === 'light' ? 'border-slate-100' : 'border-white/10'
                    }`}
                  >
                    {/* Left: Context-Sensitive Unified Relationship Action / Status */}
                    <div className="flex items-center space-x-1.5 min-w-0">
                      {isBlocked ? (
                        <span className="inline-flex items-center px-2.5 py-1.5 rounded-xl bg-rose-500/10 text-rose-500 text-[11px] font-semibold">
                          Blocked
                        </span>
                      ) : isFriend ? (
                        <span
                          className="inline-flex items-center space-x-1 px-2.5 py-1.5 rounded-xl bg-emerald-500/12 text-emerald-500 text-[11px] font-bold"
                          aria-label="Already Friends"
                        >
                          <UserCheck className="w-3.5 h-3.5 shrink-0" />
                          <span>Friends</span>
                        </span>
                      ) : incomingReq ? (
                        <>
                          <button
                            type="button"
                            onClick={() => onAcceptRequest(incomingReq.id)}
                            title="Accept friend request"
                            aria-label={`Accept friend request from ${person.displayName}`}
                            className="min-h-[36px] px-2.5 py-1.5 rounded-xl bg-emerald-500 hover:bg-emerald-600 text-white text-[11px] font-bold inline-flex items-center space-x-1 whitespace-nowrap cursor-pointer transition active:scale-95"
                          >
                            <Check className="w-3.5 h-3.5 shrink-0" />
                            <span>Accept</span>
                          </button>

                          <button
                            type="button"
                            onClick={() => onDeclineRequest(incomingReq.id)}
                            title="Decline friend request"
                            aria-label={`Decline friend request from ${person.displayName}`}
                            className={`min-h-[36px] px-2.5 py-1.5 rounded-xl border text-[11px] font-semibold inline-flex items-center space-x-1 whitespace-nowrap cursor-pointer transition active:scale-95 ${
                              themeMode === 'light'
                                ? 'bg-slate-50 border-slate-200 text-slate-700 hover:bg-slate-100'
                                : 'bg-white/5 border-white/15 text-slate-200 hover:bg-white/10'
                            }`}
                          >
                            <X className="w-3.5 h-3.5 shrink-0" />
                            <span>Decline</span>
                          </button>
                        </>
                      ) : isOutgoingRequested ? (
                        <span
                          className="inline-flex items-center space-x-1 px-2.5 py-1.5 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/15 text-wachy-accent-active dark:text-wachy-accent-light text-[11px] font-bold"
                          aria-label="Friend request sent"
                        >
                          <Clock className="w-3.5 h-3.5 shrink-0" />
                          <span>Requested</span>
                        </span>
                      ) : (
                        <button
                          type="button"
                          onClick={() => onSendFriendRequest(person.userId, person.displayName)}
                          title="Send friend request"
                          aria-label={`Add ${person.displayName} as friend`}
                          className="min-h-[36px] px-2.5 py-1.5 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/12 hover:bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/20 border border-wachy-accent-active/30 text-wachy-accent-active dark:text-wachy-accent-light text-[11px] font-bold inline-flex items-center space-x-1 whitespace-nowrap cursor-pointer transition active:scale-95"
                        >
                          <UserPlus className="w-3.5 h-3.5 shrink-0" />
                          <span>Add Friend</span>
                        </button>
                      )}
                    </div>

                    {/* Right: Separate Remove from Recent People (History-Minus) & Block (Prohibited) */}
                    <div className="flex items-center space-x-1.5 shrink-0">
                      <button
                        type="button"
                        onClick={() => setPendingRemoveTarget(person)}
                        title="Remove from Recent People"
                        aria-label={`Remove ${person.displayName} from Recent People`}
                        className={`w-9 h-9 rounded-xl flex items-center justify-center transition cursor-pointer ${
                          themeMode === 'light'
                            ? 'bg-slate-100 hover:bg-slate-200 text-slate-600'
                            : 'bg-white/5 hover:bg-white/10 text-slate-300'
                        }`}
                      >
                        <HistoryMinusIcon className="w-4 h-4" />
                      </button>

                      {!isBlocked && (
                        <button
                          type="button"
                          onClick={() => setPendingBlockTarget(person)}
                          title="Block user"
                          aria-label={`Block ${person.displayName}`}
                          className="w-9 h-9 rounded-xl bg-rose-500/10 hover:bg-rose-500/20 text-rose-500 flex items-center justify-center transition cursor-pointer"
                        >
                          <Ban className="w-4 h-4" />
                        </button>
                      )}
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>

      {/* Bottom Navigation Bar (5-slot symmetric) */}
      <WachyBottomNav
        currentRoute="recent_people"
        themeMode={themeMode}
        onNavigate={(route) => {
          if (route !== 'recent_people') onNavigateRoute(route);
        }}
        onCreateParty={onCreateParty}
      />

      {/* Confirm Remove from Recent People (history-only removal) */}
      {pendingRemoveTarget && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <div
            className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl space-y-3 ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 text-slate-900'
                : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <div className="flex items-center space-x-2">
              <div className="w-8 h-8 rounded-full bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/15 text-wachy-accent-active flex items-center justify-center shrink-0">
                <HistoryMinusIcon className="w-4 h-4" />
              </div>
              <h4 className="text-sm font-bold">Remove from Recent People?</h4>
            </div>
            <p className={`text-xs leading-relaxed ${themeMode === 'light' ? 'text-slate-600' : 'text-slate-400'}`}>
              Only removes <span className={`font-semibold ${themeMode === 'light' ? 'text-slate-900' : 'text-white'}`}>{pendingRemoveTarget.displayName}</span> from your Recent People history. Existing friendships, DMs, and friend requests remain untouched.
            </p>
            <div className="flex space-x-2 pt-1">
              <button
                type="button"
                onClick={() => setPendingRemoveTarget(null)}
                className="flex-1 h-10 rounded-xl text-xs font-semibold text-slate-400 cursor-pointer"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => {
                  onRemoveRecentPerson(pendingRemoveTarget.userId);
                  setPendingRemoveTarget(null);
                }}
                className="flex-1 h-10 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end hover:brightness-95 text-wachy-on-accent text-xs font-bold cursor-pointer"
              >
                Remove
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Explicit Block User Confirmation */}
      {pendingBlockTarget && (
        <BlockUserConfirmModal
          themeMode={themeMode}
          target={{
            userId: pendingBlockTarget.userId,
            displayName: pendingBlockTarget.displayName,
            username: pendingBlockTarget.username
          }}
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
