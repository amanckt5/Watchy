import React, { useState, useEffect, useMemo } from 'react';
import { ArrowLeft, Bell, X } from 'lucide-react';
import {
  ModerationActionRecord,
  ModerationAppeal,
  SystemMessage,
  SystemMessageCategory
} from '../types/systemMessage';
import {
  INITIAL_SYSTEM_MESSAGES,
  getStoredReadStates,
  saveStoredReadState,
  saveAllReadStates
} from '../utils/systemMessageRepository';
import { mockModerationRepository } from '../utils/moderationRepository';
import {
  AppealStatusPill,
  DurationPill,
  ModerationAppealModal
} from './ModerationAppealModal';

interface SystemMessagesScreenProps {
  themeMode: 'dark' | 'light';
  onNavigateBack: () => void;
  onShowToast: (msg: string) => void;
}

export const SystemMessagesScreen: React.FC<SystemMessagesScreenProps> = ({
  themeMode,
  onNavigateBack,
  onShowToast
}) => {
  const [messages, setMessages] = useState<SystemMessage[]>([]);
  const [appeals, setAppeals] = useState<ModerationAppeal[]>(() =>
    mockModerationRepository.getAppeals()
  );
  const [selectedMessage, setSelectedMessage] = useState<SystemMessage | null>(null);
  const [activeAppealAction, setActiveAppealAction] = useState<ModerationActionRecord | null>(null);
  const [isSubmittingAppeal, setIsSubmittingAppeal] = useState(false);
  const [appealError, setAppealError] = useState<string | null>(null);
  const [appealConfirmation, setAppealConfirmation] = useState<string | null>(null);

  useEffect(() => {
    const readStates = getStoredReadStates();
    const loaded = INITIAL_SYSTEM_MESSAGES.map((m) => ({
      ...m,
      isRead: readStates[m.id] !== undefined ? readStates[m.id] : m.isRead
    }));
    setMessages(loaded);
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

  const unreadCount = messages.filter((m) => !m.isRead).length;

  const handleMarkAsRead = (id: string) => {
    saveStoredReadState(id, true);
    setMessages((prev) => prev.map((m) => (m.id === id ? { ...m, isRead: true } : m)));
  };

  const handleMarkAllRead = () => {
    saveAllReadStates(messages);
    setMessages((prev) => prev.map((m) => ({ ...m, isRead: true })));
    onShowToast('All system messages marked as read');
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

  const getCategoryBadgeStyle = (category: SystemMessageCategory) => {
    switch (category) {
      case 'Information':
        return 'bg-blue-500/15 text-blue-400 border-blue-500/30';
      case 'Important':
        return 'bg-orange-500/15 text-orange-400 border-orange-500/30';
      case 'Maintenance':
        return 'bg-amber-500/15 text-amber-400 border-amber-500/30';
      case 'Emergency':
        return 'bg-rose-500/15 text-rose-400 border-rose-500/30';
      case 'Update Announcement':
        return 'bg-teal-500/15 text-teal-400 border-teal-500/30';
      case 'Moderation':
        return 'bg-rose-500/20 text-rose-400 border-rose-500/35';
      default:
        return 'bg-slate-500/15 text-slate-400 border-slate-500/30';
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
            onClick={onNavigateBack}
            className={`w-8 h-8 rounded-full flex items-center justify-center transition ${
              themeMode === 'light'
                ? 'hover:bg-slate-100 text-slate-700'
                : 'hover:bg-white/10 text-slate-300'
            }`}
            title="Back"
          >
            <ArrowLeft className="w-4 h-4" />
          </button>
          <div>
            <div className="flex items-center space-x-2">
              <h3 className="text-sm font-bold tracking-tight">Wachy Messages</h3>
              {unreadCount > 0 && (
                <span className="px-1.5 py-0.5 rounded-full bg-wachy-accent-active text-wachy-on-accent text-[9px] font-bold">
                  {unreadCount}
                </span>
              )}
            </div>
            <p
              className={`text-[10px] ${
                themeMode === 'light' ? 'text-slate-500' : 'text-slate-400'
              }`}
            >
              Official Wachy Team announcements & notices
            </p>
          </div>
        </div>

        {unreadCount > 0 && (
          <button
            onClick={handleMarkAllRead}
            className="text-[11px] font-semibold text-wachy-accent-active hover:underline"
          >
            Mark All Read
          </button>
        )}
      </div>

      {/* Message List */}
      <div className="flex-1 overflow-y-auto p-3.5 space-y-3 custom-scrollbar">
        {messages.length === 0 ? (
          <div className="flex flex-col items-center justify-center h-full text-center p-6">
            <div className="w-14 h-14 rounded-2xl bg-wachy-accent/10 flex items-center justify-center text-wachy-accent-active mb-3">
              <Bell className="w-6 h-6" />
            </div>
            <h4 className="text-xs font-bold mb-1">No System Messages</h4>
            <p className="text-[11px] text-slate-400 max-w-xs">
              Official updates and team broadcasts will appear here.
            </p>
          </div>
        ) : (
          messages.map((msg) => {
            const modAction = msg.moderationAction;
            const latestAppeal = modAction ? latestAppealsMap.get(modAction.id) : undefined;
            return (
              <div
                key={msg.id}
                onClick={() => {
                  setSelectedMessage(msg);
                  if (!msg.isRead) handleMarkAsRead(msg.id);
                }}
                className={`rounded-2xl p-4 border transition cursor-pointer ${
                  !msg.isRead
                    ? themeMode === 'light'
                      ? 'bg-wachy-accent/5 border-wachy-accent/30 shadow-xs'
                      : 'bg-white/[0.04] border-wachy-accent-dark/30 shadow-xs'
                    : themeMode === 'light'
                    ? 'bg-white border-slate-200'
                    : 'bg-[#151526] border-[#25253C]'
                }`}
              >
                <div className="flex items-center justify-between mb-2">
                  <span
                    className={`text-[10px] px-2 py-0.5 rounded-md font-bold border ${getCategoryBadgeStyle(
                      msg.category
                    )}`}
                  >
                    {msg.category}
                  </span>
                  <div className="flex items-center space-x-2">
                    {(msg.priority === 'high' || msg.priority === 'critical') && (
                      <span className="text-[9px] px-1.5 py-0.5 rounded bg-rose-500/20 text-rose-400 font-bold">
                        Priority
                      </span>
                    )}
                    {!msg.isRead && (
                      <span className="w-2 h-2 rounded-full bg-wachy-accent-active" />
                    )}
                    <span className="text-[10px] text-slate-400">
                      {new Date(msg.timestampMs).toLocaleDateString()}
                    </span>
                  </div>
                </div>
                <h4 className="text-xs font-bold mb-1">{msg.title}</h4>
                <p
                  className={`text-[11px] whitespace-pre-line ${
                    modAction ? 'line-clamp-4' : 'line-clamp-2'
                  } leading-relaxed ${
                    themeMode === 'light' ? 'text-slate-600' : 'text-slate-300'
                  }`}
                >
                  {msg.body}
                </p>

                {modAction && (
                  <div className="flex items-center justify-between mt-3 pt-2.5 border-t border-white/10">
                    <div className="flex items-center space-x-1.5">
                      <DurationPill isPermanent={modAction.isPermanent || !modAction.expiryDateMs} />
                      {latestAppeal && <AppealStatusPill status={latestAppeal.status} />}
                    </div>
                    {modAction.appealEligible && (
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          if (!msg.isRead) handleMarkAsRead(msg.id);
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
                  </div>
                )}
              </div>
            );
          })
        )}
      </div>

      {/* Message Details Modal */}
      {selectedMessage && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <div
            className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl flex flex-col max-h-[85%] ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 text-slate-900'
                : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <div className="flex items-start justify-between mb-3">
              <span
                className={`text-[10px] px-2.5 py-0.5 rounded-md font-bold border ${getCategoryBadgeStyle(
                  selectedMessage.category
                )}`}
              >
                {selectedMessage.category}
              </span>
              <button
                onClick={() => setSelectedMessage(null)}
                className="w-7 h-7 rounded-full flex items-center justify-center hover:bg-white/10 text-slate-400 transition"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <h3 className="text-sm font-bold mb-1">{selectedMessage.title}</h3>
            <p className="text-[10px] text-[#00CEC9] font-semibold mb-3">
              From: {selectedMessage.sender} · {new Date(selectedMessage.timestampMs).toLocaleString()}
            </p>

            <div className="flex-1 overflow-y-auto custom-scrollbar pr-1 mb-4 space-y-2.5">
              <p
                className={`text-xs whitespace-pre-line leading-relaxed ${
                  themeMode === 'light' ? 'text-slate-700' : 'text-slate-300'
                }`}
              >
                {selectedMessage.body}
              </p>
              {selectedMessage.moderationAction && (
                <div className="pt-2 border-t border-white/10 space-y-1.5">
                  <div className="flex items-center space-x-1.5">
                    <DurationPill
                      isPermanent={
                        selectedMessage.moderationAction.isPermanent ||
                        !selectedMessage.moderationAction.expiryDateMs
                      }
                    />
                    {latestAppealsMap.get(selectedMessage.moderationAction.id) && (
                      <AppealStatusPill
                        status={latestAppealsMap.get(selectedMessage.moderationAction.id)!.status}
                      />
                    )}
                  </div>
                  {(selectedMessage.moderationAction.isPermanent ||
                    !selectedMessage.moderationAction.expiryDateMs) && (
                    <p className="text-[10px] text-rose-400 font-semibold">
                      This restriction has no automatic expiry.
                    </p>
                  )}
                </div>
              )}
            </div>

            <div className="flex space-x-2">
              {selectedMessage.moderationAction?.appealEligible && (
                <button
                  type="button"
                  onClick={() => {
                    const action = selectedMessage.moderationAction!;
                    setSelectedMessage(null);
                    setAppealError(null);
                    setAppealConfirmation(null);
                    setActiveAppealAction(action);
                  }}
                  className="flex-1 h-10 rounded-xl border border-rose-500/50 text-rose-400 text-xs font-bold hover:bg-rose-500/10 transition"
                >
                  {latestAppealsMap.get(selectedMessage.moderationAction.id)?.status === 'pending'
                    ? 'View Appeal'
                    : 'Appeal'}
                </button>
              )}
              <button
                onClick={() => setSelectedMessage(null)}
                className="flex-1 h-10 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent text-xs font-bold transition active:scale-95"
              >
                Close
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
