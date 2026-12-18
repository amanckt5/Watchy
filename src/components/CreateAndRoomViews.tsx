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
  Mic,
  MicOff,
  Copy,
  Send,
  Shield,
  Trash2,
  UserPlus,
  Check,
  Radio,
  PlusCircle,
  MessageSquare,
  ChevronDown,
  ChevronUp
} from 'lucide-react';
import {
  PrivateJoinRequest,
  RoomChatMessage,
  RoomInvitation,
  RoomPermissionSet,
  RoomPrivacyOption,
  WachyRoom
} from '../types/room';
import {
  canUserApproveRequests,
  canUserInvite,
  canUserManageVideo,
  DIRECTORY_PEERS,
  FUTURE_VIDEO_SOURCES,
  isRoomOwner,
  validateNumericPassword,
  validateVideoLink
} from '../utils/roomLifecycle';
import { PermissionType } from './PermissionDialogPreview';

interface CreateRoomScreenProps {
  themeMode: 'dark' | 'light';
  onCreateRoom: (params: {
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
      return <Play className="w-4 h-4 text-[#6C5CE7]" />;
  }
}

export const CreateRoomScreen: React.FC<CreateRoomScreenProps> = ({
  themeMode,
  onCreateRoom,
  onNavigateBack
}) => {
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

  const derivedRoomType = videoValidation.kind === 'valid' ? 'WATCH_PARTY' : 'HANGOUT';

  const isFormValid =
    videoValidation.kind !== 'invalid' && passwordValidation.valid;

  const handleSubmit = () => {
    if (!isFormValid || isSubmitting) return;
    setIsSubmitting(true);
    setSubmitError(null);

    const res = onCreateRoom({
      videoUrlInput,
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
        {/* 1. Video Source (Optional) */}
        <div className="space-y-2">
          <label className="text-xs font-bold block">Video Source (Optional)</label>
          <div
            className={`flex items-center px-3 h-11 rounded-xl border transition ${
              videoValidation.kind === 'invalid'
                ? 'border-rose-500 bg-rose-500/5'
                : themeMode === 'light'
                ? 'bg-white border-slate-200 focus-within:border-[#6C5CE7]'
                : 'bg-[#171724] border-[#28283E] focus-within:border-[#6C5CE7]'
            }`}
          >
            <Link2 className="w-4 h-4 text-[#6C5CE7] shrink-0 mr-2" />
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
              Leave empty to start a Hangout Room, or paste a YouTube, Vimeo, Twitch, or direct .mp4/.m3u8 link.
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
                <div className="w-16 h-11 rounded-lg bg-[#6C5CE7]/25 flex items-center justify-center shrink-0">
                  <Play className="w-5 h-5 text-[#6C5CE7]" />
                </div>
              )}
              <div className="min-w-0 flex-1">
                <div className="text-[10px] font-bold text-[#6C5CE7] uppercase">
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
                ? 'border-[#6C5CE7] bg-[#6C5CE7]/10'
                : themeMode === 'light'
                ? 'bg-white border-slate-200'
                : 'bg-[#171724] border-[#28283E]'
            }`}
          >
            <Globe className={`w-4 h-4 ${privacy === 'PUBLIC' ? 'text-[#6C5CE7]' : 'text-slate-400'}`} />
            <div className="flex-1 min-w-0">
              <div className="text-xs font-bold">Public</div>
              <div className="text-[11px] text-slate-400">Visible in Discover feed • Anyone can join</div>
            </div>
            <div
              className={`w-4 h-4 rounded-full border-2 flex items-center justify-center ${
                privacy === 'PUBLIC' ? 'border-[#6C5CE7]' : 'border-slate-500'
              }`}
            >
              {privacy === 'PUBLIC' && <div className="w-2 h-2 rounded-full bg-[#6C5CE7]" />}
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
                ? 'border-[#6C5CE7] bg-[#6C5CE7]/10'
                : themeMode === 'light'
                ? 'bg-white border-slate-200'
                : 'bg-[#171724] border-[#28283E]'
            }`}
          >
            <Lock className={`w-4 h-4 ${privacy === 'PRIVATE' ? 'text-[#6C5CE7]' : 'text-slate-400'}`} />
            <div className="flex-1 min-w-0">
              <div className="text-xs font-bold">Private</div>
              <div className="text-[11px] text-slate-400">
                Hidden from Discover • Numeric password & approval
              </div>
            </div>
            <div
              className={`w-4 h-4 rounded-full border-2 flex items-center justify-center ${
                privacy === 'PRIVATE' ? 'border-[#6C5CE7]' : 'border-slate-500'
              }`}
            >
              {privacy === 'PRIVATE' && <div className="w-2 h-2 rounded-full bg-[#6C5CE7]" />}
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
                    ? 'bg-white border-slate-200 focus-within:border-[#6C5CE7]'
                    : 'bg-[#171724] border-[#28283E] focus-within:border-[#6C5CE7]'
                }`}
              >
                <Lock className="w-4 h-4 text-[#6C5CE7] shrink-0 mr-2" />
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
              ? 'bg-[#6C5CE7] hover:bg-[#5849DF] text-white shadow-lg shadow-[#6C5CE7]/25 active:scale-[0.98] cursor-pointer'
              : themeMode === 'light'
              ? 'bg-slate-200 text-slate-400 cursor-not-allowed'
              : 'bg-white/10 text-slate-500 cursor-not-allowed'
          }`}
        >
          {derivedRoomType === 'WATCH_PARTY' ? (
            <Play className="w-4 h-4" />
          ) : (
            <Headphones className="w-4 h-4" />
          )}
          <span>{isSubmitting ? 'Creating Room...' : 'Create Room'}</span>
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
  onApproveRequest: (requestId: string) => void;
  onRejectRequest: (requestId: string) => void;
  onSimulateJoinRequest: (roomId: string) => void;
  onSendInvite: (roomId: string, peerId: string) => void;
  onRevokeInvite: (invitationId: string) => void;
  onUpdateAdminPermissions: (roomId: string, peerId: string, perms: RoomPermissionSet) => void;
  onDestroyRoom: (roomId: string) => void;
  onLeaveRoom: () => void;
  onOpenGlobalChat: () => void;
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
  onApproveRequest,
  onRejectRequest,
  onSimulateJoinRequest,
  onSendInvite,
  onRevokeInvite,
  onUpdateAdminPermissions,
  onDestroyRoom,
  onLeaveRoom,
  onOpenGlobalChat
}) => {
  // Silent Join: Mic ALWAYS muted on entry; permission requested JIT on Unmute click only
  const [isMicMuted, setIsMicMuted] = useState(true);
  const [pendingUnmute, setPendingUnmute] = useState(false);
  const [chatDraft, setChatDraft] = useState('');
  const [isVideoPickerOpen, setIsVideoPickerOpen] = useState(false);
  const [videoPickerUrl, setVideoPickerUrl] = useState('');
  const [isManageModalOpen, setIsManageModalOpen] = useState(false);
  const [isDestroyConfirmOpen, setIsDestroyConfirmOpen] = useState(false);

  useEffect(() => {
    setIsMicMuted(true);
    setPendingUnmute(false);
  }, [room?.internalId]);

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

  const videoPickerValidation = useMemo(
    () => validateVideoLink(videoPickerUrl),
    [videoPickerUrl]
  );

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
          className="px-4 py-2 rounded-xl bg-[#6C5CE7] text-white text-xs font-bold cursor-pointer"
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
  const canOpenManage = owner || canApprove || canInvite;

  const pendingRequestsForRoom = joinRequests.filter(
    (r) => r.roomId === room.internalId && r.status === 'PENDING'
  );
  const pendingInvitesForRoom = invitations.filter(
    (i) => i.roomId === room.internalId && i.status === 'PENDING'
  );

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

  return (
    <div
      className={`flex-1 flex flex-col relative select-none h-full min-h-[100dvh] overflow-hidden ${
        themeMode === 'light' ? 'bg-[#F8F8FC] text-slate-900' : 'bg-[#0E0E12] text-white'
      }`}
    >
      {/* Top Bar */}
      <header
        className={`px-3 py-2.5 border-b flex items-center justify-between shrink-0 ${
          themeMode === 'light'
            ? 'bg-white border-slate-200 text-slate-900'
            : 'bg-[#12101A] border-white/10 text-white'
        }`}
      >
        <div className="flex items-center space-x-2 min-w-0 flex-1">
          <button
            type="button"
            onClick={onLeaveRoom}
            className={`w-8 h-8 rounded-full flex items-center justify-center shrink-0 cursor-pointer ${
              themeMode === 'light' ? 'hover:bg-slate-100' : 'hover:bg-white/10'
            }`}
            title="Leave Room"
          >
            <ArrowLeft className="w-4 h-4" />
          </button>
          <div className="min-w-0 flex-1">
            <div className="flex items-center space-x-1.5">
              <span className="text-xs font-bold truncate">{room.title}</span>
              <span className="text-[9px] px-1.5 py-0.5 rounded bg-[#6C5CE7]/20 text-[#6C5CE7] font-bold shrink-0">
                {room.roomType === 'WATCH_PARTY' ? 'Watch Party' : 'Hangout'}
              </span>
            </div>
            <div className="flex items-center space-x-2 text-[10px] text-slate-400">
              <span>
                {room.privacy === 'PRIVATE' ? 'Private' : 'Public'} • {room.participants.length} in room
              </span>
              <button
                type="button"
                onClick={() => {
                  navigator.clipboard?.writeText(room.roomCode);
                  onShowToast(`Copied code ${room.roomCode}`);
                }}
                className="inline-flex items-center space-x-1 font-mono font-bold text-[#6C5CE7] cursor-pointer"
                title="Copy Room Code"
              >
                <Copy className="w-2.5 h-2.5" />
                <span>{room.roomCode}</span>
              </button>
            </div>
          </div>
        </div>

        <div className="flex items-center space-x-1 shrink-0">
          {canOpenManage && (
            <button
              type="button"
              onClick={() => setIsManageModalOpen(true)}
              className={`relative w-8 h-8 rounded-xl flex items-center justify-center cursor-pointer ${
                themeMode === 'light' ? 'hover:bg-slate-100' : 'hover:bg-white/10'
              }`}
              title="Room Access & Controls"
            >
              <Shield className="w-4 h-4 text-[#6C5CE7]" />
              {pendingRequestsForRoom.length > 0 && (
                <span className="absolute -top-0.5 -right-0.5 w-4 h-4 rounded-full bg-rose-500 text-white text-[9px] font-bold flex items-center justify-center">
                  {pendingRequestsForRoom.length}
                </span>
              )}
            </button>
          )}
          <button
            type="button"
            onClick={onOpenGlobalChat}
            className={`w-8 h-8 rounded-xl flex items-center justify-center cursor-pointer ${
              themeMode === 'light' ? 'hover:bg-slate-100' : 'hover:bg-white/10'
            }`}
            title="Global Chat"
          >
            <MessageSquare className="w-4 h-4" />
          </button>
        </div>
      </header>

      {/* Main Content */}
      <div className="flex-1 overflow-y-auto custom-scrollbar px-4 py-3 space-y-3">
        {/* Stage: Watch Party vs Hangout */}
        {room.roomType === 'WATCH_PARTY' && room.videoSource ? (
          <div className="rounded-2xl overflow-hidden bg-[#10101A] border border-white/15 text-white">
            <div className="h-40 relative flex flex-col items-center justify-center p-4 text-center bg-gradient-to-br from-[#1F193A] to-[#0D0D16]">
              {room.videoSource.thumbnailUrl && (
                <img
                  src={room.videoSource.thumbnailUrl}
                  alt={room.videoSource.title}
                  referrerPolicy="no-referrer"
                  className="absolute inset-0 w-full h-full object-cover opacity-35"
                />
              )}
              <div className="relative z-10 flex flex-col items-center space-y-1.5 max-w-full">
                <span className="text-[10px] font-bold px-2 py-0.5 rounded bg-[#6C5CE7]/80">
                  {room.videoSource.platform} • Watch Party
                </span>
                <Play className="w-9 h-9 text-white" />
                <div className="text-xs font-bold truncate max-w-[260px]">
                  {room.videoSource.title}
                </div>
                <div className="text-[10px] text-slate-300 truncate max-w-[260px]">
                  {room.videoSource.normalizedUrl}
                </div>
              </div>
            </div>
            {canManageVideo && (
              <div className="px-3 py-2 flex items-center justify-between bg-black/40 text-[11px]">
                <span className="text-slate-300">Synced playback ready</span>
                <button
                  type="button"
                  onClick={() => {
                    setVideoPickerUrl(room.videoSource?.rawUrl || '');
                    setIsVideoPickerOpen(true);
                  }}
                  className="font-bold text-[#A29BFE] hover:underline cursor-pointer"
                >
                  Change Video
                </button>
              </div>
            )}
          </div>
        ) : (
          <div
            className={`rounded-2xl p-4 border text-center space-y-2.5 ${
              themeMode === 'light'
                ? 'bg-white border-slate-200'
                : 'bg-[#151524] border-[#6C5CE7]/30'
            }`}
          >
            <div className="w-11 h-11 rounded-full bg-[#6C5CE7]/15 text-[#6C5CE7] mx-auto flex items-center justify-center">
              <Headphones className="w-5 h-5" />
            </div>
            <div>
              <div className="text-sm font-bold">Hangout Room</div>
              <p className="text-[11px] text-slate-400">
                Talk and chat together. No video is playing right now.
              </p>
            </div>

            <div className="flex flex-wrap justify-center gap-1.5">
              {room.participants.slice(0, 4).map((p) => (
                <span
                  key={p.userId}
                  className={`inline-flex items-center space-x-1 px-2 py-0.5 rounded-full text-[10px] font-semibold border ${
                    themeMode === 'light'
                      ? 'bg-slate-50 border-slate-200 text-slate-700'
                      : 'bg-white/5 border-white/10 text-slate-200'
                  }`}
                >
                  <span className="w-1.5 h-1.5 rounded-full bg-emerald-500" />
                  <span>{p.displayName}</span>
                </span>
              ))}
            </div>

            {canManageVideo && (
              <button
                type="button"
                onClick={() => {
                  setVideoPickerUrl('');
                  setIsVideoPickerOpen(true);
                }}
                className="inline-flex items-center space-x-1.5 px-3.5 py-2 rounded-xl bg-[#6C5CE7] hover:bg-[#5849DF] text-white text-xs font-bold cursor-pointer"
              >
                <PlusCircle className="w-3.5 h-3.5" />
                <span>Select Video Source</span>
              </button>
            )}
          </div>
        )}

        {/* JIT Mic Control Card */}
        <div
          className={`p-3 rounded-2xl border flex items-center justify-between ${
            themeMode === 'light'
              ? 'bg-white border-slate-200'
              : 'bg-[#151524] border-[#242438]'
          }`}
        >
          <div className="flex items-center space-x-2.5 min-w-0">
            <div
              className={`w-9 h-9 rounded-full flex items-center justify-center shrink-0 ${
                isMicMuted ? 'bg-rose-500/15 text-rose-500' : 'bg-emerald-500/15 text-emerald-500'
              }`}
            >
              {isMicMuted ? <MicOff className="w-4 h-4" /> : <Mic className="w-4 h-4" />}
            </div>
            <div className="min-w-0">
              <div className="text-xs font-bold truncate">
                {isMicMuted ? 'Microphone Muted' : 'Microphone Active'}
              </div>
              <div className="text-[10px] text-slate-400 truncate">
                {isMicMuted ? 'Silent join • Tap to unmute' : 'Voice active in room'}
              </div>
            </div>
          </div>

          <button
            type="button"
            onClick={handleToggleMic}
            className={`px-3 py-1.5 rounded-xl text-[11px] font-bold flex items-center space-x-1 shrink-0 cursor-pointer ${
              isMicMuted
                ? 'bg-[#6C5CE7] text-white'
                : 'bg-rose-500 text-white'
            }`}
          >
            {isMicMuted ? <MicOff className="w-3 h-3" /> : <Mic className="w-3 h-3" />}
            <span>{isMicMuted ? 'Unmute Mic' : 'Mute Mic'}</span>
          </button>
        </div>

        {/* Room Chat */}
        <div className="space-y-2">
          <div className="text-xs font-bold">Room Chat</div>
          {chatMessages.length === 0 ? (
            <p className="text-[11px] text-slate-400">Say hello to everyone in the room.</p>
          ) : (
            <div className="space-y-2">
              {chatMessages.map((msg) => (
                <div
                  key={msg.id}
                  className={`p-2.5 rounded-xl text-xs ${
                    msg.isSelf
                      ? 'bg-[#6C5CE7]/15 border border-[#6C5CE7]/30'
                      : themeMode === 'light'
                      ? 'bg-white border border-slate-200'
                      : 'bg-[#151524] border border-white/10'
                  }`}
                >
                  <div className="flex items-center justify-between mb-0.5">
                    <span
                      className={`font-bold text-[11px] ${
                        msg.senderId === 'system' ? 'text-[#6C5CE7]' : ''
                      }`}
                    >
                      {msg.senderName}
                    </span>
                    <span className="text-[10px] text-slate-400">{msg.timestampLabel}</span>
                  </div>
                  <p className="text-[11.5px] leading-snug">{msg.content}</p>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* Chat Input */}
      <div
        className={`p-3 border-t flex items-center space-x-2 shrink-0 ${
          themeMode === 'light' ? 'bg-white border-slate-200' : 'bg-[#12101A] border-white/10'
        }`}
      >
        <input
          type="text"
          value={chatDraft}
          onChange={(e) => setChatDraft(e.target.value)}
          onKeyDown={(e) => {
            if (e.key === 'Enter' && chatDraft.trim()) {
              onSendChatMessage(room.internalId, chatDraft);
              setChatDraft('');
            }
          }}
          placeholder="Message room..."
          className={`flex-1 h-10 px-3 rounded-full border text-xs outline-none ${
            themeMode === 'light'
              ? 'bg-slate-50 border-slate-200 focus:border-[#6C5CE7]'
              : 'bg-[#1A1A28] border-[#2A2A40] focus:border-[#6C5CE7]'
          }`}
        />
        <button
          type="button"
          disabled={!chatDraft.trim()}
          onClick={() => {
            if (chatDraft.trim()) {
              onSendChatMessage(room.internalId, chatDraft);
              setChatDraft('');
            }
          }}
          className={`w-10 h-10 rounded-full flex items-center justify-center transition ${
            chatDraft.trim()
              ? 'bg-[#6C5CE7] text-white cursor-pointer'
              : 'bg-slate-500/20 text-slate-400 cursor-not-allowed'
          }`}
        >
          <Send className="w-4 h-4" />
        </button>
      </div>

      {/* Select / Transition Video Source Modal */}
      {isVideoPickerOpen && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <div
            className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl space-y-3 ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 text-slate-900'
                : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <div className="flex items-center justify-between">
              <h4 className="text-sm font-bold">Select Video Source</h4>
              <button
                type="button"
                onClick={() => setIsVideoPickerOpen(false)}
                className="text-slate-400 hover:text-white cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
            <p className="text-[11px] text-slate-400">
              Paste a playable link to transition this room into a Watch Party without changing its room code or participants.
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
                    ? 'bg-[#6C5CE7] text-white cursor-pointer'
                    : 'bg-slate-500/20 text-slate-400 cursor-not-allowed'
                }`}
              >
                Start Watch Party
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Manage Access, Requests, Invitations & Admin Permissions Modal */}
      {isManageModalOpen && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-end justify-center">
          <div
            className={`w-full rounded-t-3xl p-5 max-h-[82%] flex flex-col border-t shadow-2xl ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 text-slate-900'
                : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <div className="flex items-center justify-between pb-3 border-b border-slate-200 dark:border-white/10 mb-3 shrink-0">
              <div>
                <h4 className="text-sm font-bold">Room Access & Controls</h4>
                <p className="text-[10px] text-slate-400">
                  Code {room.roomCode} • {room.privacy === 'PRIVATE' ? 'Private' : 'Public'}
                </p>
              </div>
              <button
                type="button"
                onClick={() => setIsManageModalOpen(false)}
                className="text-slate-400 hover:text-white cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="flex-1 overflow-y-auto custom-scrollbar space-y-4 pr-1">
              {/* Pending Join Requests */}
              {canApprove && (
                <div className="space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold">
                      Pending Join Requests ({pendingRequestsForRoom.length})
                    </span>
                    {room.privacy === 'PRIVATE' && (
                      <button
                        type="button"
                        onClick={() => onSimulateJoinRequest(room.internalId)}
                        className="text-[10px] font-semibold text-[#6C5CE7] hover:underline cursor-pointer"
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
                            className="px-2.5 py-1 rounded-lg bg-[#6C5CE7] text-white text-[10px] font-bold cursor-pointer"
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
                    <UserPlus className="w-3.5 h-3.5 text-[#6C5CE7]" />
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
                            className="px-2.5 py-1 rounded-lg bg-[#6C5CE7] text-white text-[10px] font-bold cursor-pointer"
                          >
                            Invite
                          </button>
                        )}
                      </div>
                    );
                  })}
                </div>
              )}

              {/* Granular Admin Permissions (Owner Only) */}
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
                        {(
                          [
                            ['canApproveJoinRequests', 'Approve Join Requests'],
                            ['canInviteUsers', 'Invite Users'],
                            ['canManageVideo', 'Manage Video Source']
                          ] as Array<[keyof RoomPermissionSet, string]>
                        ).map(([key, label]) => (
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
                              className="accent-[#6C5CE7]"
                            />
                          </label>
                        ))}
                      </div>
                    );
                  })}

                  <button
                    type="button"
                    onClick={() => {
                      setIsManageModalOpen(false);
                      setIsDestroyConfirmOpen(true);
                    }}
                    className="w-full h-10 rounded-xl bg-rose-500 hover:bg-rose-600 text-white text-xs font-bold flex items-center justify-center space-x-1.5 cursor-pointer"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                    <span>Destroy Room</span>
                  </button>
                </div>
              )}
            </div>
          </div>
        </div>
      )}

      {/* Destroy Room Confirmation */}
      {isDestroyConfirmOpen && (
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
