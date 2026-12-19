import React, { useState, useMemo, useEffect } from 'react';
import {
  ArrowLeft,
  Link2,
  X,
  Play,
  Headphones,
  Globe,
  Lock,
  Eye,
  EyeOff,
  CheckCircle2,
  AlertCircle,
  Tv,
  Film,
  Sparkles,
  FolderOpen,
  Image as ImageIcon,
  HardDrive,
  Trash2,
  UserPlus,
  ChevronDown,
  ChevronUp,
  Settings,
  ArrowLeftRight
} from 'lucide-react';
import {
  PrivateJoinRequest,
  RoomChatMessage,
  RoomInvitation,
  RoomParticipant,
  RoomParticipantVoiceState,
  RoomPermissionSet,
  RoomPrivacyOption,
  RoomType,
  WachyRoom
} from '../types/room';
import {
  canUserApproveRequests,
  canUserControlPlayback,
  canUserInvite,
  canUserManageVideo,
  canUserSendGroupChat,
  canUserUseMicrophone,
  DIRECTORY_PEERS,
  FUTURE_VIDEO_SOURCES,
  isRoomOwner,
  validateNumericPassword,
  validateVideoLink
} from '../utils/roomLifecycle';
import { PermissionType } from './PermissionDialogPreview';
import {
  HangoutRoomView,
  LeaveRoomConfirmModal,
  RoomInfoModal,
  RoomParticipantsModal,
  WachyRoomBottomBar,
  WachyRoomTopHeader,
  WatchPartyRoomView
} from './WachyRoomComponents';

interface CreateRoomScreenProps {
  themeMode: 'dark' | 'light';
  onCreateRoom: (params: {
    roomType: RoomType;
    videoUrlInput: string;
    customTitle: string;
    privacy: RoomPrivacyOption;
    numericPassword: string;
  }) => { ok: true; roomId: string } | { ok: false; error: string };
  onNavigateBack: () => void;
}

function FutureSourceBadgeIcon({ id }: { id: string }) {
  switch (id) {
    case 'netflix':
      return <Film className="w-4 h-4 text-rose-500" />;
    case 'prime':
      return <Tv className="w-4 h-4 text-sky-500" />;
    case 'crunchyroll':
      return <Sparkles className="w-4 h-4 text-amber-500" />;
    case 'gallery':
      return <FolderOpen className="w-4 h-4 text-emerald-500" />;
    case 'google_photos':
      return <ImageIcon className="w-4 h-4 text-indigo-400" />;
    case 'google_drive':
      return <HardDrive className="w-4 h-4 text-blue-400" />;
    default:
      return <Play className="w-4 h-4 text-wachy-accent-active" />;
  }
}

