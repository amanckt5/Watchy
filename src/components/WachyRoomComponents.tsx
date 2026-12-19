import React, { useRef, useState } from 'react';
import {
  ArrowLeft,
  ArrowLeftRight,
  BellOff,
  ChevronDown,
  ChevronUp,
  Copy,
  Headphones,
  Info,
  Maximize2,
  MessageCircle,
  MessageSquare,
  Mic,
  MicOff,
  Minimize2,
  Pause,
  PhoneOff,
  Play,
  Send,
  Settings,
  Star,
  Users,
  Volume2,
  VolumeX,
  X
} from 'lucide-react';
import {
  RoomChatMessage,
  RoomParticipant,
  RoomParticipantVoiceState,
  WachyRoom
} from '../types/room';

const AVATAR_GRADIENTS = [
  'from-wachy-accent-active to-[#4834D4]',
  'from-[#00CEC9] to-[#0097A7]',
  'from-[#4F7CAC] to-[#2E527D]',
  'from-[#D97757] to-[#B45339]',
  'from-[#2E9F7B] to-[#1D6E55]',
  'from-[#8C6BB1] to-[#5E4085]'
];

const INACTIVE_VOICE_STATE: RoomParticipantVoiceState = {
  isMicMuted: false,
  isSpeaking: false,
  audioLevel: 0
};

function avatarGradientForUser(userId: string): string {
  let hash = 0;
  for (let i = 0; i < userId.length; i += 1) {
    hash = (hash * 31 + userId.charCodeAt(i)) | 0;
  }
  return AVATAR_GRADIENTS[Math.abs(hash) % AVATAR_GRADIENTS.length];
}

