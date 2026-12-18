import React, { useState } from 'react';
import {
  ArrowLeft,
  ArrowLeftRight,
  ChevronDown,
  ChevronUp,
  Copy,
  Film,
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
  Radio,
  Send,
  Shield,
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
  'from-[#6C5CE7] to-[#4834D4]',
  'from-[#00CEC9] to-[#0097A7]',
  'from-[#4F7CAC] to-[#2E527D]',
  'from-[#D97757] to-[#B45339]',
  'from-[#2E9F7B] to-[#1D6E55]',
  'from-[#8C6BB1] to-[#5E4085]'
];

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
  decorationFrameSlot
}) => {
  const [imgFailed, setImgFailed] = useState(false);
  const isActivelySpeaking =
    voiceState.isSpeaking && !voiceState.isMicMuted && !isRoomAudioMuted;
  const intensity = Math.min(1, Math.max(0.25, voiceState.audioLevel || 0.6));
  const ringScale = (1.06 + intensity * 0.06).toFixed(3);
  const ringColor = isCurrentUser ? '#00CEC9' : '#6C5CE7';
  const outerSize = sizePx + 12;

  return (
    <div
      className="relative inline-flex items-center justify-center shrink-0 select-none"
      style={{ width: outerSize, height: outerSize }}
    >
      {/* Layer 1: Minimal circular speaking activity ring (NO spikes, NO equalizer bars, NO flashing glow) */}
      <div
        aria-hidden="true"
        className={`absolute inset-0 rounded-full pointer-events-none transition-colors duration-200 ${
          isActivelySpeaking ? 'wachy-speaking-ring-active' : ''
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
          className={`absolute top-0.5 right-0.5 rounded-full bg-[#6C5CE7] text-white flex items-center justify-center border ${
            themeMode === 'light' ? 'border-white' : 'border-[#12101A]'
          }`}
          style={{ width: sizePx >= 60 ? 20 : 16, height: sizePx >= 60 ? 20 : 16 }}
        >
          <Star className={sizePx >= 60 ? 'w-2.5 h-2.5 fill-current' : 'w-2 h-2 fill-current'} />
        </div>
      )}

      {/* Subtle Mic Muted Indicator */}
      {voiceState.isMicMuted && (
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
  onOpenManageRoom: () => void;
  onOpenRoomInfo: () => void;
  onOpenGlobalChat: () => void;
  onRequestLeave: () => void;
}

export const WachyRoomTopHeader: React.FC<WachyRoomTopHeaderProps> = ({
  themeMode,
  room,
  canManageRoom,
  pendingRequestsCount,
  onCopyCode,
  onOpenManageRoom,
  onOpenRoomInfo,
  onOpenGlobalChat,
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
              className="inline-flex items-center space-x-0.5 font-mono font-bold text-[#6C5CE7] hover:underline shrink-0 cursor-pointer"
              title="Copy Room Code"
            >
              <span>#{room.roomCode}</span>
              <Copy className="w-2.5 h-2.5" />
            </button>
          </div>
        </div>
      </div>

      <div className="flex items-center shrink-0">
        {canManageRoom && (
          <button
            type="button"
            onClick={onOpenManageRoom}
            className={`relative min-w-[40px] min-h-[40px] rounded-xl flex items-center justify-center cursor-pointer transition ${
              themeMode === 'light' ? 'hover:bg-slate-100' : 'hover:bg-white/10'
            }`}
            title="Manage Room"
            aria-label="Manage Room"
          >
            <Shield className="w-4 h-4 text-[#6C5CE7]" />
            {pendingRequestsCount > 0 && (
              <span className="absolute top-1 right-1 w-4 h-4 rounded-full bg-rose-500 text-white text-[9px] font-bold flex items-center justify-center">
                {pendingRequestsCount}
              </span>
            )}
          </button>
        )}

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
          onClick={onOpenGlobalChat}
          className={`min-w-[40px] min-h-[40px] rounded-xl flex items-center justify-center cursor-pointer transition ${
            themeMode === 'light' ? 'hover:bg-slate-100 text-slate-600' : 'hover:bg-white/10 text-slate-300'
          }`}
          title="Global Chat"
          aria-label="Global Chat"
        >
          <MessageSquare className="w-4 h-4" />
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
  isRoomAudioMuted: boolean;
  isMockVoicePreviewEnabled: boolean;
  chatMessages: RoomChatMessage[];
  canManageVideo: boolean;
  onToggleMockVoicePreview: () => void;
  onSelectVideoSource: () => void;
  onWaveParticipant: (participant: RoomParticipant) => void;
  onOpenParticipantsSheet: () => void;
}

export const HangoutRoomView: React.FC<HangoutRoomViewProps> = ({
  themeMode,
  room,
  currentUserId,
  voiceStatesByUserId,
  isRoomAudioMuted,
  isMockVoicePreviewEnabled,
  chatMessages,
  canManageVideo,
  onToggleMockVoicePreview,
  onSelectVideoSource,
  onWaveParticipant,
  onOpenParticipantsSheet
}) => {
  const orderedParticipants = [...room.participants].sort((a, b) => {
    if (a.userId === currentUserId) return -1;
    if (b.userId === currentUserId) return 1;
    if (a.isOwner !== b.isOwner) return a.isOwner ? -1 : 1;
    return a.displayName.localeCompare(b.displayName);
  });

  const visibleParticipants = orderedParticipants.slice(0, 9);
  const hiddenCount = Math.max(0, room.participants.length - visibleParticipants.length);
  const count = visibleParticipants.length;
  const avatarSize = count <= 2 ? 78 : count <= 4 ? 62 : 50;
  const gridClass =
    count <= 1
      ? 'grid-cols-1 max-w-[220px] mx-auto'
      : count <= 2
      ? 'grid-cols-2 gap-3'
      : count <= 4
      ? 'grid-cols-2 gap-3'
      : 'grid-cols-3 gap-2';

  return (
    <div className="flex-1 overflow-y-auto custom-scrollbar px-4 py-3.5 space-y-4">
      {/* Social Lounge Header */}
      <div className="flex items-center justify-between gap-2">
        <div className="min-w-0">
          <h3 className="text-base font-bold leading-tight">Social Lounge</h3>
          <p className="text-xs text-slate-400 truncate">
            {room.participants.length <= 1
              ? `Waiting for friends · Share #${room.roomCode}`
              : `${room.participants.length} people hanging out live`}
          </p>
        </div>

        <button
          type="button"
          onClick={onToggleMockVoicePreview}
          className={`px-2.5 py-1.5 rounded-xl border text-[11px] font-semibold inline-flex items-center space-x-1.5 shrink-0 whitespace-nowrap cursor-pointer transition ${
            isMockVoicePreviewEnabled
              ? 'bg-[#6C5CE7]/15 border-[#6C5CE7]/40 text-[#6C5CE7] dark:text-[#A29BFE]'
              : themeMode === 'light'
              ? 'bg-slate-100 border-slate-200 text-slate-600'
              : 'bg-white/5 border-white/10 text-slate-400'
          }`}
        >
          <Radio className="w-3.5 h-3.5" />
          <span>{isMockVoicePreviewEnabled ? 'Voice Preview On (Mock)' : 'Preview Voice (Mock)'}</span>
        </button>
      </div>

      {/* Dominant Participant Lounge Stage (No Video Player) */}
      <section
        className={`rounded-3xl p-4 border space-y-4 ${
          themeMode === 'light'
            ? 'bg-white border-slate-200 shadow-xs'
            : 'bg-[#151524] border-white/10'
        }`}
      >
        <div className={`grid ${gridClass}`}>
          {visibleParticipants.map((member) => {
            const isSelf = member.userId === currentUserId;
            const vState = voiceStatesByUserId[member.userId] || {
              isMicMuted: true,
              isSpeaking: false,
              audioLevel: 0
            };
            const isSpeakingNow = vState.isSpeaking && !vState.isMicMuted && !isRoomAudioMuted;

            const subLabel = isSpeakingNow
              ? 'Speaking'
              : vState.isMicMuted
              ? member.isOwner
                ? 'Host · Muted'
                : 'Muted'
              : member.isOwner
              ? 'Host'
              : 'Listening';

            return (
              <button
                key={member.userId}
                type="button"
                onClick={() => (!isSelf ? onWaveParticipant(member) : onOpenParticipantsSheet())}
                className={`rounded-2xl p-3 border flex flex-col items-center text-center space-y-1.5 transition cursor-pointer ${
                  isSpeakingNow
                    ? 'border-[#6C5CE7]/50 bg-[#6C5CE7]/8'
                    : isSelf
                    ? 'border-[#6C5CE7]/25 bg-[#6C5CE7]/5'
                    : themeMode === 'light'
                    ? 'bg-slate-50/75 border-slate-200/70 hover:border-[#6C5CE7]/40'
                    : 'bg-white/[0.03] border-white/5 hover:border-[#6C5CE7]/40'
                }`}
              >
                <WachyParticipantAvatar
                  participant={member}
                  voiceState={vState}
                  isCurrentUser={isSelf}
                  isRoomAudioMuted={isRoomAudioMuted}
                  sizePx={avatarSize}
                  themeMode={themeMode}
                />
                <div className="w-full min-w-0">
                  <div
                    className={`truncate ${
                      count > 4 ? 'text-[11px]' : 'text-xs'
                    } ${isSelf || member.isOwner ? 'font-bold' : 'font-semibold'}`}
                  >
                    {isSelf ? `${member.displayName} (You)` : member.displayName}
                  </div>
                  <div
                    className={`text-[10px] truncate ${
                      isSpeakingNow ? 'text-[#6C5CE7] dark:text-[#A29BFE] font-semibold' : 'text-slate-400'
                    }`}
                  >
                    {subLabel}
                  </div>
                </div>
              </button>
            );
          })}
        </div>

        <div className="flex items-center justify-between gap-2 pt-1">
          <button
            type="button"
            onClick={onOpenParticipantsSheet}
            className="text-[11px] font-semibold text-slate-400 hover:text-[#6C5CE7] cursor-pointer transition"
          >
            {hiddenCount > 0
              ? `+${hiddenCount} more · View all ${room.participants.length}`
              : `Tap someone to wave · All (${room.participants.length})`}
          </button>

          {canManageVideo && (
            <button
              type="button"
              onClick={onSelectVideoSource}
              className="px-3.5 py-2 rounded-xl bg-[#6C5CE7] hover:bg-[#5849DF] text-white text-xs font-bold inline-flex items-center space-x-1.5 whitespace-nowrap cursor-pointer transition active:scale-95"
            >
              <Film className="w-3.5 h-3.5" />
              <span>Watch Video</span>
            </button>
          )}
        </div>
      </section>

      {/* Secondary Communal Room Chat Feed (NOT DM bubbles) */}
      <section className="space-y-2.5">
        <div className="flex items-center justify-between">
          <h4 className="text-xs font-bold">Room Chat</h4>
          <span className="text-[11px] text-slate-400">{chatMessages.length} messages</span>
        </div>

        {chatMessages.length === 0 ? (
          <p className="text-xs text-slate-400">Say hello to kick off the conversation.</p>
        ) : (
          <div className="space-y-2.5">
            {chatMessages.map((msg) => (
              <CommunalRoomChatLine
                key={msg.id}
                message={msg}
                roomOwnerId={room.ownerId}
                themeMode={themeMode}
              />
            ))}
          </div>
        )}
      </section>
    </div>
  );
};