export const CreateRoomScreen: React.FC<CreateRoomScreenProps> = ({
  themeMode,
  onCreateRoom,
  onNavigateBack
}) => {
  const [roomType, setRoomType] = useState<RoomType>('WATCH_PARTY');
  const [videoUrlInput, setVideoUrlInput] = useState('');
  const [privacy, setPrivacy] = useState<RoomPrivacyOption>('PUBLIC');
  const [numericPassword, setNumericPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [isOtherSourcesExpanded, setIsOtherSourcesExpanded] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState<string | null>(null);

  const videoValidation = useMemo(() => validateVideoLink(videoUrlInput), [videoUrlInput]);

  const passwordValidation = useMemo(() => {
    if (privacy === 'PUBLIC') return { valid: true as const };
    return validateNumericPassword(numericPassword);
  }, [privacy, numericPassword]);

  const isVideoValidForMode = roomType === 'HANGOUT' || videoValidation.kind === 'valid';
  const isFormValid = isVideoValidForMode && passwordValidation.valid;

  const handleSubmit = () => {
    if (!isFormValid || isSubmitting) return;
    setIsSubmitting(true);
    setSubmitError(null);

    const res = onCreateRoom({
      roomType,
      videoUrlInput: roomType === 'WATCH_PARTY' ? videoUrlInput : '',
      customTitle: '',
      privacy,
      numericPassword
    });

    if (!res.ok) {
      setIsSubmitting(false);
      setSubmitError(res.error);
    }
  };

  return (
    <div
      className={`flex-1 flex flex-col relative select-none h-full min-h-[100dvh] overflow-hidden ${
        themeMode === 'light' ? 'bg-[#F8F8FC] text-slate-900' : 'bg-[#0E0E12] text-white'
      }`}
    >
      {/* Top Bar */}
      <header
        className={`px-4 py-3 border-b flex items-center space-x-3 shrink-0 ${
          themeMode === 'light'
            ? 'bg-white border-slate-200 text-slate-900'
            : 'bg-[#12101A] border-white/10 text-white'
        }`}
      >
        <button
          type="button"
          onClick={onNavigateBack}
          className={`w-9 h-9 rounded-full flex items-center justify-center transition active:scale-95 cursor-pointer ${
            themeMode === 'light' ? 'hover:bg-slate-100 text-slate-700' : 'hover:bg-white/10 text-slate-200'
          }`}
          aria-label="Back"
        >
          <ArrowLeft className="w-5 h-5" />
        </button>
        <div>
          <h2 className="text-base font-bold leading-tight">Create Room</h2>
          <p className="text-[11px] text-slate-400">Watch Party or Hangout Room</p>
        </div>
      </header>

      {/* Form Body */}
      <div className="flex-1 overflow-y-auto custom-scrollbar px-4 py-4 space-y-5">
        {/* 0. Room Mode Selector (Watch Party Default + Hangout Option) */}
        <div className="space-y-2">
          <div className="text-xs font-bold">Room Experience</div>
          <div className="grid grid-cols-2 gap-2.5">
            <button
              type="button"
              onClick={() => {
                setRoomType('WATCH_PARTY');
                setSubmitError(null);
              }}
              className={`p-3 rounded-xl border text-left space-y-1 transition cursor-pointer ${
                roomType === 'WATCH_PARTY'
                  ? 'border-wachy-accent-active bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/12'
                  : themeMode === 'light'
                  ? 'bg-white border-slate-200 hover:bg-slate-50'
                  : 'bg-[#171724] border-[#28283E] hover:bg-[#1D1D2E]'
              }`}
            >
              <div className="flex items-center justify-between">
                <Play
                  className={`w-4 h-4 ${
                    roomType === 'WATCH_PARTY' ? 'text-wachy-accent-active' : 'text-slate-400'
                  }`}
                />
                {roomType === 'WATCH_PARTY' && (
                  <CheckCircle2 className="w-4 h-4 text-wachy-accent-active" />
                )}
              </div>
              <div className="text-xs font-bold">Watch Party</div>
              <div className="text-[10px] text-slate-400">Synced video + chat</div>
            </button>

            <button
              type="button"
              onClick={() => {
                setRoomType('HANGOUT');
                setSubmitError(null);
              }}
              className={`p-3 rounded-xl border text-left space-y-1 transition cursor-pointer ${
                roomType === 'HANGOUT'
                  ? 'border-wachy-accent-active bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/12'
                  : themeMode === 'light'
                  ? 'bg-white border-slate-200 hover:bg-slate-50'
                  : 'bg-[#171724] border-[#28283E] hover:bg-[#1D1D2E]'
              }`}
            >
              <div className="flex items-center justify-between">
                <Headphones
                  className={`w-4 h-4 ${
                    roomType === 'HANGOUT' ? 'text-wachy-accent-active' : 'text-slate-400'
                  }`}
                />
                {roomType === 'HANGOUT' && (
                  <CheckCircle2 className="w-4 h-4 text-wachy-accent-active" />
                )}
              </div>
              <div className="text-xs font-bold">Hangout Room</div>
              <div className="text-[10px] text-slate-400">Voice & chat lounge</div>
            </button>
          </div>
        </div>

        {roomType === 'HANGOUT' ? (
          <div
            className={`p-3.5 rounded-xl border flex items-start space-x-3 ${
              themeMode === 'light'
                ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/6 border-wachy-accent-active/25'
                : 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10 border-wachy-accent-active/30'
            }`}
          >
            <Headphones className="w-5 h-5 text-wachy-accent-active shrink-0 mt-0.5" />
            <div className="space-y-0.5">
              <div className="text-xs font-bold">Hangout Mode Ready</div>
              <p className="text-[11px] text-slate-400 leading-snug">
                No video link needed. Start talking and chatting right away, or switch to Watch Party anytime in Room Settings.
              </p>
            </div>
          </div>
        ) : (
          <>
            {/* 1. Video Source (Required for Watch Party) */}
            <div className="space-y-2">
              <label className="text-xs font-bold block">Video Source</label>
              <div
                className={`flex items-center px-3 h-11 rounded-xl border transition ${
                  videoValidation.kind === 'invalid'
                    ? 'border-rose-500 bg-rose-500/5'
                    : themeMode === 'light'
                    ? 'bg-white border-slate-200 focus-within:border-wachy-accent-active'
                    : 'bg-[#171724] border-[#28283E] focus-within:border-wachy-accent-active'
                }`}
              >
                <Link2 className="w-4 h-4 text-wachy-accent-active shrink-0 mr-2" />
                <input
                  type="text"
                  value={videoUrlInput}
                  onChange={(e) => {
                    setVideoUrlInput(e.target.value);
                    setSubmitError(null);
                  }}
                  placeholder="Paste a playable video link"
                  className="w-full bg-transparent text-xs outline-none placeholder:text-slate-400"
                />
                {videoUrlInput && (
                  <button
                    type="button"
                    onClick={() => setVideoUrlInput('')}
                    className="p-1 text-slate-400 hover:text-slate-200 cursor-pointer"
                    title="Remove video link"
                  >
                    <X className="w-3.5 h-3.5" />
                  </button>
                )}
              </div>

              {videoValidation.kind === 'invalid' ? (
                <p className="text-[11px] text-rose-500 flex items-center space-x-1">
                  <AlertCircle className="w-3.5 h-3.5 shrink-0" />
                  <span>{videoValidation.errorMessage}</span>
                </p>
              ) : videoValidation.kind === 'empty' ? (
                <p className="text-[11px] text-slate-400 leading-snug">
                  Paste a playable YouTube, Vimeo, Twitch, or direct .mp4/.m3u8 link to create a Watch Party, or switch to Hangout Room above.
                </p>
              ) : (
                <div
                  className={`p-3 rounded-xl border flex items-center space-x-3 ${
                    themeMode === 'light'
                      ? 'bg-emerald-50/70 border-emerald-200'
                      : 'bg-emerald-500/10 border-emerald-500/30'
                  }`}
                >
                  {videoValidation.metadata.thumbnailUrl ? (
                    <img
                      src={videoValidation.metadata.thumbnailUrl}
                      alt={videoValidation.metadata.title}
                      referrerPolicy="no-referrer"
                      className="w-16 h-11 rounded-lg object-cover shrink-0 bg-slate-800"
                    />
                  ) : (
                    <div className="w-16 h-11 rounded-lg bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/25 flex items-center justify-center shrink-0">
                      <Play className="w-5 h-5 text-wachy-accent-active" />
                    </div>
                  )}
                  <div className="min-w-0 flex-1">
                    <div className="text-[10px] font-bold text-wachy-accent-active uppercase">
                      {videoValidation.metadata.platform}
                    </div>
                    <div className="text-xs font-semibold truncate">{videoValidation.metadata.title}</div>
                    <div className="text-[10px] text-slate-400 truncate">
                      {videoValidation.metadata.normalizedUrl}
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => setVideoUrlInput('')}
                    className="text-[11px] font-semibold text-rose-500 hover:underline shrink-0 cursor-pointer"
                  >
                    Remove
                  </button>
                </div>
              )}
            </div>

            {/* 2. Other Video Sources (Collapsible via Arrow Button, Coming Soon) */}
            <div className="space-y-2.5">
              <button
                type="button"
                onClick={() => setIsOtherSourcesExpanded((prev) => !prev)}
                aria-expanded={isOtherSourcesExpanded}
                className={`w-full px-3 py-2.5 rounded-xl border flex items-center justify-between transition cursor-pointer ${
                  themeMode === 'light'
                    ? 'bg-white border-slate-200 hover:bg-slate-50'
                    : 'bg-[#171724] border-[#28283E] hover:bg-[#1D1D2E]'
                }`}
              >
                <span className="text-xs font-bold">Other Video Sources</span>
                {isOtherSourcesExpanded ? (
                  <ChevronUp className="w-4 h-4 text-slate-400" />
                ) : (
                  <ChevronDown className="w-4 h-4 text-slate-400" />
                )}
              </button>

              {isOtherSourcesExpanded && (
                <div className="grid grid-cols-2 gap-2">
                  {FUTURE_VIDEO_SOURCES.map((item) => (
                    <div
                      key={item.id}
                      aria-disabled="true"
                      className={`p-2.5 rounded-xl border opacity-85 ${
                        themeMode === 'light'
                          ? 'bg-slate-100/80 border-slate-200'
                          : 'bg-[#141422] border-[#232336]'
                      }`}
                    >
                      <div className="flex items-center justify-between mb-1.5">
                        <div
                          className={`w-7 h-7 rounded-lg flex items-center justify-center ${
                            themeMode === 'light' ? 'bg-white' : 'bg-white/5'
                          }`}
                        >
                          <FutureSourceBadgeIcon id={item.id} />
                        </div>
                        <span
                          className={`text-[9px] font-semibold px-1.5 py-0.5 rounded ${
                            themeMode === 'light'
                              ? 'bg-slate-200 text-slate-600'
                              : 'bg-white/10 text-slate-300'
                          }`}
                        >
                          {item.badgeLabel}
                        </span>
                      </div>
                      <div className="text-xs font-semibold truncate">{item.name}</div>
                      <div className="text-[10px] text-slate-400 truncate">{item.subtitle}</div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </>
        )}

        {/* 3. Room Privacy */}
        <div className="space-y-2.5">
          <div className="text-xs font-bold">Room Privacy</div>

          <button
            type="button"
            onClick={() => {
              setPrivacy('PUBLIC');
              setSubmitError(null);
            }}
            className={`w-full p-3 rounded-xl border text-left flex items-center space-x-3 transition cursor-pointer ${
              privacy === 'PUBLIC'
                ? 'border-wachy-accent-active bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10'
                : themeMode === 'light'
                ? 'bg-white border-slate-200'
                : 'bg-[#171724] border-[#28283E]'
            }`}
          >
            <Globe className={`w-4 h-4 ${privacy === 'PUBLIC' ? 'text-wachy-accent-active' : 'text-slate-400'}`} />
            <div className="flex-1 min-w-0">
              <div className="text-xs font-bold">Public</div>
              <div className="text-[11px] text-slate-400">Visible in Discover feed • Anyone can join</div>
            </div>
            <div
              className={`w-4 h-4 rounded-full border-2 flex items-center justify-center ${
                privacy === 'PUBLIC' ? 'border-wachy-accent-active' : 'border-slate-500'
              }`}
            >
              {privacy === 'PUBLIC' && <div className="w-2 h-2 rounded-full bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end" />}
            </div>
          </button>

          <button
            type="button"
            onClick={() => {
              setPrivacy('PRIVATE');
              setSubmitError(null);
            }}
            className={`w-full p-3 rounded-xl border text-left flex items-center space-x-3 transition cursor-pointer ${
              privacy === 'PRIVATE'
                ? 'border-wachy-accent-active bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10'
                : themeMode === 'light'
                ? 'bg-white border-slate-200'
                : 'bg-[#171724] border-[#28283E]'
            }`}
          >
            <Lock className={`w-4 h-4 ${privacy === 'PRIVATE' ? 'text-wachy-accent-active' : 'text-slate-400'}`} />
            <div className="flex-1 min-w-0">
              <div className="text-xs font-bold">Private</div>
              <div className="text-[11px] text-slate-400">
                Hidden from Discover • Numeric password & approval
              </div>
            </div>
            <div
              className={`w-4 h-4 rounded-full border-2 flex items-center justify-center ${
                privacy === 'PRIVATE' ? 'border-wachy-accent-active' : 'border-slate-500'
              }`}
            >
              {privacy === 'PRIVATE' && <div className="w-2 h-2 rounded-full bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end" />}
            </div>
          </button>

          {/* Mandatory Numeric Password for Private Rooms */}
          {privacy === 'PRIVATE' && (
            <div className="space-y-1.5 pt-1">
              <label className="text-[11px] font-semibold block">
                Numeric Room Password (4–8 digits)
              </label>
              <div
                className={`flex items-center px-3 h-11 rounded-xl border ${
                  numericPassword && !passwordValidation.valid
                    ? 'border-rose-500 bg-rose-500/5'
                    : themeMode === 'light'
                    ? 'bg-white border-slate-200 focus-within:border-wachy-accent-active'
                    : 'bg-[#171724] border-[#28283E] focus-within:border-wachy-accent-active'
                }`}
              >
                <Lock className="w-4 h-4 text-wachy-accent-active shrink-0 mr-2" />
                <input
                  type={showPassword ? 'text' : 'password'}
                  inputMode="numeric"
                  pattern="[0-9]*"
                  value={numericPassword}
                  onChange={(e) => {
                    const digits = e.target.value.replace(/\D/g, '').slice(0, 8);
                    setNumericPassword(digits);
                    setSubmitError(null);
                  }}
                  placeholder="Enter numbers only (e.g. 4820)"
                  className="w-full bg-transparent text-xs font-mono outline-none placeholder:font-sans placeholder:text-slate-400"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword((prev) => !prev)}
                  className="p-1 text-slate-400 hover:text-slate-200 cursor-pointer"
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                >
                  {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                </button>
              </div>

              {!passwordValidation.valid ? (
                <p
                  className={`text-[11px] ${
                    numericPassword ? 'text-rose-500' : 'text-slate-400'
                  }`}
                >
                  {passwordValidation.errorMessage}
                </p>
              ) : (
                <p className="text-[11px] text-emerald-500 flex items-center space-x-1">
                  <CheckCircle2 className="w-3.5 h-3.5" />
                  <span>Password set • Code join requests require owner/admin approval</span>
                </p>
              )}
            </div>
          )}
        </div>
      </div>

      {/* Footer CTA */}
      <div
        className={`p-4 border-t shrink-0 space-y-2 ${
          themeMode === 'light' ? 'bg-white border-slate-200' : 'bg-[#12101A] border-white/10'
        }`}
      >
        {submitError && <p className="text-xs text-rose-500 font-medium">{submitError}</p>}
        <button
          type="button"
          onClick={handleSubmit}
          disabled={!isFormValid || isSubmitting}
          className={`w-full h-12 rounded-2xl text-sm font-bold flex items-center justify-center space-x-2 transition ${
            isFormValid && !isSubmitting
              ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end hover:brightness-95 text-wachy-on-accent shadow-lg shadow-wachy-accent-active/25 active:scale-[0.98] cursor-pointer'
              : themeMode === 'light'
              ? 'bg-slate-200 text-slate-400 cursor-not-allowed'
              : 'bg-white/10 text-slate-500 cursor-not-allowed'
          }`}
        >
          {roomType === 'WATCH_PARTY' ? (
            <Play className="w-4 h-4" />
          ) : (
            <Headphones className="w-4 h-4" />
          )}
          <span>
            {isSubmitting
              ? 'Creating Room...'
              : roomType === 'WATCH_PARTY'
              ? 'Create Watch Party'
              : 'Create Hangout Room'}
          </span>
        </button>
      </div>
    </div>
  );
};

interface RoomScreenProps {
  themeMode: 'dark' | 'light';
  room: WachyRoom | null;
  currentUserId: string;
  chatMessages: RoomChatMessage[];
  joinRequests: PrivateJoinRequest[];
  invitations: RoomInvitation[];
  grantedPermissions: Set<PermissionType>;
  onRequestPermission: (type: PermissionType) => void;
  onShowToast: (msg: string) => void;
  onSendChatMessage: (roomId: string, text: string) => void;
  onTransitionVideoSource: (roomId: string, rawUrl: string) => { ok: true } | { ok: false; error: string };
  onConvertRoomType: (
    roomId: string,
    targetRoomType: RoomType,
    rawVideoUrl?: string
  ) => { ok: true } | { ok: false; error: string };
  onUpdateRoomPrivacy: (
    roomId: string,
    privacy: RoomPrivacyOption,
    numericPassword?: string
  ) => { ok: true } | { ok: false; error: string };
  onUpdateRoomSettings: (
    roomId: string,
    patch: Partial<
      Pick<
        WachyRoom,
        | 'allowHostOnlyPlayback'
        | 'allowVideoQueue'
        | 'allowGroupChat'
        | 'allowParticipantMic'
        | 'isVoiceEnabled'
      >
    >
  ) => void;
  onApproveRequest: (requestId: string) => void;
  onRejectRequest: (requestId: string) => void;
  onSimulateJoinRequest: (roomId: string) => void;
  onSendInvite: (roomId: string, peerId: string) => void;
  onRevokeInvite: (invitationId: string) => void;
  onUpdateAdminPermissions: (roomId: string, peerId: string, perms: RoomPermissionSet) => void;
  onDestroyRoom: (roomId: string) => void;
  onLeaveRoom: () => void;
  onOpenGlobalChat: () => void;
  onInteractWithParticipant?: (roomId: string, participant: RoomParticipant) => void;
}

export const RoomScreen: React.FC<RoomScreenProps> = ({
  themeMode,
  room,
  currentUserId,
  chatMessages,
  joinRequests,
  invitations,
  grantedPermissions,
  onRequestPermission,
  onShowToast,
  onSendChatMessage,
  onTransitionVideoSource,
  onConvertRoomType,
  onUpdateRoomPrivacy,
  onUpdateRoomSettings,
  onApproveRequest,
  onRejectRequest,
  onSimulateJoinRequest,
  onSendInvite,
  onRevokeInvite,
  onUpdateAdminPermissions,
  onDestroyRoom,
  onLeaveRoom,
  onInteractWithParticipant
}) => {
  // Hangout-only voice states (reset & released immediately in Watch Party)
  const [isMicMuted, setIsMicMuted] = useState(true);
  const [pendingUnmute, setPendingUnmute] = useState(false);
  const [isVoiceAudioMuted, setIsVoiceAudioMuted] = useState(false);
  const [voiceTick, setVoiceTick] = useState(0);

  // Watch-Party-only cinema states (stopped & released immediately in Hangout)
  const [isMockPlaying, setIsMockPlaying] = useState(false);
  const [mockProgressFraction, setMockProgressFraction] = useState(0.18);
  const [isVideoSoundMuted, setIsVideoSoundMuted] = useState(false);
  const [isVideoFullscreen, setIsVideoFullscreen] = useState(false);
  const [isNoDisturbance, setIsNoDisturbance] = useState(false);
  const [isChatPanelOpen, setIsChatPanelOpen] = useState(true);

  const [chatDraft, setChatDraft] = useState('');
  const [isVideoPickerOpen, setIsVideoPickerOpen] = useState(false);
  const [videoPickerUrl, setVideoPickerUrl] = useState('');
  const [isSettingsModalOpen, setIsSettingsModalOpen] = useState(false);
  const [isParticipantsModalOpen, setIsParticipantsModalOpen] = useState(false);
  const [isRoomInfoModalOpen, setIsRoomInfoModalOpen] = useState(false);
  const [isChangeTypeModalOpen, setIsChangeTypeModalOpen] = useState(false);
  const [convertVideoUrl, setConvertVideoUrl] = useState('');
  const [convertError, setConvertError] = useState<string | null>(null);
  const [isConvertingType, setIsConvertingType] = useState(false);
  const [isPrivacyPinModalOpen, setIsPrivacyPinModalOpen] = useState(false);
  const [privacyPinDraft, setPrivacyPinDraft] = useState('');
  const [privacyPinError, setPrivacyPinError] = useState<string | null>(null);
  const [isLeaveConfirmOpen, setIsLeaveConfirmOpen] = useState(false);
  const [isDestroyConfirmOpen, setIsDestroyConfirmOpen] = useState(false);

  const activeRoomType = room?.roomType;

  // Release incompatible resources whenever roomType transitions or room changes
  useEffect(() => {
    if (activeRoomType === 'WATCH_PARTY') {
      setIsMicMuted(true);
      setPendingUnmute(false);
      setIsVoiceAudioMuted(false);
      setVoiceTick(0);
      setIsMockPlaying(true);
      setIsChatPanelOpen(true);
    } else if (activeRoomType === 'HANGOUT') {
      setIsMockPlaying(false);
      setMockProgressFraction(0);
      setIsVideoSoundMuted(false);
      setIsVideoFullscreen(false);
      setIsNoDisturbance(false);
      setIsVideoPickerOpen(false);
    } else {
      setIsMicMuted(true);
      setPendingUnmute(false);
      setIsMockPlaying(false);
      setIsVideoFullscreen(false);
    }
  }, [room?.internalId, activeRoomType]);

  // Scope voice indicator ticker exclusively to active Hangout Rooms with voice enabled
  const isHangoutVoiceActive =
    room?.roomType === 'HANGOUT' && room.isVoiceEnabled !== false;
  useEffect(() => {
    if (!isHangoutVoiceActive) return;
    const id = window.setInterval(() => {
      setVoiceTick((t) => (t + 1) % 1000);
    }, 420);
    return () => window.clearInterval(id);
  }, [room?.internalId, isHangoutVoiceActive]);

  // Scope video timeline ticker exclusively to active Watch Party Rooms while playing
  useEffect(() => {
    if (!room || room.roomType !== 'WATCH_PARTY' || !isMockPlaying) return;
    const id = window.setInterval(() => {
      setMockProgressFraction((prev) => (prev >= 0.995 ? 0 : prev + 0.002));
    }, 1000);
    return () => window.clearInterval(id);
  }, [room?.internalId, room?.roomType, isMockPlaying]);

  const canUseMic = room ? canUserUseMicrophone(room, currentUserId) : false;

  // Enforce mic lock when host restricts mics or disables Hangout voice
  useEffect(() => {
    if (!canUseMic && !isMicMuted) {
      setIsMicMuted(true);
    }
  }, [canUseMic, isMicMuted]);

  useEffect(() => {
    if (pendingUnmute) {
      if (!canUseMic) {
        setIsMicMuted(true);
        onShowToast('Microphone is disabled for participants by the host.');
      } else if (grantedPermissions.has('microphone')) {
        setVoiceTick(0);
        setIsMicMuted(false);
        onShowToast('Microphone unmuted - Voice active');
      } else {
        setIsMicMuted(true);
        onShowToast('Microphone permission is required to speak in Hangout rooms.');
      }
      setPendingUnmute(false);
    }
  }, [grantedPermissions, pendingUnmute, canUseMic, onShowToast]);

  const videoPickerValidation = useMemo(
    () => validateVideoLink(videoPickerUrl),
    [videoPickerUrl]
  );

  const convertVideoValidation = useMemo(
    () => validateVideoLink(convertVideoUrl),
    [convertVideoUrl]
  );

  const voiceStatesByUserId = useMemo(() => {
    if (!room || room.roomType !== 'HANGOUT' || room.isVoiceEnabled === false) {
      return {} as Record<string, RoomParticipantVoiceState>;
    }
    const otherPeers = room.participants.filter((p) => p.userId !== currentUserId);
    const phraseTick = Math.floor(voiceTick / 3);
    const map: Record<string, RoomParticipantVoiceState> = {};
    room.participants.forEach((member) => {
      if (member.userId === currentUserId) {
        const selfSpeaking = !isMicMuted && canUseMic && voiceTick % 4 !== 3;
        map[member.userId] = {
          isMicMuted: isMicMuted || !canUseMic,
          isSpeaking: selfSpeaking,
          audioLevel: selfSpeaking ? 0.78 : 0
        };
      } else {
        const peerIdx = Math.max(
          0,
          otherPeers.findIndex((p) => p.userId === member.userId)
        );
        const memberCanMic = member.isOwner || room.allowParticipantMic !== false;
        const isPeerMuted = !memberCanMic || peerIdx % 4 === 3;
        const slotA = otherPeers.length > 0 ? phraseTick % otherPeers.length : -1;
        const slotB = otherPeers.length > 2 ? (phraseTick + 2) % otherPeers.length : -1;
        const isPeerSpeaking = !isPeerMuted && (peerIdx === slotA || peerIdx === slotB);
        map[member.userId] = {
          isMicMuted: isPeerMuted,
          isSpeaking: isPeerSpeaking,
          audioLevel: isPeerSpeaking ? (peerIdx === slotA ? 0.86 : 0.6) : 0
        };
      }
    });
    return map;
  }, [room, currentUserId, isMicMuted, canUseMic, voiceTick]);

  if (!room || room.status !== 'ACTIVE') {
    return (
      <div
        className={`flex-1 flex flex-col items-center justify-center p-6 text-center min-h-[100dvh] ${
          themeMode === 'light' ? 'bg-[#F8F8FC] text-slate-900' : 'bg-[#0E0E12] text-white'
        }`}
      >
        <Tv className="w-10 h-10 text-slate-400 mb-3" />
        <h3 className="text-sm font-bold">This room has ended</h3>
        <p className="text-xs text-slate-400 mt-1 mb-4">
          The room is no longer active or was closed by its host.
        </p>
        <button
          type="button"
          onClick={onLeaveRoom}
          className="px-4 py-2 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent text-xs font-bold cursor-pointer"
        >
          Back to Home
        </button>
      </div>
    );
  }

  const owner = isRoomOwner(room, currentUserId);
  const canApprove = canUserApproveRequests(room, currentUserId);
  const canInvite = canUserInvite(room, currentUserId);
  const canManageVideo = canUserManageVideo(room, currentUserId);
  const canControlPlayback = canUserControlPlayback(room, currentUserId);
  const canSendChat = canUserSendGroupChat(room, currentUserId);
  const canOpenManage = owner || canApprove || canInvite;
  const isHangout = room.roomType === 'HANGOUT';
  const effectiveFullscreen = !isHangout && isVideoFullscreen;

  const pendingRequestsForRoom = joinRequests.filter(
    (r) => r.roomId === room.internalId && r.status === 'PENDING'
  );
  const pendingInvitesForRoom = invitations.filter(
    (i) => i.roomId === room.internalId && i.status === 'PENDING'
  );

  const handleToggleMic = () => {
    if (!isHangout) return;
    if (!canUseMic) {
      onShowToast(
        room.isVoiceEnabled === false
          ? 'Voice audio is turned off by the host.'
          : 'Participant microphones are disabled by the host.'
      );
      return;
    }
    if (isMicMuted) {
      if (!grantedPermissions.has('microphone')) {
        setPendingUnmute(true);
        onRequestPermission('microphone');
        return;
      }
      setVoiceTick(0);
      setIsMicMuted(false);
      onShowToast('Microphone unmuted - Voice active');
    } else {
      setIsMicMuted(true);
      onShowToast('Microphone muted');
    }
  };

  const handleCopyCode = () => {
    navigator.clipboard?.writeText(room.roomCode);
    onShowToast(`Copied code ${room.roomCode}`);
  };

  const handleWaveParticipant = (member: RoomParticipant) => {
    if (onInteractWithParticipant) {
      onInteractWithParticipant(room.internalId, member);
    } else {
      onShowToast(`Waved to ${member.displayName}`);
    }
  };

  const handleSendRoomChat = () => {
    if (!canSendChat) {
      onShowToast('Group chat is turned off by the host.');
      return;
    }
    if (chatDraft.trim()) {
      onSendChatMessage(room.internalId, chatDraft);
      setChatDraft('');
      if (!isHangout && !isChatPanelOpen && !effectiveFullscreen) {
        setIsChatPanelOpen(true);
      }
    }
  };

  const openChangeRoomTypeModal = () => {
    if (!owner || isConvertingType) return;
    setConvertVideoUrl('');
    setConvertError(null);
    setIsSettingsModalOpen(false);
    setIsChangeTypeModalOpen(true);
  };

  return (
    <div
      className={`flex-1 flex flex-col relative select-none h-full min-h-[100dvh] overflow-hidden ${
        effectiveFullscreen
          ? 'bg-black text-white'
          : themeMode === 'light'
          ? 'bg-[#F8F8FC] text-slate-900'
          : 'bg-[#0E0E12] text-white'
      }`}
    >
      {!effectiveFullscreen && (
        <WachyRoomTopHeader
          themeMode={themeMode}
          room={room}
          canManageRoom={canOpenManage}
          pendingRequestsCount={pendingRequestsForRoom.length}
          onCopyCode={handleCopyCode}
          onOpenRoomSettings={() => setIsSettingsModalOpen(true)}
          onOpenRoomInfo={() => setIsRoomInfoModalOpen(true)}
          onOpenParticipantsSheet={() => setIsParticipantsModalOpen(true)}
          onRequestLeave={() => setIsLeaveConfirmOpen(true)}
        />
      )}

      {/* Strictly mount ONLY the active room type UI */}
      {isHangout ? (
        <HangoutRoomView
          themeMode={themeMode}
          room={room}
          currentUserId={currentUserId}
          voiceStatesByUserId={voiceStatesByUserId}
          isVoiceAudioMuted={isVoiceAudioMuted}
          chatMessages={chatMessages}
          onWaveParticipant={handleWaveParticipant}
          onOpenParticipantsSheet={() => setIsParticipantsModalOpen(true)}
        />
      ) : (
        <WatchPartyRoomView
          themeMode={themeMode}
          room={room}
          currentUserId={currentUserId}
          isVideoSoundMuted={isVideoSoundMuted}
          isMockPlaying={isMockPlaying}
          mockProgressFraction={mockProgressFraction}
          isVideoFullscreen={effectiveFullscreen}
          isNoDisturbance={isNoDisturbance}
          isChatPanelOpen={isChatPanelOpen}
          chatMessages={chatMessages}
          chatDraft={chatDraft}
          onChatDraftChange={setChatDraft}
          onSendChat={handleSendRoomChat}
          canManageVideo={canManageVideo}
          canControlPlayback={canControlPlayback}
          canSendChat={canSendChat}
          onPlaybackRestricted={() =>
            onShowToast('Only the host or video admins can control playback.')
          }
          onToggleMockPlayPause={() => setIsMockPlaying((p) => !p)}
          onSeekMockProgress={(val) => setMockProgressFraction(Math.min(1, Math.max(0, val)))}
          onToggleVideoSound={() => {
            setIsVideoSoundMuted((prev) => {
              const next = !prev;
              onShowToast(next ? 'Video sound muted' : 'Video sound active');
              return next;
            });
          }}
          onSetVideoFullscreen={setIsVideoFullscreen}
          onToggleNoDisturbance={() => setIsNoDisturbance((prev) => !prev)}
          onToggleChatPanel={() => setIsChatPanelOpen((prev) => !prev)}
          onChangeVideoSource={() => {
            setVideoPickerUrl(room.videoSource?.rawUrl || '');
            setIsVideoPickerOpen(true);
          }}
          onWaveParticipant={handleWaveParticipant}
          onOpenParticipantsSheet={() => setIsParticipantsModalOpen(true)}
        />
      )}

      {!effectiveFullscreen && (
        <WachyRoomBottomBar
          themeMode={themeMode}
          isHangout={isHangout}
          isVoiceEnabled={room.isVoiceEnabled !== false}
          canUseMic={canUseMic}
          canSendChat={canSendChat}
          chatDraft={chatDraft}
          onChatDraftChange={setChatDraft}
          onSendChat={handleSendRoomChat}
          showComposer={isHangout || isChatPanelOpen}
          isMicMuted={isMicMuted}
          isVoiceAudioMuted={isVoiceAudioMuted}
          isChatVisible={isHangout || isChatPanelOpen}
          onToggleMic={handleToggleMic}
          onToggleVoiceAudio={() => {
            if (!isHangout || room.isVoiceEnabled === false) return;
            setIsVoiceAudioMuted((prev) => {
              const next = !prev;
              onShowToast(next ? 'Voice audio muted' : 'Voice audio active');
              return next;
            });
          }}
          onToggleChat={() => {
            if (!isHangout) {
              setIsChatPanelOpen((prev) => !prev);
            } else {
              onShowToast('Group chat is active above');
            }
          }}
          onOpenRoomInfo={() => setIsRoomInfoModalOpen(true)}
          onRequestLeave={() => setIsLeaveConfirmOpen(true)}
        />
      )}

      {isParticipantsModalOpen && (
        <RoomParticipantsModal
          themeMode={themeMode}
          room={room}
          currentUserId={currentUserId}
          voiceStatesByUserId={voiceStatesByUserId}
          isVoiceAudioMuted={isVoiceAudioMuted}
          onWaveParticipant={handleWaveParticipant}
          onClose={() => setIsParticipantsModalOpen(false)}
        />
      )}

      {isRoomInfoModalOpen && (
        <RoomInfoModal
          themeMode={themeMode}
          room={room}
          onCopyCode={handleCopyCode}
          onClose={() => setIsRoomInfoModalOpen(false)}
        />
      )}

      {isLeaveConfirmOpen && (
        <LeaveRoomConfirmModal
          themeMode={themeMode}
          roomTitle={room.title}
          isOwner={owner}
          onConfirmLeave={() => {
            setIsLeaveConfirmOpen(false);
            onLeaveRoom();
          }}
          onCancel={() => setIsLeaveConfirmOpen(false)}
        />
      )}

      {/* Watch-Party-Only Video Source Picker */}
      {isVideoPickerOpen && !isHangout && canManageVideo && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <div
            className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl space-y-3 ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 text-slate-900'
                : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <div className="flex items-center justify-between">
              <h4 className="text-sm font-bold">Change Watch Party Video</h4>
              <button
                type="button"
                onClick={() => setIsVideoPickerOpen(false)}
                className="text-slate-400 hover:text-white cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
            <p className="text-[11px] text-slate-400">
              Update the video link for everyone in this Watch Party.
            </p>
            <input
              type="text"
              value={videoPickerUrl}
              onChange={(e) => setVideoPickerUrl(e.target.value)}
              placeholder="Paste a playable video link"
              className={`w-full h-10 px-3 rounded-xl border text-xs outline-none ${
                themeMode === 'light'
                  ? 'bg-slate-50 border-slate-200'
                  : 'bg-[#1E1E34] border-[#2E2E4E]'
              }`}
            />
            {videoPickerValidation.kind === 'invalid' && (
              <p className="text-[11px] text-rose-500">{videoPickerValidation.errorMessage}</p>
            )}
            {videoPickerValidation.kind === 'valid' && (
              <p className="text-[11px] text-emerald-500 font-semibold">
                {videoPickerValidation.metadata.platform}: {videoPickerValidation.metadata.title}
              </p>
            )}
            <div className="flex space-x-2 pt-1">
              <button
                type="button"
                onClick={() => setIsVideoPickerOpen(false)}
                className="flex-1 h-10 rounded-xl text-xs font-semibold text-slate-400 cursor-pointer"
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={videoPickerValidation.kind !== 'valid'}
                onClick={() => {
                  const res = onTransitionVideoSource(room.internalId, videoPickerUrl);
                  if (res.ok) setIsVideoPickerOpen(false);
                }}
                className={`flex-1 h-10 rounded-xl text-xs font-bold ${
                  videoPickerValidation.kind === 'valid'
                    ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent cursor-pointer'
                    : 'bg-slate-500/20 text-slate-400 cursor-not-allowed'
                }`}
              >
                Update Video
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Room-Specific In-Room Settings Modal */}
      {isSettingsModalOpen && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-end justify-center">
          <div
            className={`w-full rounded-t-3xl p-5 max-h-[85%] flex flex-col border-t shadow-2xl ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 text-slate-900'
                : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <div className="flex items-center justify-between pb-3 border-b border-slate-200 dark:border-white/10 mb-3 shrink-0">
              <div className="flex items-center space-x-2">
                <Settings className="w-4 h-4 text-wachy-accent-active" />
                <div>
                  <h4 className="text-sm font-bold">Room Settings</h4>
                  <p className="text-[10px] text-slate-400">
                    {isHangout ? 'Hangout Room' : 'Watch Party'} · Code {room.roomCode} ·{' '}
                    {room.privacy === 'PRIVATE' ? 'Private' : 'Public'}
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setIsSettingsModalOpen(false)}
                className="text-slate-400 hover:text-white cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="flex-1 overflow-y-auto custom-scrollbar space-y-4 pr-1">
              {/* Owner-Only Room Type Conversion */}
              {owner && (
                <div
                  className={`p-3 rounded-2xl border space-y-2 ${
                    themeMode === 'light'
                      ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/6 border-wachy-accent-active/25'
                      : 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/12 border-wachy-accent-active/30'
                  }`}
                >
                  <div className="flex items-center justify-between gap-2">
                    <div>
                      <div className="text-xs font-bold">Room Experience (Owner Only)</div>
                      <p className="text-[10px] text-slate-400">
                        {isHangout
                          ? 'Currently Hangout · Voice & chat active'
                          : 'Currently Watch Party · Video & chat active'}
                      </p>
                    </div>
                  </div>
                  <button
                    type="button"
                    disabled={isConvertingType}
                    onClick={openChangeRoomTypeModal}
                    className="w-full h-9 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end hover:brightness-95 disabled:opacity-60 text-wachy-on-accent text-xs font-bold flex items-center justify-center space-x-1.5 cursor-pointer transition"
                  >
                    <ArrowLeftRight className="w-3.5 h-3.5" />
                    <span>
                      {isHangout
                        ? 'Change Room Type -> Watch Party'
                        : 'Change Room Type -> Hangout Room'}
                    </span>
                  </button>
                </div>
              )}

              {/* Owner-Only Privacy Control */}
              {owner && (
                <div
                  className={`p-3 rounded-2xl border space-y-2 ${
                    themeMode === 'light' ? 'bg-slate-50 border-slate-200' : 'bg-white/5 border-white/10'
                  }`}
                >
                  <div className="text-xs font-bold">Room Privacy</div>
                  <div className="grid grid-cols-2 gap-2">
                    <button
                      type="button"
                      onClick={() => onUpdateRoomPrivacy(room.internalId, 'PUBLIC')}
                      className={`h-9 rounded-xl border text-xs font-bold flex items-center justify-center space-x-1.5 cursor-pointer ${
                        room.privacy === 'PUBLIC'
                          ? 'border-wachy-accent-active bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/15 text-wachy-accent-active dark:text-wachy-accent-light'
                          : themeMode === 'light'
                          ? 'border-slate-200 text-slate-600'
                          : 'border-white/10 text-slate-300'
                      }`}
                    >
                      <Globe className="w-3.5 h-3.5" />
                      <span>Public</span>
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        setPrivacyPinDraft(room.numericPassword || '');
                        setPrivacyPinError(null);
                        setIsPrivacyPinModalOpen(true);
                      }}
                      className={`h-9 rounded-xl border text-xs font-bold flex items-center justify-center space-x-1.5 cursor-pointer ${
                        room.privacy === 'PRIVATE'
                          ? 'border-wachy-accent-active bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/15 text-wachy-accent-active dark:text-wachy-accent-light'
                          : themeMode === 'light'
                          ? 'border-slate-200 text-slate-600'
                          : 'border-white/10 text-slate-300'
                      }`}
                    >
                      <Lock className="w-3.5 h-3.5" />
                      <span>Private</span>
                    </button>
                  </div>
                </div>
              )}

              {/* Mode-Filtered Room Controls (Interactive for Owner, Summary for Non-Owners) */}
              <div
                className={`p-3 rounded-2xl border space-y-2.5 ${
                  themeMode === 'light' ? 'bg-slate-50 border-slate-200' : 'bg-white/5 border-white/10'
                }`}
              >
                <div className="text-xs font-bold">
                  {isHangout ? 'Hangout Audio & Chat Controls' : 'Watch Party Playback & Chat Controls'}
                </div>

                {!isHangout ? (
                  <>
                    {owner ? (
                      <>
                        <label className="flex items-center justify-between text-xs cursor-pointer">
                          <div>
                            <div className="font-semibold">Host-Only Playback</div>
                            <div className="text-[10px] text-slate-400">
                              Restrict play/pause and seek to host & video admins
                            </div>
                          </div>
                          <input
                            type="checkbox"
                            checked={room.allowHostOnlyPlayback !== false}
                            onChange={(e) =>
                              onUpdateRoomSettings(room.internalId, {
                                allowHostOnlyPlayback: e.target.checked
                              })
                            }
                            className="accent-wachy-accent-active"
                          />
                        </label>

                        <label className="flex items-center justify-between text-xs cursor-pointer">
                          <div>
                            <div className="font-semibold">Video Queue Controls</div>
                            <div className="text-[10px] text-slate-400">
                              Allow video queue management inside Watch Party
                            </div>
                          </div>
                          <input
                            type="checkbox"
                            checked={room.allowVideoQueue !== false}
                            onChange={(e) =>
                              onUpdateRoomSettings(room.internalId, {
                                allowVideoQueue: e.target.checked
                              })
                            }
                            className="accent-wachy-accent-active"
                          />
                        </label>
                      </>
                    ) : (
                      <div className="space-y-1.5 text-[11px]">
                        <div className="flex justify-between">
                          <span className="text-slate-400">Who Can Play Videos</span>
                          <span className="font-semibold">
                            {room.allowHostOnlyPlayback !== false ? 'Host & Video Admins' : 'Everyone'}
                          </span>
                        </div>
                        <div className="flex justify-between">
                          <span className="text-slate-400">Video Queue</span>
                          <span className="font-semibold">
                            {room.allowVideoQueue !== false ? 'Open' : 'Host Only'}
                          </span>
                        </div>
                      </div>
                    )}

                    {canManageVideo && (
                      <button
                        type="button"
                        onClick={() => {
                          setIsSettingsModalOpen(false);
                          setVideoPickerUrl(room.videoSource?.rawUrl || '');
                          setIsVideoPickerOpen(true);
                        }}
                        className={`w-full h-9 rounded-xl border text-xs font-bold flex items-center justify-center space-x-1.5 cursor-pointer ${
                          themeMode === 'light'
                            ? 'border-slate-200 hover:bg-slate-100'
                            : 'border-white/15 hover:bg-white/10'
                        }`}
                      >
                        <ArrowLeftRight className="w-3.5 h-3.5" />
                        <span>Change Video Source</span>
                      </button>
                    )}
                  </>
                ) : owner ? (
                  <>
                    <label className="flex items-center justify-between text-xs cursor-pointer">
                      <div>
                        <div className="font-semibold">Participant Microphones</div>
                        <div className="text-[10px] text-slate-400">
                          Allow members in Hangout to unmute and speak
                        </div>
                      </div>
                      <input
                        type="checkbox"
                        checked={room.allowParticipantMic !== false}
                        onChange={(e) =>
                          onUpdateRoomSettings(room.internalId, {
                            allowParticipantMic: e.target.checked
                          })
                        }
                        className="accent-wachy-accent-active"
                      />
                    </label>

                    <label className="flex items-center justify-between text-xs cursor-pointer">
                      <div>
                        <div className="font-semibold">Room Voice Audio</div>
                        <div className="text-[10px] text-slate-400">
                          Enable Hangout voice lounge & speaking indicators
                        </div>
                      </div>
                      <input
                        type="checkbox"
                        checked={room.isVoiceEnabled !== false}
                        onChange={(e) =>
                          onUpdateRoomSettings(room.internalId, {
                            isVoiceEnabled: e.target.checked
                          })
                        }
                        className="accent-wachy-accent-active"
                      />
                    </label>
                  </>
                ) : (
                  <div className="space-y-1.5 text-[11px]">
                    <div className="flex justify-between">
                      <span className="text-slate-400">Microphone Access</span>
                      <span className="font-semibold">
                        {room.allowParticipantMic !== false ? 'Everyone Can Speak' : 'Host Only'}
                      </span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-slate-400">Voice Audio</span>
                      <span className="font-semibold">
                        {room.isVoiceEnabled !== false ? 'Active' : 'Paused by Host'}
                      </span>
                    </div>
                  </div>
                )}

                {owner ? (
                  <label className="flex items-center justify-between text-xs cursor-pointer">
                    <div>
                      <div className="font-semibold">Group Text Chat</div>
                      <div className="text-[10px] text-slate-400">
                        Allow participants to send messages in room chat
                      </div>
                    </div>
                    <input
                      type="checkbox"
                      checked={room.allowGroupChat !== false}
                      onChange={(e) =>
                        onUpdateRoomSettings(room.internalId, {
                          allowGroupChat: e.target.checked
                        })
                      }
                      className="accent-wachy-accent-active"
                    />
                  </label>
                ) : (
                  <div className="flex justify-between text-[11px]">
                    <span className="text-slate-400">Group Text Chat</span>
                    <span className="font-semibold">
                      {room.allowGroupChat !== false ? 'Enabled' : 'Host & Admins Only'}
                    </span>
                  </div>
                )}
              </div>

              {/* Pending Join Requests */}
              {canApprove && (
                <div className="space-y-2 pt-2 border-t border-slate-200 dark:border-white/10">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold">
                      Pending Join Requests ({pendingRequestsForRoom.length})
                    </span>
                    {room.privacy === 'PRIVATE' && (
                      <button
                        type="button"
                        onClick={() => onSimulateJoinRequest(room.internalId)}
                        className="text-[10px] font-semibold text-wachy-accent-active hover:underline cursor-pointer"
                      >
                        Simulate Request
                      </button>
                    )}
                  </div>
                  {pendingRequestsForRoom.length === 0 ? (
                    <p className="text-[11px] text-slate-400">No pending join requests.</p>
                  ) : (
                    pendingRequestsForRoom.map((req) => (
                      <div
                        key={req.id}
                        className={`p-2.5 rounded-xl flex items-center justify-between border ${
                          themeMode === 'light' ? 'bg-slate-50 border-slate-200' : 'bg-white/5 border-white/10'
                        }`}
                      >
                        <div>
                          <div className="text-xs font-semibold">{req.requesterName}</div>
                          <div className="text-[10px] text-slate-400">@{req.requesterUsername}</div>
                        </div>
                        <div className="flex items-center space-x-1.5">
                          <button
                            type="button"
                            onClick={() => onRejectRequest(req.id)}
                            className="px-2 py-1 rounded-lg border border-rose-500/40 text-rose-500 text-[10px] font-bold cursor-pointer"
                          >
                            Reject
                          </button>
                          <button
                            type="button"
                            onClick={() => onApproveRequest(req.id)}
                            className="px-2.5 py-1 rounded-lg bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent text-[10px] font-bold cursor-pointer"
                          >
                            Approve
                          </button>
                        </div>
                      </div>
                    ))
                  )}
                </div>
              )}

              {/* Invite Users */}
              {canInvite && (
                <div className="space-y-2 pt-2 border-t border-slate-200 dark:border-white/10">
                  <div className="text-xs font-bold flex items-center space-x-1.5">
                    <UserPlus className="w-3.5 h-3.5 text-wachy-accent-active" />
                    <span>Invite Friends</span>
                  </div>
                  {DIRECTORY_PEERS.slice(0, 4).map((peer) => {
                    const pendingInv = pendingInvitesForRoom.find((i) => i.targetUserId === peer.userId);
                    return (
                      <div
                        key={peer.userId}
                        className={`p-2 rounded-xl flex items-center justify-between border ${
                          themeMode === 'light' ? 'bg-slate-50 border-slate-200' : 'bg-white/5 border-white/10'
                        }`}
                      >
                        <div>
                          <div className="text-xs font-semibold">{peer.displayName}</div>
                          <div className="text-[10px] text-slate-400">@{peer.username}</div>
                        </div>
                        {pendingInv ? (
                          <button
                            type="button"
                            onClick={() => onRevokeInvite(pendingInv.id)}
                            className="px-2.5 py-1 rounded-lg border border-rose-500/40 text-rose-500 text-[10px] font-bold cursor-pointer"
                          >
                            Revoke
                          </button>
                        ) : (
                          <button
                            type="button"
                            onClick={() => onSendInvite(room.internalId, peer.userId)}
                            className="px-2.5 py-1 rounded-lg bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent text-[10px] font-bold cursor-pointer"
                          >
                            Invite
                          </button>
                        )}
                      </div>
                    );
                  })}
                </div>
              )}

              {/* Granular Admin Permissions (Owner Only — Manage Video shown ONLY in Watch Party) */}
              {owner && (
                <div className="space-y-2 pt-2 border-t border-slate-200 dark:border-white/10">
                  <div className="text-xs font-bold">Admin Permissions (Owner Only)</div>
                  {DIRECTORY_PEERS.slice(0, 2).map((peer) => {
                    const existing = room.admins.find((a) => a.userId === peer.userId);
                    const perms = existing?.permissions ?? {
                      canApproveJoinRequests: false,
                      canInviteUsers: false,
                      canManageVideo: false
                    };
                    const permEntries: Array<[keyof RoomPermissionSet, string]> = !isHangout
                      ? [
                          ['canApproveJoinRequests', 'Approve Join Requests'],
                          ['canInviteUsers', 'Invite Users'],
                          ['canManageVideo', 'Manage Video & Playback']
                        ]
                      : [
                          ['canApproveJoinRequests', 'Approve Join Requests'],
                          ['canInviteUsers', 'Invite Users']
                        ];
                    return (
                      <div
                        key={`adm_${peer.userId}`}
                        className={`p-2.5 rounded-xl border space-y-1.5 ${
                          themeMode === 'light' ? 'bg-slate-50 border-slate-200' : 'bg-white/5 border-white/10'
                        }`}
                      >
                        <div className="text-xs font-semibold">
                          {peer.displayName} (@{peer.username})
                        </div>
                        {permEntries.map(([key, label]) => (
                          <label
                            key={key}
                            className="flex items-center justify-between text-[11px] cursor-pointer"
                          >
                            <span className="text-slate-400">{label}</span>
                            <input
                              type="checkbox"
                              checked={perms[key]}
                              onChange={(e) =>
                                onUpdateAdminPermissions(room.internalId, peer.userId, {
                                  ...perms,
                                  [key]: e.target.checked
                                })
                              }
                              className="accent-wachy-accent-active"
                            />
                          </label>
                        ))}
                      </div>
                    );
                  })}
                </div>
              )}

              {/* Participants Shortcut & Room Lifecycle Actions */}
              <div className="space-y-2 pt-2 border-t border-slate-200 dark:border-white/10">
                <button
                  type="button"
                  onClick={() => {
                    setIsSettingsModalOpen(false);
                    setIsParticipantsModalOpen(true);
                  }}
                  className={`w-full h-10 rounded-xl border text-xs font-bold cursor-pointer ${
                    themeMode === 'light'
                      ? 'border-slate-200 hover:bg-slate-100'
                      : 'border-white/15 hover:bg-white/10'
                  }`}
                >
                  View Participants ({room.participants.length})
                </button>

                <button
                  type="button"
                  onClick={() => {
                    setIsSettingsModalOpen(false);
                    setIsLeaveConfirmOpen(true);
                  }}
                  className="w-full h-10 rounded-xl border border-rose-500/40 text-rose-500 text-xs font-bold cursor-pointer"
                >
                  Leave Room
                </button>

                {owner && (
                  <button
                    type="button"
                    onClick={() => {
                      setIsSettingsModalOpen(false);
                      setIsDestroyConfirmOpen(true);
                    }}
                    className="w-full h-10 rounded-xl bg-rose-500 hover:bg-rose-600 text-white text-xs font-bold flex items-center justify-center space-x-1.5 cursor-pointer"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                    <span>Destroy Room</span>
                  </button>
                )}
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Owner-Only Change Room Type Confirmation Modal */}
      {isChangeTypeModalOpen && owner && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <div
            className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl space-y-3 ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 text-slate-900'
                : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <h4 className="text-sm font-bold">
              {isHangout ? 'Switch to Watch Party?' : 'Switch to Hangout Room?'}
            </h4>
            <p className="text-xs text-slate-400 leading-relaxed">
              {isHangout
                ? 'Microphone and voice audio will stop immediately, and everyone will enter the Watch Party cinema view. Participants, privacy, and chat stay intact.'
                : 'Video playback and queue controls will stop and release the video source, activating Hangout voice & mic controls. Participants, privacy, and chat stay intact.'}
            </p>

            {isHangout && (
              <div className="space-y-1.5">
                <label className="text-[11px] font-semibold block">
                  Required Video Link for Watch Party
                </label>
                <input
                  type="text"
                  value={convertVideoUrl}
                  onChange={(e) => {
                    setConvertVideoUrl(e.target.value);
                    setConvertError(null);
                  }}
                  placeholder="Paste a playable YouTube/Vimeo/MP4 link"
                  className={`w-full h-10 px-3 rounded-xl border text-xs outline-none ${
                    themeMode === 'light'
                      ? 'bg-slate-50 border-slate-200'
                      : 'bg-[#1E1E34] border-[#2E2E4E]'
                  }`}
                />
                {convertVideoValidation.kind === 'invalid' && (
                  <p className="text-[11px] text-rose-500">
                    {convertVideoValidation.errorMessage}
                  </p>
                )}
                {convertVideoValidation.kind === 'valid' && (
                  <p className="text-[11px] text-emerald-500 font-semibold">
                    {convertVideoValidation.metadata.platform}: {convertVideoValidation.metadata.title}
                  </p>
                )}
              </div>
            )}

            {convertError && <p className="text-[11px] text-rose-500">{convertError}</p>}

            <div className="flex space-x-2 pt-1">
              <button
                type="button"
                disabled={isConvertingType}
                onClick={() => setIsChangeTypeModalOpen(false)}
                className="flex-1 h-10 rounded-xl text-xs font-semibold text-slate-400 cursor-pointer"
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={
                  isConvertingType || (isHangout && convertVideoValidation.kind !== 'valid')
                }
                onClick={() => {
                  if (isConvertingType) return;
                  setIsConvertingType(true);
                  const target: RoomType = isHangout ? 'WATCH_PARTY' : 'HANGOUT';
                  const res = onConvertRoomType(
                    room.internalId,
                    target,
                    isHangout ? convertVideoUrl : ''
                  );
                  setIsConvertingType(false);
                  if (res.ok) {
                    setIsChangeTypeModalOpen(false);
                  } else {
                    setConvertError(res.error);
                  }
                }}
                className={`flex-1 h-10 rounded-xl text-xs font-bold ${
                  !isConvertingType && (!isHangout || convertVideoValidation.kind === 'valid')
                    ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent cursor-pointer'
                    : 'bg-slate-500/20 text-slate-400 cursor-not-allowed'
                }`}
              >
                {isHangout ? 'Switch to Watch' : 'Switch to Hangout'}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Owner-Only Private Room PIN Modal */}
      {isPrivacyPinModalOpen && owner && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <div
            className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl space-y-3 ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 text-slate-900'
                : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <h4 className="text-sm font-bold">Set Private Room PIN</h4>
            <p className="text-xs text-slate-400">
              Enter a 4–8 digit numeric password for this Private room.
            </p>
            <input
              type="text"
              inputMode="numeric"
              pattern="[0-9]*"
              value={privacyPinDraft}
              onChange={(e) => {
                setPrivacyPinDraft(e.target.value.replace(/\D/g, '').slice(0, 8));
                setPrivacyPinError(null);
              }}
              placeholder="e.g. 4820"
              className={`w-full h-10 px-3 rounded-xl border text-xs font-mono outline-none ${
                themeMode === 'light'
                  ? 'bg-slate-50 border-slate-200'
                  : 'bg-[#1E1E34] border-[#2E2E4E]'
              }`}
            />
            {privacyPinError && <p className="text-[11px] text-rose-500">{privacyPinError}</p>}
            <div className="flex space-x-2 pt-1">
              <button
                type="button"
                onClick={() => setIsPrivacyPinModalOpen(false)}
                className="flex-1 h-10 rounded-xl text-xs font-semibold text-slate-400 cursor-pointer"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => {
                  const res = onUpdateRoomPrivacy(room.internalId, 'PRIVATE', privacyPinDraft);
                  if (res.ok) {
                    setIsPrivacyPinModalOpen(false);
                  } else {
                    setPrivacyPinError(res.error);
                  }
                }}
                className="flex-1 h-10 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent text-xs font-bold cursor-pointer"
              >
                Save Private PIN
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Destroy Room Confirmation */}
      {isDestroyConfirmOpen && owner && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <div
            className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl space-y-3 ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 text-slate-900'
                : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <h4 className="text-sm font-bold">Destroy Room {room.roomCode}?</h4>
            <p className="text-xs text-slate-400 leading-relaxed">
              This closes the room for all participants, expires pending invitations and join requests, and puts code{' '}
              <span className="font-mono font-bold text-white">{room.roomCode}</span> into cooldown.
            </p>
            <div className="flex space-x-2">
              <button
                type="button"
                onClick={() => setIsDestroyConfirmOpen(false)}
                className="flex-1 h-10 rounded-xl text-xs font-semibold text-slate-400 cursor-pointer"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => {
                  setIsDestroyConfirmOpen(false);
                  onDestroyRoom(room.internalId);
                }}
                className="flex-1 h-10 rounded-xl bg-rose-500 text-white text-xs font-bold cursor-pointer"
              >
                Destroy Room
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
