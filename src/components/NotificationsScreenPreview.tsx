import React, { useMemo, useState } from 'react';
import {
  ArrowLeft,
  Bell,
  Check,
  Gavel,
  Shield,
  Trash2,
  Tv,
  UserPlus
} from 'lucide-react';
import { NotificationCategory, WachyNotification } from '../types/notification';
import { ModerationActionRecord, ModerationAppeal } from '../types/systemMessage';
import { mockModerationRepository } from '../utils/moderationRepository';
import { mockNotificationRepository } from '../utils/notificationRepository';
import { AppealStatusPill, ModerationAppealModal } from './ModerationAppealModal';

interface NotificationsScreenPreviewProps {
  themeMode: 'dark' | 'light';
  onNavigateBack: () => void;
  onShowToast: (msg: string) => void;
}

const CATEGORY_TABS: Array<{ id: NotificationCategory | 'All'; label: string }> = [
  { id: 'All', label: 'All' },
  { id: 'Security', label: 'Security' },
  { id: 'Invitations', label: 'Invitations' },
  { id: 'Friend Requests', label: 'Friend Requests' }
];

function getCategoryStyle(category: NotificationCategory) {
  switch (category) {
    case 'Security':
      return {
        accent: 'text-rose-400',
        bg: 'bg-rose-500/15',
        border: 'border-rose-500/35',
        dot: 'bg-rose-400',
        pill: 'bg-rose-500/15 text-rose-400',
        tabActive: 'bg-rose-500 text-white border-rose-500'
      };
    case 'Invitations':
      return {
        accent: 'text-violet-400',
        bg: 'bg-violet-500/15',
        border: 'border-violet-500/35',
        dot: 'bg-violet-400',
        pill: 'bg-violet-500/15 text-violet-400',
        tabActive: 'bg-violet-500 text-white border-violet-500'
      };
    case 'Friend Requests':
      return {
        accent: 'text-teal-400',
        bg: 'bg-teal-500/15',
        border: 'border-teal-500/35',
        dot: 'bg-teal-400',
        pill: 'bg-teal-500/15 text-teal-400',
        tabActive: 'bg-teal-500 text-white border-teal-500'
      };
  }
}

function formatRelativeTime(timestampMs: number): string {
  const diff = Math.max(0, Date.now() - timestampMs);
  const mins = Math.floor(diff / 60_000);
  const hours = Math.floor(mins / 60);
  const days = Math.floor(hours / 24);
  if (days > 0) return `${days}d ago`;
  if (hours > 0) return `${hours}h ago`;
  if (mins > 0) return `${mins}m ago`;
  return 'Just now';
}