interface WatchPartyRoomViewProps {
  themeMode: 'dark' | 'light';
  room: WachyRoom;
  currentUserId: string;
  voiceStatesByUserId: Record<string, RoomParticipantVoiceState>;
  isRoomAudioMuted: boolean;
  isMockPlaying: boolean;
  mockProgressFraction: number;
  isTheaterExpanded: boolean;
  isChatPanelOpen: boolean;
  chatMessages: RoomChatMessage[];
  canManageVideo: boolean;
  onToggleMockPlayPause: () => void;
  onSeekMockProgress: (value: number) => void;
  onToggleRoomAudio: () => void;
  onToggleTheaterExpanded: () => void;
  onToggleChatPanel: () => void;
  onChangeVideoSource: () => void;
  onWaveParticipant: (participant: RoomParticipant) => void;
  onOpenParticipantsSheet: () => void;
}

export const WatchPartyRoomView: React.FC<WatchPartyRoomViewProps> = ({
  themeMode,
  room,
  currentUserId,
  voiceStatesByUserId,
  isRoomAudioMuted,
  isMockPlaying,
  mockProgressFraction,
  isTheaterExpanded,
  isChatPanelOpen,
  chatMessages,
  canManageVideo,
  onToggleMockPlayPause,
  onSeekMockProgress,
  onToggleRoomAudio,
  onToggleTheaterExpanded,
  onToggleChatPanel,
  onChangeVideoSource,
  onWaveParticipant,
  onOpenParticipantsSheet
}) => {
  const [showControls, setShowControls] = useState(true);
  const [thumbFailed, setThumbFailed] = useState(false);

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

  return (
    <div className="flex-1 flex flex-col min-h-0 overflow-hidden">
      {/* 1. Dominant Shared Private Cinema Stage */}
      <div
        onClick={() => setShowControls((prev) => !prev)}
        className={`relative w-full shrink-0 bg-[#0A0A12] text-white overflow-hidden select-none transition-all duration-200 ${
          isTheaterExpanded ? 'h-64' : 'h-48'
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
          <div className="text-sm font-bold truncate max-w-[280px] mt-0.5">
            {room.videoSource?.title || room.title}
          </div>
          <div className="text-[10px] text-white/55 mt-0.5">
            {isMockPlaying ? 'Mock Playback Active (UI Preview)' : 'Playback Paused (Mock Preview)'}
          </div>
        </div>

        {/* Non-Cluttering Overlaid Mock Controls */}
        {showControls && (
          <div
            onClick={(e) => e.stopPropagation()}
            className="absolute inset-0 z-20 bg-gradient-to-b from-black/55 via-transparent to-black/80 p-2.5 flex flex-col justify-between"
          >
            {/* Top Overlay Actions */}
            <div className="flex items-center justify-between">
              {canManageVideo ? (
                <button
                  type="button"
                  onClick={onChangeVideoSource}
                  className="px-2.5 py-1 rounded-lg bg-white/15 hover:bg-white/25 text-white text-[11px] font-semibold inline-flex items-center space-x-1 cursor-pointer transition"
                >
                  <ArrowLeftRight className="w-3.5 h-3.5" />
                  <span>Change Video</span>
                </button>
              ) : (
                <span />
              )}

              <button
                type="button"
                onClick={onToggleTheaterExpanded}
                className="w-8 h-8 rounded-lg bg-black/35 hover:bg-black/55 text-white flex items-center justify-center cursor-pointer"
                title={isTheaterExpanded ? 'Compact Video' : 'Expand Video'}
              >
                {isTheaterExpanded ? <Minimize2 className="w-4 h-4" /> : <Maximize2 className="w-4 h-4" />}
              </button>
            </div>

            {/* Center Play/Pause */}
            <div className="flex justify-center">
              <button
                type="button"
                onClick={onToggleMockPlayPause}
                className="w-12 h-12 rounded-full bg-[#6C5CE7]/90 hover:bg-[#5849DF] text-white flex items-center justify-center shadow-lg cursor-pointer transition active:scale-95"
                title={isMockPlaying ? 'Pause (Mock)' : 'Play (Mock)'}
              >
                {isMockPlaying ? <Pause className="w-5 h-5" /> : <Play className="w-5 h-5 ml-0.5" />}
              </button>
            </div>

            {/* Bottom Mock Seek Bar & Audio */}
            <div className="space-y-1">
              <input
                type="range"
                min={0}
                max={1000}
                value={Math.round(mockProgressFraction * 1000)}
                onChange={(e) => onSeekMockProgress(Number(e.target.value) / 1000)}
                aria-label="Mock playback progress"
                className="w-full h-1.5 accent-[#6C5CE7] cursor-pointer"
              />
              <div className="flex items-center justify-between text-[10px] font-mono text-white/85">
                <span>{elapsedLabel} / 2:49:00 · Mock Seek</span>
                <button
                  type="button"
                  onClick={onToggleRoomAudio}
                  className="p-1 rounded hover:bg-white/15 cursor-pointer"
                  title={isRoomAudioMuted ? 'Unmute Audio' : 'Mute Audio'}
                >
                  {isRoomAudioMuted ? <VolumeX className="w-3.5 h-3.5" /> : <Volume2 className="w-3.5 h-3.5" />}
                </button>
              </div>
            </div>
          </div>
        )}
      </div>

      {/* 2. Compact Participant Strip with Minimal Circular Speaking Rings */}
      <div
        className={`px-3 py-2 border-b flex items-center space-x-2.5 overflow-x-auto no-scrollbar shrink-0 ${
          themeMode === 'light' ? 'bg-white border-slate-200' : 'bg-[#12101A] border-white/10'
        }`}
      >
        {orderedParticipants.slice(0, 12).map((member) => {
          const isSelf = member.userId === currentUserId;
          const vState = voiceStatesByUserId[member.userId] || {
            isMicMuted: true,
            isSpeaking: false,
            audioLevel: 0
          };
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
                voiceState={vState}
                isCurrentUser={isSelf}
                isRoomAudioMuted={isRoomAudioMuted}
                sizePx={40}
                themeMode={themeMode}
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
          <div className="text-xs font-bold text-[#6C5CE7]">{room.participants.length}</div>
          <div className="text-[9px] text-slate-400">People</div>
        </button>
      </div>

      {/* 3. Secondary Collapsible / Expandable Communal Room Chat Panel */}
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
          <MessageCircle className="w-4 h-4 text-[#6C5CE7] shrink-0" />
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
      <div className="text-center text-[11px] text-slate-400 py-0.5">{message.content}</div>
    );
  }

  const isHost = message.senderId === roomOwnerId;

  return (
    <div className="flex items-start space-x-2.5">
      <div
        className={`mt-0.5 w-6 h-6 rounded-full flex items-center justify-center text-[9px] font-bold text-white shrink-0 bg-gradient-to-br ${avatarGradientForUser(
          message.senderId
        )}`}
      >
        {initialsForName(message.senderName)}
      </div>

      <div className="min-w-0 flex-1">
        <div className="flex items-baseline space-x-1.5">
          <span
            className={`text-xs font-bold ${
              message.isSelf
                ? 'text-[#6C5CE7] dark:text-[#A29BFE]'
                : themeMode === 'light'
                ? 'text-slate-900'
                : 'text-white'
            }`}
          >
            {message.isSelf ? `${message.senderName} (You)` : message.senderName}
          </span>
          {isHost && (
            <span className="text-[10px] font-semibold text-[#00CEC9]">Host</span>
          )}
          <span className="text-[10px] text-slate-400">{message.timestampLabel}</span>
        </div>
        <p
          className={`text-xs leading-snug break-words ${
            themeMode === 'light' ? 'text-slate-700' : 'text-slate-200'
          }`}
        >
          {message.content}
        </p>
      </div>
    </div>
  );
};

interface WachyRoomBottomBarProps {
  themeMode: 'dark' | 'light';
  chatDraft: string;
  onChatDraftChange: (v: string) => void;
  onSendChat: () => void;
  showComposer: boolean;
  isMicMuted: boolean;
  isRoomAudioMuted: boolean;
  participantCount: number;
  isChatVisible: boolean;
  onToggleMic: () => void;
  onToggleRoomAudio: () => void;
  onOpenParticipants: () => void;
  onToggleChat: () => void;
  onOpenRoomInfo: () => void;
  onRequestLeave: () => void;
}

export const WachyRoomBottomBar: React.FC<WachyRoomBottomBarProps> = ({
  themeMode,
  chatDraft,
  onChatDraftChange,
  onSendChat,
  showComposer,
  isMicMuted,
  isRoomAudioMuted,
  participantCount,
  isChatVisible,
  onToggleMic,
  onToggleRoomAudio,
  onOpenParticipants,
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
            onChange={(e) => onChatDraftChange(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === 'Enter' && chatDraft.trim()) {
                onSendChat();
              }
            }}
            placeholder="Message everyone in room..."
            className={`flex-1 h-10 px-3.5 rounded-full border text-xs outline-none ${
              themeMode === 'light'
                ? 'bg-slate-50 border-slate-200 focus:border-[#6C5CE7]'
                : 'bg-[#1A1A28] border-[#2A2A40] focus:border-[#6C5CE7]'
            }`}
          />
          <button
            type="button"
            disabled={!chatDraft.trim()}
            onClick={onSendChat}
            className={`w-10 h-10 rounded-full flex items-center justify-center shrink-0 transition ${
              chatDraft.trim()
                ? 'bg-[#6C5CE7] text-white cursor-pointer'
                : 'bg-slate-500/20 text-slate-400 cursor-not-allowed'
            }`}
            aria-label="Send message"
          >
            <Send className="w-4 h-4" />
          </button>
        </div>
      )}

      {/* Room Control Dock */}
      <div className="px-2 py-1.5 flex items-center justify-around">
        <button
          type="button"
          onClick={onToggleMic}
          className={`min-w-[46px] min-h-[44px] px-1.5 rounded-xl flex flex-col items-center justify-center cursor-pointer transition ${
            isMicMuted ? 'text-rose-500' : 'text-emerald-500'
          }`}
        >
          {isMicMuted ? <MicOff className="w-4 h-4" /> : <Mic className="w-4 h-4" />}
          <span className="text-[10px] font-semibold mt-0.5 whitespace-nowrap">
            {isMicMuted ? 'Mic Off' : 'Mic On'}
          </span>
        </button>

        <button
          type="button"
          onClick={onToggleRoomAudio}
          className={`min-w-[46px] min-h-[44px] px-1.5 rounded-xl flex flex-col items-center justify-center cursor-pointer transition ${
            isRoomAudioMuted ? 'text-slate-400' : themeMode === 'light' ? 'text-slate-700' : 'text-slate-200'
          }`}
        >
          {isRoomAudioMuted ? <VolumeX className="w-4 h-4" /> : <Volume2 className="w-4 h-4" />}
          <span className="text-[10px] font-medium mt-0.5 whitespace-nowrap">
            {isRoomAudioMuted ? 'Audio Off' : 'Audio'}
          </span>
        </button>

        <button
          type="button"
          onClick={onOpenParticipants}
          className={`min-w-[46px] min-h-[44px] px-1.5 rounded-xl flex flex-col items-center justify-center cursor-pointer transition ${
            themeMode === 'light' ? 'text-slate-600 hover:text-slate-900' : 'text-slate-300 hover:text-white'
          }`}
        >
          <Users className="w-4 h-4" />
          <span className="text-[10px] font-medium mt-0.5 whitespace-nowrap">
            People ({participantCount})
          </span>
        </button>

        <button
          type="button"
          onClick={onToggleChat}
          className={`min-w-[46px] min-h-[44px] px-1.5 rounded-xl flex flex-col items-center justify-center cursor-pointer transition ${
            isChatVisible ? 'text-[#6C5CE7] dark:text-[#A29BFE]' : 'text-slate-400'
          }`}
        >
          <MessageSquare className="w-4 h-4" />
          <span className="text-[10px] font-semibold mt-0.5 whitespace-nowrap">Chat</span>
        </button>

        <button
          type="button"
          onClick={onOpenRoomInfo}
          className={`min-w-[46px] min-h-[44px] px-1.5 rounded-xl flex flex-col items-center justify-center cursor-pointer transition ${
            themeMode === 'light' ? 'text-slate-600' : 'text-slate-300'
          }`}
        >
          <Info className="w-4 h-4" />
          <span className="text-[10px] font-medium mt-0.5 whitespace-nowrap">Info</span>
        </button>

        <button
          type="button"
          onClick={onRequestLeave}
          className="min-w-[46px] min-h-[44px] px-1.5 rounded-xl flex flex-col items-center justify-center text-rose-500 cursor-pointer transition"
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
  isRoomAudioMuted: boolean;
  onWaveParticipant: (participant: RoomParticipant) => void;
  onClose: () => void;
}

export const RoomParticipantsModal: React.FC<RoomParticipantsModalProps> = ({
  themeMode,
  room,
  currentUserId,
  voiceStatesByUserId,
  isRoomAudioMuted,
  onWaveParticipant,
  onClose
}) => {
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
            const vState = voiceStatesByUserId[member.userId] || {
              isMicMuted: true,
              isSpeaking: false,
              audioLevel: 0
            };
            const isSpeakingNow = vState.isSpeaking && !vState.isMicMuted && !isRoomAudioMuted;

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
                    isRoomAudioMuted={isRoomAudioMuted}
                    sizePx={38}
                    themeMode={themeMode}
                  />
                  <div className="min-w-0">
                    <div className="text-xs font-semibold truncate">
                      {isSelf ? `${member.displayName} (You)` : member.displayName}
                    </div>
                    <div className="text-[10px] text-slate-400 truncate">
                      @{member.username}
                      {member.isOwner ? ' · Host' : isAdmin ? ' · Admin' : ''}
                      {isSpeakingNow ? ' · Speaking' : vState.isMicMuted ? ' · Muted' : ''}
                    </div>
                  </div>
                </div>

                {!isSelf && (
                  <button
                    type="button"
                    onClick={() => onWaveParticipant(member)}
                    className="px-3 py-1.5 rounded-xl border border-[#6C5CE7]/40 text-[#6C5CE7] dark:text-[#A29BFE] text-[11px] font-bold shrink-0 cursor-pointer hover:bg-[#6C5CE7]/10"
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
  isMockVoicePreviewEnabled: boolean;
  onToggleMockVoicePreview: () => void;
  onCopyCode: () => void;
  onClose: () => void;
}

export const RoomInfoModal: React.FC<RoomInfoModalProps> = ({
  themeMode,
  room,
  isMockVoicePreviewEnabled,
  onToggleMockVoicePreview,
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
          {room.videoSource && (
            <div className="flex justify-between gap-2">
              <span className="text-slate-400 shrink-0">Video Source</span>
              <span className="font-semibold truncate text-right">
                {room.videoSource.platform} · {room.videoSource.title}
              </span>
            </div>
          )}
        </div>

        <div className="grid grid-cols-2 gap-2">
          <button
            type="button"
            onClick={onCopyCode}
            className={`h-10 rounded-xl border text-xs font-bold inline-flex items-center justify-center space-x-1.5 cursor-pointer ${
              themeMode === 'light'
                ? 'border-slate-200 hover:bg-slate-100'
                : 'border-white/15 hover:bg-white/10'
            }`}
          >
            <Copy className="w-3.5 h-3.5" />
            <span>Copy #{room.roomCode}</span>
          </button>

          <button
            type="button"
            onClick={onToggleMockVoicePreview}
            className={`h-10 rounded-xl border text-xs font-bold inline-flex items-center justify-center space-x-1.5 cursor-pointer ${
              themeMode === 'light'
                ? 'border-slate-200 hover:bg-slate-100'
                : 'border-white/15 hover:bg-white/10'
            }`}
          >
            <Radio className="w-3.5 h-3.5 text-[#6C5CE7]" />
            <span>{isMockVoicePreviewEnabled ? 'Stop Mock Voice' : 'Mock Voice Ring'}</span>
          </button>
        </div>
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