function initialsForName(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return '?';
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

export interface WachyParticipantAvatarProps {
  participant: RoomParticipant;
  voiceState: RoomParticipantVoiceState;
  isCurrentUser: boolean;
  isRoomAudioMuted: boolean;
  sizePx?: number;
  themeMode: 'dark' | 'light';
  showVoiceIndicators?: boolean;
  /** Future-ready slot outside speaking ring boundary so decorative frames never obscure mic state */
  decorationFrameSlot?: React.ReactNode;
}

export const WachyParticipantAvatar: React.FC<WachyParticipantAvatarProps> = ({
  participant,
  voiceState,
  isCurrentUser,
  isRoomAudioMuted,
  sizePx = 56,
  themeMode,
  showVoiceIndicators = true,
  decorationFrameSlot
}) => {
  const [imgFailed, setImgFailed] = useState(false);
  const isActivelySpeaking =
    showVoiceIndicators && voiceState.isSpeaking && !voiceState.isMicMuted && !isRoomAudioMuted;
  const intensity = Math.min(1, Math.max(0.25, voiceState.audioLevel || 0.6));
  const ringScale = (1.06 + intensity * 0.06).toFixed(3);
  const ringColor = isCurrentUser ? '#00CEC9' : '#6C5CE7';
  const outerSize = showVoiceIndicators ? sizePx + 12 : sizePx + 4;

  return (
    <div
      className="relative inline-flex items-center justify-center shrink-0 select-none"
      style={{ width: outerSize, height: outerSize }}
    >
      {/* Layer 1: Minimal circular speaking activity ring (Hangout voice only) */}
      {showVoiceIndicators && (
        <div
          aria-hidden="true"
          className={`absolute inset-0 rounded-full pointer-events-none ${
            isActivelySpeaking ? 'wachy-speaking-ring-active' : 'transition-colors duration-75'
          }`}
          style={{
            borderWidth: isActivelySpeaking ? '2.5px' : '1px',
            borderStyle: 'solid',
            borderColor: isActivelySpeaking
              ? ringColor
              : themeMode === 'light'
              ? 'rgba(15, 23, 42, 0.14)'
              : 'rgba(255, 255, 255, 0.14)',
            ['--wachy-ring-scale' as string]: ringScale
          }}
        />
      )}

      {/* Layer 2: Future-ready decorative frame slot (null by default) */}
      {decorationFrameSlot && (
        <div className="absolute inset-0 pointer-events-none flex items-center justify-center">
          {decorationFrameSlot}
        </div>
      )}

      {/* Layer 3: Core circular avatar with resilient fallback */}
      <div
        className={`relative rounded-full overflow-hidden flex items-center justify-center bg-gradient-to-br ${avatarGradientForUser(
          participant.userId
        )}`}
        style={{ width: sizePx, height: sizePx }}
      >
        {participant.avatarUrl && !imgFailed ? (
          <img
            src={participant.avatarUrl}
            alt={participant.displayName}
            referrerPolicy="no-referrer"
            onError={() => setImgFailed(true)}
            className="w-full h-full object-cover"
          />
        ) : (
          <span
            className="font-bold text-white"
            style={{ fontSize: sizePx >= 72 ? 22 : sizePx >= 56 ? 17 : 13 }}
          >
            {initialsForName(participant.displayName)}
          </span>
        )}
      </div>

      {/* Subtle Host Crown Marker */}
      {participant.isOwner && (
        <div
          title="Room Host"
          className={`absolute top-0.5 right-0.5 rounded-full bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent flex items-center justify-center border ${
            themeMode === 'light' ? 'border-white' : 'border-[#12101A]'
          }`}
          style={{ width: sizePx >= 60 ? 20 : 16, height: sizePx >= 60 ? 20 : 16 }}
        >
          <Star className={sizePx >= 60 ? 'w-2.5 h-2.5 fill-current' : 'w-2 h-2 fill-current'} />
        </div>
      )}

      {/* Subtle Mic Muted Indicator (Hangout voice only) */}
      {showVoiceIndicators && voiceState.isMicMuted && (
        <div
          title="Muted"
          className={`absolute bottom-0.5 right-0.5 rounded-full flex items-center justify-center border ${
            themeMode === 'light'
              ? 'bg-white border-slate-200 text-rose-500'
              : 'bg-[#171724] border-white/15 text-rose-400'
          }`}
          style={{ width: sizePx >= 60 ? 20 : 16, height: sizePx >= 60 ? 20 : 16 }}
        >
          <MicOff className={sizePx >= 60 ? 'w-2.5 h-2.5' : 'w-2 h-2'} />
        </div>
      )}
    </div>
  );
};

interface WachyRoomTopHeaderProps {
  themeMode: 'dark' | 'light';
  room: WachyRoom;
  canManageRoom: boolean;
  pendingRequestsCount: number;
  onCopyCode: () => void;
  onOpenRoomSettings: () => void;
  onOpenRoomInfo: () => void;
  onOpenParticipantsSheet: () => void;
  onRequestLeave: () => void;
}

export const WachyRoomTopHeader: React.FC<WachyRoomTopHeaderProps> = ({
  themeMode,
  room,
  canManageRoom,
  pendingRequestsCount,
  onCopyCode,
  onOpenRoomSettings,
  onOpenRoomInfo,
  onOpenParticipantsSheet,
  onRequestLeave
}) => {
  const typeLabel = room.roomType === 'WATCH_PARTY' ? 'Watch Party' : 'Hangout';
  const privacyLabel = room.privacy === 'PRIVATE' ? 'Private' : 'Public';

  return (
    <header
      className={`px-2.5 py-2 border-b flex items-center justify-between shrink-0 ${
        themeMode === 'light'
          ? 'bg-white border-slate-200 text-slate-900'
          : 'bg-[#12101A] border-white/10 text-white'
      }`}
    >
      <div className="flex items-center space-x-1.5 min-w-0 flex-1">
        <button
          type="button"
          onClick={onRequestLeave}
          className={`min-w-[44px] min-h-[44px] rounded-full flex items-center justify-center shrink-0 cursor-pointer transition ${
            themeMode === 'light' ? 'hover:bg-slate-100' : 'hover:bg-white/10'
          }`}
          title="Leave Room"
          aria-label="Leave Room"
        >
          <ArrowLeft className="w-5 h-5" />
        </button>

        <div className="min-w-0 flex-1">
          <div className="text-sm font-bold truncate leading-tight">{room.title}</div>
          <div className="flex items-center space-x-1.5 text-[11px] text-slate-400 truncate">
            <span className="truncate">
              {typeLabel} · {privacyLabel} · {room.participants.length} inside
            </span>
            <button
              type="button"
              onClick={onCopyCode}
              className="inline-flex items-center space-x-0.5 font-mono font-bold text-wachy-accent-active hover:underline shrink-0 cursor-pointer"
              title="Copy Room Code"
            >
              <span>#{room.roomCode}</span>
              <Copy className="w-2.5 h-2.5" />
            </button>
          </div>
        </div>
      </div>

      <div className="flex items-center shrink-0">
        <button
          type="button"
          onClick={onOpenRoomInfo}
          className={`min-w-[40px] min-h-[40px] rounded-xl flex items-center justify-center cursor-pointer transition ${
            themeMode === 'light' ? 'hover:bg-slate-100 text-slate-600' : 'hover:bg-white/10 text-slate-300'
          }`}
          title="Room Info"
          aria-label="Room Info"
        >
          <Info className="w-4 h-4" />
        </button>

        <button
          type="button"
          onClick={onOpenParticipantsSheet}
          className={`relative min-w-[40px] min-h-[40px] rounded-xl flex items-center justify-center cursor-pointer transition ${
            themeMode === 'light' ? 'hover:bg-slate-100 text-slate-700' : 'hover:bg-white/10 text-slate-200'
          }`}
          title="Participants"
          aria-label="Participants"
        >
          <Users className="w-4 h-4" />
          <span className="absolute top-1 right-0.5 min-w-[16px] h-4 px-1 rounded-full bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent text-[9px] font-bold flex items-center justify-center">
            {room.participants.length}
          </span>
        </button>

        <button
          type="button"
          onClick={onOpenRoomSettings}
          className={`relative min-w-[40px] min-h-[40px] rounded-xl flex items-center justify-center cursor-pointer transition ${
            themeMode === 'light' ? 'hover:bg-slate-100 text-slate-700' : 'hover:bg-white/10 text-slate-200'
          }`}
          title="Room Settings"
          aria-label="Room Settings"
        >
          <Settings className="w-4 h-4 text-wachy-accent-active" />
          {canManageRoom && pendingRequestsCount > 0 && (
            <span className="absolute top-1 right-1 w-4 h-4 rounded-full bg-rose-500 text-white text-[9px] font-bold flex items-center justify-center">
              {pendingRequestsCount}
            </span>
          )}
        </button>
      </div>
    </header>
  );
};

interface HangoutRoomViewProps {
  themeMode: 'dark' | 'light';
  room: WachyRoom;
  currentUserId: string;
  voiceStatesByUserId: Record<string, RoomParticipantVoiceState>;
  isVoiceAudioMuted: boolean;
  chatMessages: RoomChatMessage[];
  onWaveParticipant: (participant: RoomParticipant) => void;
  onOpenParticipantsSheet: () => void;
}

export const HangoutRoomView: React.FC<HangoutRoomViewProps> = ({
  themeMode,
  room,
  currentUserId,
  voiceStatesByUserId,
  isVoiceAudioMuted,
  chatMessages,
  onWaveParticipant,
  onOpenParticipantsSheet
}) => {
  const isVoiceEnabled = room.isVoiceEnabled !== false;
  const orderedParticipants = [...room.participants].sort((a, b) => {
    if (a.userId === currentUserId) return -1;
    if (b.userId === currentUserId) return 1;
    if (a.isOwner !== b.isOwner) return a.isOwner ? -1 : 1;
    return 0;
  });
  const visibleStageMembers = orderedParticipants.slice(0, 16);

  return (
    <div className="flex-1 flex flex-col min-h-0 overflow-hidden">
      {/* Primary Hangout Voice & Lounge Stage (Zero Video UI) */}
      <div
        className={`px-3.5 py-3 border-b shrink-0 space-y-2.5 ${
          themeMode === 'light'
            ? 'bg-slate-50/90 border-slate-200'
            : 'bg-[#151423] border-white/10'
        }`}
      >
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center space-x-2 min-w-0">
            <div className="w-7 h-7 rounded-lg bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/15 text-wachy-accent-active flex items-center justify-center shrink-0">
              <Headphones className="w-4 h-4" />
            </div>
            <div className="min-w-0">
              <div className="text-xs font-bold leading-tight">Voice Lounge</div>
              <div className="text-[11px] text-slate-400 truncate">
                {!isVoiceEnabled
                  ? 'Voice disabled by host · Text hangout'
                  : room.participants.length <= 1
                  ? 'Waiting for friends · Tap below to chat'
                  : `${room.participants.length} hanging out · Tap someone to wave`}
              </div>
            </div>
          </div>

          <button
            type="button"
            onClick={onOpenParticipantsSheet}
            className={`px-2.5 py-1 rounded-lg border text-[11px] font-semibold shrink-0 cursor-pointer transition ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 text-slate-700 hover:bg-slate-100'
                : 'bg-white/5 border-white/15 text-slate-200 hover:bg-white/10'
            }`}
          >
            All ({room.participants.length})
          </button>
        </div>

        <div className="flex items-center space-x-3 overflow-x-auto no-scrollbar pb-0.5">
          {visibleStageMembers.map((member) => {
            const isSelf = member.userId === currentUserId;
            const vState = voiceStatesByUserId[member.userId] || INACTIVE_VOICE_STATE;
            return (
              <button
                key={`hangout_stage_${member.userId}`}
                type="button"
                onClick={() => (!isSelf ? onWaveParticipant(member) : onOpenParticipantsSheet())}
                className="flex flex-col items-center shrink-0 w-14 cursor-pointer group"
                title={!isSelf ? `Tap to wave to ${member.displayName}` : 'You'}
              >
                <WachyParticipantAvatar
                  participant={member}
                  voiceState={vState}
                  isCurrentUser={isSelf}
                  isRoomAudioMuted={isVoiceAudioMuted}
                  sizePx={46}
                  themeMode={themeMode}
                  showVoiceIndicators={isVoiceEnabled}
                />
                <span className="text-[10px] font-semibold truncate w-full text-center mt-1">
                  {isSelf ? 'You' : member.displayName.split(' ')[0]}
                </span>
              </button>
            );
          })}
        </div>
      </div>

      {/* Main Group Chat Feed */}
      <div className="flex-1 overflow-y-auto custom-scrollbar px-4 py-3 space-y-2.5">
        {chatMessages.length === 0 ? (
          <div className="h-full flex items-center justify-center py-12">
            <p className="text-xs text-slate-400 text-center">
              Say hello to kick off the conversation.
            </p>
          </div>
        ) : (
          chatMessages.map((msg) => (
            <CommunalRoomChatLine
              key={msg.id}
              message={msg}
              roomOwnerId={room.ownerId}
              themeMode={themeMode}
            />
          ))
        )}
      </div>
    </div>
  );
};

interface WatchPartyRoomViewProps {
  themeMode: 'dark' | 'light';
  room: WachyRoom;
  currentUserId: string;
  isVideoSoundMuted: boolean;
  isMockPlaying: boolean;
  mockProgressFraction: number;
  isVideoFullscreen: boolean;
  isNoDisturbance: boolean;
  isChatPanelOpen: boolean;
  chatMessages: RoomChatMessage[];
  chatDraft: string;
  onChatDraftChange: (v: string) => void;
  onSendChat: () => void;
  canManageVideo: boolean;
  canControlPlayback: boolean;
  canSendChat: boolean;
  onPlaybackRestricted: () => void;
  onToggleMockPlayPause: () => void;
  onSeekMockProgress: (value: number) => void;
  onToggleVideoSound: () => void;
  onSetVideoFullscreen: (next: boolean) => void;
  onToggleNoDisturbance: () => void;
  onToggleChatPanel: () => void;
  onChangeVideoSource: () => void;
  onWaveParticipant: (participant: RoomParticipant) => void;
  onOpenParticipantsSheet: () => void;
}

export const WatchPartyRoomView: React.FC<WatchPartyRoomViewProps> = ({
  themeMode,
  room,
  currentUserId,
  isVideoSoundMuted,
  isMockPlaying,
  mockProgressFraction,
  isVideoFullscreen,
  isNoDisturbance,
  isChatPanelOpen,
  chatMessages,
  chatDraft,
  onChatDraftChange,
  onSendChat,
  canManageVideo,
  canControlPlayback,
  canSendChat,
  onPlaybackRestricted,
  onToggleMockPlayPause,
  onSeekMockProgress,
  onToggleVideoSound,
  onSetVideoFullscreen,
  onToggleNoDisturbance,
  onToggleChatPanel,
  onChangeVideoSource,
  onWaveParticipant,
  onOpenParticipantsSheet
}) => {
  const [showControls, setShowControls] = useState(true);
  const [thumbFailed, setThumbFailed] = useState(false);
  const [isQuickReplyOpen, setIsQuickReplyOpen] = useState(false);
  const pinchStartDistanceRef = useRef<number | null>(null);

  const totalMinutes = 169; // 2h 49m mock timeline
  const elapsedMinutes = Math.round(mockProgressFraction * totalMinutes);
  const elapsedHrs = Math.floor(elapsedMinutes / 60);
  const elapsedMins = String(elapsedMinutes % 60).padStart(2, '0');
  const elapsedLabel = `${elapsedHrs}:${elapsedMins}:00`;

  const orderedParticipants = [...room.participants].sort((a, b) => {
    if (a.userId === currentUserId) return -1;
    if (b.userId === currentUserId) return 1;
    if (a.isOwner !== b.isOwner) return a.isOwner ? -1 : 1;
    return 0;
  });

  const handleTouchStart = (e: React.TouchEvent<HTMLDivElement>) => {
    if (e.touches.length === 2) {
      const dx = e.touches[0].clientX - e.touches[1].clientX;
      const dy = e.touches[0].clientY - e.touches[1].clientY;
      pinchStartDistanceRef.current = Math.hypot(dx, dy);
    }
  };

  const handleTouchMove = (e: React.TouchEvent<HTMLDivElement>) => {
    if (e.touches.length === 2 && pinchStartDistanceRef.current) {
      const dx = e.touches[0].clientX - e.touches[1].clientX;
      const dy = e.touches[0].clientY - e.touches[1].clientY;
      const dist = Math.hypot(dx, dy);
      const ratio = dist / pinchStartDistanceRef.current;
      if (!isVideoFullscreen && ratio > 1.15) {
        pinchStartDistanceRef.current = null;
        onSetVideoFullscreen(true);
      } else if (isVideoFullscreen && ratio < 0.85) {
        pinchStartDistanceRef.current = null;
        onSetVideoFullscreen(false);
      }
    }
  };

  const handleWheelZoom = (e: React.WheelEvent<HTMLDivElement>) => {
    if (e.ctrlKey || Math.abs(e.deltaY) >= 40) {
      if (!isVideoFullscreen && e.deltaY < -30) {
        onSetVideoFullscreen(true);
      } else if (isVideoFullscreen && e.deltaY > 30) {
        onSetVideoFullscreen(false);
      }
    }
  };

  const recentOverlayMessages = chatMessages.slice(-4);

  return (
    <div className="flex-1 flex flex-col min-h-0 overflow-hidden">
      {/* 1. Dominant Shared Private Cinema Stage */}
      <div
        onClick={() => setShowControls((prev) => !prev)}
        onDoubleClick={() => onSetVideoFullscreen(!isVideoFullscreen)}
        onTouchStart={handleTouchStart}
        onTouchMove={handleTouchMove}
        onTouchEnd={() => {
          pinchStartDistanceRef.current = null;
        }}
        onWheel={handleWheelZoom}
        className={`bg-[#07070D] text-white overflow-hidden select-none transition-all duration-200 ${
          isVideoFullscreen ? 'flex-1 w-full h-full relative' : 'relative w-full shrink-0 h-52'
        }`}
      >
        {room.videoSource?.thumbnailUrl && !thumbFailed ? (
          <img
            src={room.videoSource.thumbnailUrl}
            alt={room.videoSource.title}
            referrerPolicy="no-referrer"
            onError={() => setThumbFailed(true)}
            className="absolute inset-0 w-full h-full object-cover opacity-40"
          />
        ) : (
          <div className="absolute inset-0 bg-gradient-to-br from-[#1F193A] via-[#121124] to-[#0A0A12]" />
        )}

        {/* Ambient Center Video Label */}
        <div className="relative z-10 h-full flex flex-col items-center justify-center px-6 text-center pointer-events-none">
          <div className="text-[11px] font-semibold text-white/75">
            {room.videoSource?.platform || 'Video'} · Watch Party
          </div>
          <div
            className={`font-bold truncate max-w-[290px] mt-0.5 ${
              isVideoFullscreen ? 'text-base' : 'text-sm'
            }`}
          >
            {room.videoSource?.title || room.title}
          </div>
          <div className="text-[10px] text-white/55 mt-0.5">
            {isMockPlaying
              ? isVideoFullscreen
                ? 'Playing Live (Cinema Mode)'
                : 'Mock Playback Active · Double-click or pinch to fullscreen'
              : 'Playback Paused (Mock Preview)'}
          </div>
        </div>

        {/* Non-Intrusive Fullscreen Overlay Chat (Hidden by No Disturbance) */}
        {isVideoFullscreen && !isNoDisturbance && recentOverlayMessages.length > 0 && (
          <div
            className={`absolute left-3.5 z-25 max-w-[66%] space-y-1 pointer-events-none transition-all ${
              showControls ? 'bottom-16' : 'bottom-4'
            }`}
          >
            {recentOverlayMessages.map((msg) =>
              msg.senderId === 'system' ? (
                <div
                  key={`ov_${msg.id}`}
                  className="text-[10px] text-white/50 truncate drop-shadow-[0_1px_4px_rgba(0,0,0,0.95)]"
                >
                  {msg.content}
                </div>
              ) : (
                <div
                  key={`ov_${msg.id}`}
                  className="text-[11px] leading-tight truncate drop-shadow-[0_1px_4px_rgba(0,0,0,0.95)]"
                >
                  <span
                    className={`font-bold mr-1 ${
                      msg.isSelf ? 'text-[#00CEC9]' : 'text-[#B8AEFF]'
                    }`}
                  >
                    {msg.isSelf ? 'You:' : `${msg.senderName.split(' ')[0]}:`}
                  </span>
                  <span className="text-white/90">{msg.content}</span>
                </div>
              )
            )}
          </div>
        )}

        {/* Minimal Overlaid Playback Controls */}
        {showControls && (
          <div
            onClick={(e) => e.stopPropagation()}
            className="absolute inset-0 z-20 bg-gradient-to-b from-black/55 via-transparent to-black/80 p-3 flex flex-col justify-between"
          >
            {/* Top Overlay Actions */}
            <div className="flex items-center justify-between gap-2">
              {canManageVideo && !isVideoFullscreen ? (
                <button
                  type="button"
                  onClick={onChangeVideoSource}
                  className="px-2.5 py-1 rounded-lg bg-white/15 hover:bg-white/25 text-white text-[11px] font-semibold inline-flex items-center space-x-1 cursor-pointer transition"
                >
                  <ArrowLeftRight className="w-3.5 h-3.5" />
                  <span>Change Video</span>
                </button>
              ) : isVideoFullscreen ? (
                <div className="text-xs font-semibold text-white/90 truncate flex-1">
                  {room.videoSource?.title || room.title}
                </div>
              ) : (
                <span />
              )}

              <div className="flex items-center space-x-1.5 shrink-0">
                {isVideoFullscreen && (
                  <>
                    <button
                      type="button"
                      onClick={onToggleNoDisturbance}
                      className={`px-2.5 py-1 rounded-lg border text-[11px] font-semibold inline-flex items-center space-x-1 cursor-pointer transition ${
                        isNoDisturbance
                          ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/85 border-white/50 text-white'
                          : 'bg-black/40 border-white/20 text-white/90 hover:bg-black/60'
                      }`}
                      title="Toggle overlay chats on video"
                    >
                      {isNoDisturbance ? (
                        <BellOff className="w-3.5 h-3.5" />
                      ) : (
                        <MessageSquare className="w-3.5 h-3.5" />
                      )}
                      <span>No Disturbance</span>
                    </button>

                    {!isNoDisturbance && canSendChat && (
                      <button
                        type="button"
                        onClick={() => setIsQuickReplyOpen((v) => !v)}
                        className="w-8 h-8 rounded-lg bg-white/15 hover:bg-white/25 text-white flex items-center justify-center cursor-pointer"
                        title="Reply in fullscreen"
                      >
                        <Send className="w-3.5 h-3.5" />
                      </button>
                    )}
                  </>
                )}

                <button
                  type="button"
                  onClick={() => {
                    const next = !isVideoFullscreen;
                    if (!next) setIsQuickReplyOpen(false);
                    onSetVideoFullscreen(next);
                  }}
                  className="w-8 h-8 rounded-lg bg-black/40 hover:bg-black/60 text-white flex items-center justify-center cursor-pointer"
                  title={isVideoFullscreen ? 'Exit Fullscreen' : 'Fullscreen Video'}
                >
                  {isVideoFullscreen ? <Minimize2 className="w-4 h-4" /> : <Maximize2 className="w-4 h-4" />}
                </button>
              </div>
            </div>

            {/* Center Play/Pause */}
            <div className="flex justify-center">
              <button
                type="button"
                onClick={() =>
                  canControlPlayback ? onToggleMockPlayPause() : onPlaybackRestricted()
                }
                className={`w-12 h-12 rounded-full text-white flex items-center justify-center shadow-lg cursor-pointer transition active:scale-95 ${
                  canControlPlayback
                    ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/90 hover:bg-wachy-accent'
                    : 'bg-white/20 hover:bg-white/30'
                }`}
                title={
                  canControlPlayback
                    ? isMockPlaying
                      ? 'Pause'
                      : 'Play'
                    : 'Host controls playback'
                }
              >
                {isMockPlaying ? <Pause className="w-5 h-5" /> : <Play className="w-5 h-5 ml-0.5" />}
              </button>
            </div>

            {/* Bottom Seek Bar + Quick Reply in Fullscreen + Video Sound */}
            <div className="space-y-1.5">
              {isVideoFullscreen && isQuickReplyOpen && !isNoDisturbance && canSendChat && (
                <div className="max-w-[75%] flex items-center space-x-1.5 bg-black/60 border border-white/15 rounded-full px-3 py-1">
                  <input
                    type="text"
                    value={chatDraft}
                    onChange={(e) => onChatDraftChange(e.target.value)}
                    onKeyDown={(e) => {
                      if (e.key === 'Enter' && chatDraft.trim()) {
                        onSendChat();
                        setIsQuickReplyOpen(false);
                      }
                    }}
                    placeholder="Send chat..."
                    className="flex-1 bg-transparent text-[11px] text-white outline-none placeholder:text-white/50"
                  />
                  <button
                    type="button"
                    disabled={!chatDraft.trim()}
                    onClick={() => {
                      if (chatDraft.trim()) {
                        onSendChat();
                        setIsQuickReplyOpen(false);
                      }
                    }}
                    className="text-[#00CEC9] disabled:text-white/35 cursor-pointer"
                  >
                    <Send className="w-3.5 h-3.5" />
                  </button>
                </div>
              )}

              <input
                type="range"
                min={0}
                max={1000}
                value={Math.round(mockProgressFraction * 1000)}
                onChange={(e) => {
                  if (!canControlPlayback) {
                    onPlaybackRestricted();
                    return;
                  }
                  onSeekMockProgress(Number(e.target.value) / 1000);
                }}
                aria-label="Mock playback progress"
                className="w-full h-1.5 accent-wachy-accent-active cursor-pointer"
              />
              <div className="flex items-center justify-between text-[10px] font-mono text-white/85">
                <span>
                  {elapsedLabel} / 2:49:00 · Live Sync{!canControlPlayback ? ' (Host)' : ''}
                </span>
                <button
                  type="button"
                  onClick={onToggleVideoSound}
                  className="p-1 rounded hover:bg-white/15 cursor-pointer"
                  title={isVideoSoundMuted ? 'Unmute Video' : 'Mute Video'}
                >
                  {isVideoSoundMuted ? <VolumeX className="w-3.5 h-3.5" /> : <Volume2 className="w-3.5 h-3.5" />}
                </button>
              </div>
            </div>
          </div>
        )}
      </div>

      {!isVideoFullscreen && (
        <>
          {/* 2. Clean Compact Participant Strip (Zero mic/speaking rings in Watch Party) */}
          <div
            className={`px-3 py-2 border-b flex items-center space-x-2.5 overflow-x-auto no-scrollbar shrink-0 ${
              themeMode === 'light' ? 'bg-white border-slate-200' : 'bg-[#12101A] border-white/10'
            }`}
          >
            {orderedParticipants.slice(0, 12).map((member) => {
              const isSelf = member.userId === currentUserId;
              return (
                <button
                  key={`strip_${member.userId}`}
                  type="button"
                  onClick={() => (!isSelf ? onWaveParticipant(member) : onOpenParticipantsSheet())}
                  className="flex flex-col items-center shrink-0 w-12 cursor-pointer group"
                  title={!isSelf ? `Tap to wave to ${member.displayName}` : 'You'}
                >
                  <WachyParticipantAvatar
                    participant={member}
                    voiceState={INACTIVE_VOICE_STATE}
                    isCurrentUser={isSelf}
                    isRoomAudioMuted={false}
                    sizePx={40}
                    themeMode={themeMode}
                    showVoiceIndicators={false}
                  />
                  <span className="text-[10px] font-medium truncate w-full text-center mt-0.5">
                    {isSelf ? 'You' : member.displayName.split(' ')[0]}
                  </span>
                </button>
              );
            })}

            <button
              type="button"
              onClick={onOpenParticipantsSheet}
              className={`px-2.5 py-2 rounded-xl text-center shrink-0 cursor-pointer transition ${
                themeMode === 'light'
                  ? 'bg-slate-100 hover:bg-slate-200 text-slate-700'
                  : 'bg-white/5 hover:bg-white/10 text-slate-300'
              }`}
            >
              <div className="text-xs font-bold text-wachy-accent-active">{room.participants.length}</div>
              <div className="text-[9px] text-slate-400">People</div>
            </button>
          </div>

          {/* 3. Secondary Collapsible / Expandable Group Text Chat Panel */}
          <button
            type="button"
            onClick={onToggleChatPanel}
            className={`px-3.5 py-2 border-b flex items-center justify-between text-left shrink-0 cursor-pointer ${
              themeMode === 'light'
                ? 'bg-slate-50 border-slate-200 hover:bg-slate-100'
                : 'bg-[#171525] border-white/10 hover:bg-[#1E1C30]'
            }`}
          >
            <div className="flex items-center space-x-2 min-w-0 flex-1">
              <MessageCircle className="w-4 h-4 text-wachy-accent-active shrink-0" />
              <span className="text-xs font-semibold truncate">
                {isChatPanelOpen
                  ? `Room Chat (${chatMessages.length})`
                  : chatMessages.length > 0
                  ? `${chatMessages[chatMessages.length - 1].senderName}: ${chatMessages[chatMessages.length - 1].content}`
                  : 'Room Chat · Tap to expand'}
              </span>
            </div>
            {isChatPanelOpen ? (
              <ChevronDown className="w-4 h-4 text-slate-400 shrink-0" />
            ) : (
              <ChevronUp className="w-4 h-4 text-slate-400 shrink-0" />
            )}
          </button>

          {isChatPanelOpen ? (
            <div className="flex-1 overflow-y-auto custom-scrollbar px-3.5 py-2.5 space-y-2.5">
              {chatMessages.length === 0 ? (
                <p className="text-xs text-slate-400 text-center py-6">
                  No room messages yet. React or chat while watching.
                </p>
              ) : (
                chatMessages.map((msg) => (
                  <CommunalRoomChatLine
                    key={msg.id}
                    message={msg}
                    roomOwnerId={room.ownerId}
                    themeMode={themeMode}
                  />
                ))
              )}
            </div>
          ) : (
            <div className="flex-1 flex flex-col items-center justify-center p-4 text-center">
              <p className="text-xs text-slate-400">
                Cinema mode focused · Tap Room Chat above to open conversation
              </p>
            </div>
          )}
        </>
      )}
    </div>
  );
};

interface CommunalRoomChatLineProps {
  message: RoomChatMessage;
  roomOwnerId: string;
  themeMode: 'dark' | 'light';
}

export const CommunalRoomChatLine: React.FC<CommunalRoomChatLineProps> = ({
  message,
  roomOwnerId,
  themeMode
}) => {
  if (message.senderId === 'system') {
    return (
      <div
        className={`text-center text-[11px] py-0.5 ${
          themeMode === 'light' ? 'text-slate-500/75' : 'text-slate-400/60'
        }`}
      >
        {message.content}
      </div>
    );
  }

  const isHost = message.senderId === roomOwnerId;

  if (message.isSelf) {
    return (
      <div className="flex justify-end">
        <div
          className={`max-w-[82%] px-3 py-2 rounded-2xl rounded-br-xs border space-y-0.5 ${
            themeMode === 'light'
              ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/12 border-wachy-accent-active/25 text-slate-900'
              : 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/22 border-wachy-accent-active/35 text-white'
          }`}
        >
          <div className="flex items-baseline space-x-1.5">
            <span className="text-[11px] font-bold text-wachy-accent-active dark:text-wachy-accent-light">You</span>
            {isHost && <span className="text-[9px] font-semibold text-[#00CEC9]">Host</span>}
            <span className="text-[9px] text-slate-400">{message.timestampLabel}</span>
          </div>
          <p className="text-xs leading-snug break-words">{message.content}</p>
        </div>
      </div>
    );
  }

  return (
    <div className="flex items-end space-x-2">
      <div
        className={`w-6 h-6 rounded-full flex items-center justify-center text-[9px] font-bold text-white shrink-0 bg-gradient-to-br ${avatarGradientForUser(
          message.senderId
        )}`}
      >
        {initialsForName(message.senderName)}
      </div>

      <div
        className={`max-w-[80%] px-3 py-2 rounded-2xl rounded-bl-xs border space-y-0.5 ${
          themeMode === 'light'
            ? 'bg-white border-slate-200 text-slate-800'
            : 'bg-[#1A192A] border-white/10 text-slate-100'
        }`}
      >
        <div className="flex items-baseline space-x-1.5">
          <span className="text-[11px] font-bold">{message.senderName}</span>
          {isHost && <span className="text-[9px] font-semibold text-[#00CEC9]">Host</span>}
          <span className="text-[9px] text-slate-400">{message.timestampLabel}</span>
        </div>
        <p className="text-xs leading-snug break-words">{message.content}</p>
      </div>
    </div>
  );
};

interface WachyRoomBottomBarProps {
  themeMode: 'dark' | 'light';
  isHangout: boolean;
  isVoiceEnabled: boolean;
  canUseMic: boolean;
  canSendChat: boolean;
  chatDraft: string;
  onChatDraftChange: (v: string) => void;
  onSendChat: () => void;
  showComposer: boolean;
  isMicMuted: boolean;
  isVoiceAudioMuted: boolean;
  isChatVisible: boolean;
  onToggleMic: () => void;
  onToggleVoiceAudio: () => void;
  onToggleChat: () => void;
  onOpenRoomInfo: () => void;
  onRequestLeave: () => void;
}

export const WachyRoomBottomBar: React.FC<WachyRoomBottomBarProps> = ({
  themeMode,
  isHangout,
  isVoiceEnabled,
  canUseMic,
  canSendChat,
  chatDraft,
  onChatDraftChange,
  onSendChat,
  showComposer,
  isMicMuted,
  isVoiceAudioMuted,
  isChatVisible,
  onToggleMic,
  onToggleVoiceAudio,
  onToggleChat,
  onOpenRoomInfo,
  onRequestLeave
}) => {
  return (
    <div
      className={`border-t shrink-0 ${
        themeMode === 'light' ? 'bg-white border-slate-200' : 'bg-[#12101A] border-white/10'
      }`}
    >
      {showComposer && (
        <div className="px-3 pt-2.5 pb-1.5 flex items-center space-x-2">
          <input
            type="text"
            value={chatDraft}
            disabled={!canSendChat}
            onChange={(e) => onChatDraftChange(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === 'Enter' && canSendChat && chatDraft.trim()) {
                onSendChat();
              }
            }}
            placeholder={canSendChat ? 'Message everyone in room...' : 'Group chat is turned off by host'}
            className={`flex-1 h-10 px-3.5 rounded-full border text-xs outline-none ${
              !canSendChat ? 'opacity-60 cursor-not-allowed' : ''
            } ${
              themeMode === 'light'
                ? 'bg-slate-50 border-slate-200 focus:border-wachy-accent-active'
                : 'bg-[#1A1A28] border-[#2A2A40] focus:border-wachy-accent-active'
            }`}
          />
          <button
            type="button"
            disabled={!canSendChat || !chatDraft.trim()}
            onClick={onSendChat}
            className={`w-10 h-10 rounded-full flex items-center justify-center shrink-0 transition ${
              canSendChat && chatDraft.trim()
                ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent cursor-pointer'
                : 'bg-slate-500/20 text-slate-400 cursor-not-allowed'
            }`}
            aria-label="Send message"
          >
            <Send className="w-4 h-4" />
          </button>
        </div>
      )}

      {/* Room Control Dock: Mic & Voice Audio appear ONLY in Hangout Rooms */}
      <div className="px-2 py-1.5 flex items-center justify-around">
        {isHangout && (
          <>
            <button
              type="button"
              onClick={onToggleMic}
              className={`min-w-[48px] min-h-[44px] px-1.5 rounded-xl flex flex-col items-center justify-center cursor-pointer transition ${
                !canUseMic
                  ? 'text-slate-400'
                  : isMicMuted
                  ? 'text-rose-500'
                  : 'text-emerald-500'
              }`}
            >
              {isMicMuted || !canUseMic ? <MicOff className="w-4 h-4" /> : <Mic className="w-4 h-4" />}
              <span className="text-[10px] font-semibold mt-0.5 whitespace-nowrap">
                {!canUseMic ? 'Mic Locked' : isMicMuted ? 'Mic Off' : 'Mic On'}
              </span>
            </button>

            <button
              type="button"
              onClick={onToggleVoiceAudio}
              disabled={!isVoiceEnabled}
              className={`min-w-[48px] min-h-[44px] px-1.5 rounded-xl flex flex-col items-center justify-center transition ${
                !isVoiceEnabled
                  ? 'text-slate-500 opacity-55 cursor-not-allowed'
                  : isVoiceAudioMuted
                  ? 'text-slate-400 cursor-pointer'
                  : themeMode === 'light'
                  ? 'text-slate-700 cursor-pointer'
                  : 'text-slate-200 cursor-pointer'
              }`}
            >
              {isVoiceAudioMuted || !isVoiceEnabled ? (
                <VolumeX className="w-4 h-4" />
              ) : (
                <Volume2 className="w-4 h-4" />
              )}
              <span className="text-[10px] font-medium mt-0.5 whitespace-nowrap">
                {!isVoiceEnabled ? 'Voice Off' : isVoiceAudioMuted ? 'Audio Off' : 'Audio'}
              </span>
            </button>
          </>
        )}

        <button
          type="button"
          onClick={onToggleChat}
          className={`min-w-[48px] min-h-[44px] px-1.5 rounded-xl flex flex-col items-center justify-center cursor-pointer transition ${
            isChatVisible ? 'text-wachy-accent-active dark:text-wachy-accent-light' : 'text-slate-400'
          }`}
        >
          <MessageSquare className="w-4 h-4" />
          <span className="text-[10px] font-semibold mt-0.5 whitespace-nowrap">Chat</span>
        </button>

        <button
          type="button"
          onClick={onOpenRoomInfo}
          className={`min-w-[48px] min-h-[44px] px-1.5 rounded-xl flex flex-col items-center justify-center cursor-pointer transition ${
            themeMode === 'light' ? 'text-slate-600' : 'text-slate-300'
          }`}
        >
          <Info className="w-4 h-4" />
          <span className="text-[10px] font-medium mt-0.5 whitespace-nowrap">Info</span>
        </button>

        <button
          type="button"
          onClick={onRequestLeave}
          className="min-w-[48px] min-h-[44px] px-1.5 rounded-xl flex flex-col items-center justify-center text-rose-500 cursor-pointer transition"
        >
          <PhoneOff className="w-4 h-4" />
          <span className="text-[10px] font-bold mt-0.5 whitespace-nowrap">Leave</span>
        </button>
      </div>
    </div>
  );
};