export const NotificationsScreenPreview: React.FC<NotificationsScreenPreviewProps> = ({
  themeMode,
  onNavigateBack,
  onShowToast
}) => {
  const [items, setItems] = useState<WachyNotification[]>(() =>
    mockNotificationRepository.loadNotifications()
  );
  const [appeals, setAppeals] = useState<ModerationAppeal[]>(() =>
    mockModerationRepository.getAppeals()
  );
  const [activeTab, setActiveTab] = useState<NotificationCategory | 'All'>('All');
  const [pendingDelete, setPendingDelete] = useState<WachyNotification | null>(null);
  const [activeAppealAction, setActiveAppealAction] = useState<ModerationActionRecord | null>(null);
  const [isSubmittingAppeal, setIsSubmittingAppeal] = useState(false);
  const [appealError, setAppealError] = useState<string | null>(null);
  const [appealConfirmation, setAppealConfirmation] = useState<string | null>(null);

  const actionsMap = useMemo(() => {
    const map = new Map<string, ModerationActionRecord>();
    mockModerationRepository.getActions().forEach((a) => map.set(a.id, a));
    return map;
  }, []);

  const latestAppealsMap = useMemo(() => {
    const map = new Map<string, ModerationAppeal>();
    [...appeals]
      .sort((a, b) => b.submittedAtMs - a.submittedAtMs)
      .forEach((a) => {
        if (!map.has(a.moderationActionId)) map.set(a.moderationActionId, a);
      });
    return map;
  }, [appeals]);

  const filtered = useMemo(
    () => (activeTab === 'All' ? items : items.filter((n) => n.category === activeTab)),
    [items, activeTab]
  );

  const unreadCount = (cat: NotificationCategory | 'All') =>
    items.filter((n) => !n.isRead && (cat === 'All' || n.category === cat)).length;

  const handleMarkRead = (id: string) => {
    setItems(mockNotificationRepository.markAsRead(id));
  };

  const handleMarkAllRead = () => {
    const target = activeTab === 'All' ? undefined : activeTab;
    setItems(mockNotificationRepository.markAllAsRead(target));
    onShowToast(
      activeTab === 'All'
        ? 'All notifications marked as read'
        : `All ${activeTab} notifications marked as read`
    );
  };

  const handleConfirmDeleteSecurity = () => {
    if (!pendingDelete) return;
    const res = mockNotificationRepository.deleteSecurityFromFeed(pendingDelete.id);
    if (res.ok) {
      setItems(res.items);
      onShowToast('Removed from feed. Protected audit records remain intact.');
    } else if (res.error) {
      onShowToast(res.error);
    }
    setPendingDelete(null);
  };

  const handleSubmitAppeal = async (explanation: string) => {
    if (!activeAppealAction || isSubmittingAppeal) return;
    setIsSubmittingAppeal(true);
    setAppealError(null);
    setAppealConfirmation(null);

    const res = await mockModerationRepository.submitAppeal(activeAppealAction.id, explanation);
    setIsSubmittingAppeal(false);
    if (res.ok) {
      setAppeals(mockModerationRepository.getAppeals());
      setAppealConfirmation(
        'Appeal submitted (Pending Review). Saved locally in preview mode until Supabase connects; final decisions are made strictly by the Wachy Team.'
      );
    } else {
      setAppealError(res.error);
    }
  };

  return (
    <div className="flex-1 flex flex-col justify-between relative select-none h-full overflow-hidden">
      {/* Top App Bar */}
      <div
        className={`px-4 py-3 border-b flex items-center justify-between shrink-0 ${
          themeMode === 'light' ? 'bg-white border-slate-200' : 'bg-[#141424] border-[#222238]'
        }`}
      >
        <div className="flex items-center space-x-2.5">
          <button
            type="button"
            onClick={onNavigateBack}
            className={`w-8 h-8 rounded-full flex items-center justify-center transition ${
              themeMode === 'light'
                ? 'hover:bg-slate-100 text-slate-700'
                : 'hover:bg-white/10 text-slate-300'
            }`}
            title="Back to Home"
          >
            <ArrowLeft className="w-4 h-4" />
          </button>
          <div>
            <div className="flex items-center space-x-1.5">
              <h3 className="text-sm font-bold tracking-tight">Notifications</h3>
              {unreadCount('All') > 0 && (
                <span className="px-1.5 py-0.5 rounded-full bg-wachy-accent-active text-wachy-on-accent text-[9px] font-bold">
                  {unreadCount('All')}
                </span>
              )}
            </div>
            <p
              className={`text-[10px] ${
                themeMode === 'light' ? 'text-slate-500' : 'text-slate-400'
              }`}
            >
              Security, Invitations & Friend Requests
            </p>
          </div>
        </div>

        {unreadCount(activeTab) > 0 && (
          <button
            type="button"
            onClick={handleMarkAllRead}
            className="text-[11px] font-semibold text-wachy-accent-active hover:underline"
          >
            Mark Read
          </button>
        )}
      </div>

      {/* Category Filter Tabs */}
      <div className="px-3 py-2 flex items-center space-x-1.5 overflow-x-auto no-scrollbar shrink-0">
        {CATEGORY_TABS.map((tab) => {
          const isSelected = activeTab === tab.id;
          const count = unreadCount(tab.id);
          const activeClass =
            tab.id === 'All'
              ? 'bg-wachy-accent-active text-wachy-on-accent border-wachy-accent-active'
              : getCategoryStyle(tab.id).tabActive;
          return (
            <button
              key={tab.id}
              type="button"
              onClick={() => setActiveTab(tab.id)}
              className={`px-2.5 py-1.5 rounded-full border text-[10px] font-bold flex items-center space-x-1.5 whitespace-nowrap transition ${
                isSelected
                  ? activeClass
                  : themeMode === 'light'
                  ? 'bg-slate-100 border-slate-200 text-slate-700'
                  : 'bg-[#1A1A2E] border-[#292944] text-slate-300'
              }`}
            >
              <span>{tab.label}</span>
              {count > 0 && (
                <span
                  className={`px-1.5 rounded-full text-[9px] ${
                    isSelected ? 'bg-white/25 text-white' : 'bg-white/10 text-slate-300'
                  }`}
                >
                  {count}
                </span>
              )}
            </button>
          );
        })}
      </div>

      {/* Preview Mode Notice */}
      {!mockNotificationRepository.isBackendConnected && (
        <div className="px-3 pb-1 shrink-0">
          <div
            className={`text-[10px] px-2.5 py-1.5 rounded-lg ${
              themeMode === 'light'
                ? 'bg-slate-100 text-slate-600'
                : 'bg-white/[0.04] text-slate-400'
            }`}
          >
            Preview data • Real-time sync & audit logs connect once Supabase backend setup is complete.
          </div>
        </div>
      )}

      {/* Notification Cards */}
      <div className="flex-1 overflow-y-auto p-3 space-y-2.5 custom-scrollbar">
        {filtered.length === 0 ? (
          <div className="flex flex-col items-center justify-center h-full text-center p-6">
            <div className="w-14 h-14 rounded-full bg-wachy-accent/12 flex items-center justify-center mb-3 text-wachy-accent-active">
              <Bell className="w-7 h-7" />
            </div>
            <h4 className="text-sm font-bold mb-1">
              {activeTab === 'All' ? "You're All Caught Up" : `No ${activeTab} Alerts`}
            </h4>
            <p className="text-[11px] text-slate-400 max-w-xs leading-relaxed">
              In-app notifications stay here without interrupting your watch parties with popups.
            </p>
          </div>
        ) : (
          filtered.map((n) => {
            const st = getCategoryStyle(n.category);
            const modAction = n.moderationActionId ? actionsMap.get(n.moderationActionId) : undefined;
            const latestAppeal = n.moderationActionId
              ? latestAppealsMap.get(n.moderationActionId)
              : undefined;
            const Icon = modAction
              ? Gavel
              : n.category === 'Security'
              ? Shield
              : n.category === 'Invitations'
              ? Tv
              : UserPlus;

            return (
              <div
                key={n.id}
                onClick={() => {
                  if (!n.isRead) handleMarkRead(n.id);
                }}
                className={`rounded-2xl p-3 border transition cursor-pointer ${
                  !n.isRead
                    ? `${st.border} ${themeMode === 'light' ? 'bg-white shadow-xs' : 'bg-white/[0.04]'}`
                    : themeMode === 'light'
                    ? 'bg-white border-slate-200'
                    : 'bg-[#151526] border-[#25253C]'
                }`}
              >
                <div className="flex items-start space-x-2.5">
                  <div
                    className={`w-9 h-9 rounded-xl ${st.bg} ${st.accent} flex items-center justify-center shrink-0`}
                  >
                    <Icon className="w-4 h-4" />
                  </div>
                  <div className="flex-1 min-w-0">
                    <div className="flex items-center justify-between gap-2 mb-1">
                      <span className={`text-[9px] px-1.5 py-0.5 rounded font-bold ${st.pill}`}>
                        {n.category}
                      </span>
                      <div className="flex items-center space-x-1.5 shrink-0">
                        {!n.isRead && <span className={`w-2 h-2 rounded-full ${st.dot}`} />}
                        <span className="text-[10px] text-slate-400">
                          {formatRelativeTime(n.timestampMs)}
                        </span>
                      </div>
                    </div>
                    <h4 className="text-xs font-bold leading-snug">{n.title}</h4>
                    <p
                      className={`text-[11px] leading-relaxed mt-0.5 ${
                        themeMode === 'light' ? 'text-slate-600' : 'text-slate-300'
                      }`}
                    >
                      {n.description}
                    </p>
                  </div>
                </div>

                {/* Card Footer */}
                <div className="flex items-center justify-between mt-2.5 pt-2 border-t border-white/5">
                  <div className="flex items-center space-x-2">
                    {latestAppeal && <AppealStatusPill status={latestAppeal.status} />}
                    {!n.isRead && (
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          handleMarkRead(n.id);
                        }}
                        className="text-[10px] font-semibold text-wachy-accent-active flex items-center space-x-1 hover:underline"
                      >
                        <Check className="w-3 h-3" />
                        <span>Mark Read</span>
                      </button>
                    )}
                  </div>

                  <div className="flex items-center space-x-1.5">
                    {modAction && modAction.appealEligible && (
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          if (!n.isRead) handleMarkRead(n.id);
                          setAppealError(null);
                          setAppealConfirmation(null);
                          setActiveAppealAction(modAction);
                        }}
                        className="px-2.5 py-1 rounded-lg border border-rose-500/45 text-[10px] font-bold text-rose-400 hover:bg-rose-500/10 transition"
                      >
                        {latestAppeal?.status === 'pending'
                          ? 'View Appeal'
                          : latestAppeal
                          ? 'Appeal Details'
                          : 'Appeal'}
                      </button>
                    )}
                    {n.category === 'Security' && (
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          setPendingDelete(n);
                        }}
                        className="w-7 h-7 rounded-lg flex items-center justify-center text-slate-400 hover:text-rose-400 hover:bg-rose-500/10 transition"
                        title="Delete security alert from feed"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    )}
                  </div>
                </div>
              </div>
            );
          })
        )}
      </div>

      {/* Delete Security Alert Confirmation */}
      {pendingDelete && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <div
            className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 text-slate-900'
                : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <h4 className="text-sm font-bold mb-1.5">Delete Security Alert?</h4>
            <p className="text-[11px] text-slate-400 leading-relaxed mb-4">
              "{pendingDelete.title}" will be permanently removed from your visible notification
              feed. Protected security audit records remain securely preserved server-side and are
              not deleted.
            </p>
            <div className="flex flex-col space-y-2">
              <button
                type="button"
                onClick={handleConfirmDeleteSecurity}
                className="w-full h-10 rounded-xl bg-rose-500 hover:bg-rose-600 text-white text-xs font-bold transition"
              >
                Delete from Feed
              </button>
              <button
                type="button"
                onClick={() => setPendingDelete(null)}
                className="w-full h-9 rounded-xl text-xs text-slate-400 hover:bg-white/5"
              >
                Cancel
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Appeal Modal */}
      {activeAppealAction && (
        <ModerationAppealModal
          themeMode={themeMode}
          action={activeAppealAction}
          existingAppeal={latestAppealsMap.get(activeAppealAction.id)}
          isSubmitting={isSubmittingAppeal}
          errorMessage={appealError}
          confirmationMessage={appealConfirmation}
          onSubmitAppeal={handleSubmitAppeal}
          onClose={() => {
            setActiveAppealAction(null);
            setAppealError(null);
            setAppealConfirmation(null);
          }}
        />
      )}
    </div>
  );
};