interface RoomParticipantsModalProps {
  themeMode: 'dark' | 'light';
  room: WachyRoom;
  currentUserId: string;
  voiceStatesByUserId: Record<string, RoomParticipantVoiceState>;
  isVoiceAudioMuted: boolean;
  onWaveParticipant: (participant: RoomParticipant) => void;
  onClose: () => void;
}

export const RoomParticipantsModal: React.FC<RoomParticipantsModalProps> = ({
  themeMode,
  room,
  currentUserId,
  voiceStatesByUserId,
  isVoiceAudioMuted,
  onWaveParticipant,
  onClose
}) => {
  const showVoice = room.roomType === 'HANGOUT' && room.isVoiceEnabled !== false;

  return (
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
            <h4 className="text-sm font-bold">Participants ({room.participants.length})</h4>
            <p className="text-[10px] text-slate-400">
              Tap Wave to connect & save to Recent People
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="text-slate-400 hover:text-white cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="flex-1 overflow-y-auto custom-scrollbar space-y-2 pr-1">
          {room.participants.map((member) => {
            const isSelf = member.userId === currentUserId;
            const isAdmin = room.admins.some((a) => a.userId === member.userId);
            const vState = showVoice
              ? voiceStatesByUserId[member.userId] || INACTIVE_VOICE_STATE
              : INACTIVE_VOICE_STATE;
            const isSpeakingNow =
              showVoice && vState.isSpeaking && !vState.isMicMuted && !isVoiceAudioMuted;

            return (
              <div
                key={`modal_p_${member.userId}`}
                className={`p-2.5 rounded-2xl border flex items-center justify-between gap-2.5 ${
                  themeMode === 'light' ? 'bg-slate-50 border-slate-200' : 'bg-white/5 border-white/10'
                }`}
              >
                <div className="flex items-center space-x-2.5 min-w-0">
                  <WachyParticipantAvatar
                    participant={member}
                    voiceState={vState}
                    isCurrentUser={isSelf}
                    isRoomAudioMuted={isVoiceAudioMuted}
                    sizePx={38}
                    themeMode={themeMode}
                    showVoiceIndicators={showVoice}
                  />
                  <div className="min-w-0">
                    <div className="text-xs font-semibold truncate">
                      {isSelf ? `${member.displayName} (You)` : member.displayName}
                    </div>
                    <div className="text-[10px] text-slate-400 truncate">
                      @{member.username}
                      {member.isOwner ? ' · Host' : isAdmin ? ' · Admin' : ''}
                      {showVoice ? (isSpeakingNow ? ' · Speaking' : vState.isMicMuted ? ' · Muted' : '') : ''}
                    </div>
                  </div>
                </div>

                {!isSelf && (
                  <button
                    type="button"
                    onClick={() => onWaveParticipant(member)}
                    className="px-3 py-1.5 rounded-xl border border-wachy-accent-active/40 text-wachy-accent-active dark:text-wachy-accent-light text-[11px] font-bold shrink-0 cursor-pointer hover:bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10"
                  >
                    Wave
                  </button>
                )}
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
};

interface RoomInfoModalProps {
  themeMode: 'dark' | 'light';
  room: WachyRoom;
  onCopyCode: () => void;
  onClose: () => void;
}

export const RoomInfoModal: React.FC<RoomInfoModalProps> = ({
  themeMode,
  room,
  onCopyCode,
  onClose
}) => {
  return (
    <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-end justify-center">
      <div
        className={`w-full rounded-t-3xl p-5 border-t shadow-2xl space-y-3 ${
          themeMode === 'light'
            ? 'bg-white border-slate-200 text-slate-900'
            : 'bg-[#151528] border-[#2A2A44] text-white'
        }`}
      >
        <div className="flex items-center justify-between">
          <h4 className="text-sm font-bold">Room Info</h4>
          <button type="button" onClick={onClose} className="text-slate-400 hover:text-white cursor-pointer">
            <X className="w-4 h-4" />
          </button>
        </div>

        <div
          className={`p-3.5 rounded-2xl border space-y-2 text-xs ${
            themeMode === 'light' ? 'bg-slate-50 border-slate-200' : 'bg-white/5 border-white/10'
          }`}
        >
          <div className="flex justify-between gap-2">
            <span className="text-slate-400">Room Name</span>
            <span className="font-semibold text-right truncate">{room.title}</span>
          </div>
          <div className="flex justify-between gap-2">
            <span className="text-slate-400">Experience</span>
            <span className="font-semibold">
              {room.roomType === 'WATCH_PARTY' ? 'Watch Party' : 'Hangout Room'}
            </span>
          </div>
          <div className="flex justify-between gap-2">
            <span className="text-slate-400">Privacy</span>
            <span className="font-semibold">{room.privacy === 'PRIVATE' ? 'Private' : 'Public'}</span>
          </div>
          <div className="flex justify-between gap-2">
            <span className="text-slate-400">Host</span>
            <span className="font-semibold">
              {room.ownerName} (@{room.ownerUsername})
            </span>
          </div>
          <div className="flex justify-between gap-2">
            <span className="text-slate-400">People Inside</span>
            <span className="font-semibold">{room.participants.length}</span>
          </div>
          {room.roomType === 'WATCH_PARTY' && room.videoSource && (
            <div className="flex justify-between gap-2">
              <span className="text-slate-400 shrink-0">Video Source</span>
              <span className="font-semibold truncate text-right">
                {room.videoSource.platform} · {room.videoSource.title}
              </span>
            </div>
          )}
        </div>

        <button
          type="button"
          onClick={onCopyCode}
          className={`w-full h-10 rounded-xl border text-xs font-bold inline-flex items-center justify-center space-x-1.5 cursor-pointer ${
            themeMode === 'light'
              ? 'border-slate-200 hover:bg-slate-100'
              : 'border-white/15 hover:bg-white/10'
          }`}
        >
          <Copy className="w-3.5 h-3.5" />
          <span>Copy #{room.roomCode}</span>
        </button>
      </div>
    </div>
  );
};

interface LeaveRoomConfirmModalProps {
  themeMode: 'dark' | 'light';
  roomTitle: string;
  isOwner: boolean;
  onConfirmLeave: () => void;
  onCancel: () => void;
}

export const LeaveRoomConfirmModal: React.FC<LeaveRoomConfirmModalProps> = ({
  themeMode,
  roomTitle,
  isOwner,
  onConfirmLeave,
  onCancel
}) => {
  return (
    <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
      <div
        className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl space-y-3 ${
          themeMode === 'light'
            ? 'bg-white border-slate-200 text-slate-900'
            : 'bg-[#151528] border-[#2A2A44] text-white'
        }`}
      >
        <h4 className="text-sm font-bold">Leave room?</h4>
        <p className="text-xs text-slate-400 leading-relaxed">
          {isOwner
            ? `You will leave "${roomTitle}". Your host ownership stays intact and the room remains active until you destroy it.`
            : `You will leave "${roomTitle}". You can rejoin anytime while the room is active.`}
        </p>
        <div className="flex space-x-2">
          <button
            type="button"
            onClick={onCancel}
            className="flex-1 h-10 rounded-xl text-xs font-semibold text-slate-400 cursor-pointer"
          >
            Stay
          </button>
          <button
            type="button"
            onClick={onConfirmLeave}
            className="flex-1 h-10 rounded-xl bg-rose-500 text-white text-xs font-bold cursor-pointer"
          >
            Leave Room
          </button>
        </div>
      </div>
    </div>
  );
};
