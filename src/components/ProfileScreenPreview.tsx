import React, { useState } from 'react';
import {
  ArrowLeft,
  Settings,
  Camera,
  Edit,
  Sparkles,
  Users,
  Film,
  Clock,
  CheckCircle,
  Share2
} from 'lucide-react';
import { PermissionType } from './PermissionDialogPreview';
import { RecentPersonInteraction } from '../types/recentPeople';
import { formatRecentTimeLabel } from '../utils/recentPeople';

interface ProfileScreenPreviewProps {
  themeMode: 'dark' | 'light';
  onNavigateBack: () => void;
  onNavigateSettings: () => void;
  onRequestPermission: (type: PermissionType) => void;
  showOnlineStatus: boolean;
  lastSeenVisible: boolean;
  invitationsAllowed: boolean;
  friendRequestAlertMode: 'popup' | 'silent';
  nsfwContentEnabled: boolean;
  pipEnabled: boolean;
  selectedLanguage: { flag: string; nativeName: string };
  onShowToast: (msg: string) => void;
  inspectedUser?: RecentPersonInteraction | null;
  currentDisplayName?: string;
  currentUsername?: string;
}

export const ProfileScreenPreview: React.FC<ProfileScreenPreviewProps> = ({
  themeMode,
  onNavigateBack,
  onNavigateSettings,
  onRequestPermission,
  showOnlineStatus,
  lastSeenVisible,
  invitationsAllowed,
  friendRequestAlertMode,
  nsfwContentEnabled,
  pipEnabled,
  selectedLanguage,
  onShowToast,
  inspectedUser = null,
  currentDisplayName,
  currentUsername
}) => {
  const [isEditing, setIsEditing] = useState(false);
  const resolvedName = currentDisplayName?.trim() || 'Alex Rivers';
  const resolvedHandle = currentUsername?.trim() || 'alex_watcher';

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
              themeMode === 'light' ? 'hover:bg-slate-100 text-slate-700' : 'hover:bg-white/10 text-slate-300'
            }`}
            title="Back"
          >
            <ArrowLeft className="w-4 h-4" />
          </button>
          <div>
            <h3 className="text-sm font-bold tracking-tight">
              {inspectedUser ? inspectedUser.displayName : 'Profile'}
            </h3>
            <p className={`text-[10px] ${themeMode === 'light' ? 'text-slate-500' : 'text-slate-400'}`}>
              {inspectedUser ? 'Random Room Member' : 'Identity & Watch Stats'}
            </p>
          </div>
        </div>

        {!inspectedUser && (
          <button
            onClick={onNavigateSettings}
            className={`w-8 h-8 rounded-full flex items-center justify-center transition ${
              themeMode === 'light' ? 'hover:bg-slate-100 text-slate-700' : 'hover:bg-white/10 text-slate-300'
            }`}
            title="Settings"
          >
            <Settings className="w-4 h-4" />
          </button>
        )}
      </div>

      {/* Profile Details Scrollable Content */}
      <div className="flex-1 overflow-y-auto p-3.5 space-y-4 custom-scrollbar">
        {inspectedUser ? (
          <>
            <div
              className={`rounded-3xl p-5 border text-center relative overflow-hidden ${
                themeMode === 'light' ? 'bg-white border-slate-200 shadow-xs' : 'bg-[#151526] border-[#25253C]'
              }`}
            >
              <div className="relative w-20 h-20 mx-auto mb-3">
                {inspectedUser.avatarUrl ? (
                  <img
                    src={inspectedUser.avatarUrl}
                    alt={inspectedUser.displayName}
                    referrerPolicy="no-referrer"
                    className="w-full h-full rounded-full object-cover ring-4 ring-wachy-accent-active/30"
                  />
                ) : (
                  <div className="w-full h-full rounded-full bg-gradient-to-tr from-wachy-accent-active to-[#00CEC9] ring-4 ring-wachy-accent-active/30 flex items-center justify-center text-2xl font-black text-white">
                    {inspectedUser.displayName.charAt(0).toUpperCase()}
                  </div>
                )}
              </div>

              <h3 className="text-base font-bold">{inspectedUser.displayName}</h3>
              <p className="text-xs text-[#00CEC9] font-medium">@{inspectedUser.username}</p>

              <p
                className={`text-[11px] font-semibold mt-2 ${
                  themeMode === 'light' ? 'text-slate-500' : 'text-slate-400'
                }`}
              >
                Random Room Member
              </p>

              {inspectedUser.bio && (
                <p
                  className={`text-xs mt-3 leading-relaxed ${
                    themeMode === 'light' ? 'text-slate-600' : 'text-slate-300'
                  }`}
                >
                  {inspectedUser.bio}
                </p>
              )}
            </div>

            <div
              className={`rounded-2xl p-4 border space-y-2.5 ${
                themeMode === 'light' ? 'bg-white border-slate-200 shadow-xs' : 'bg-[#151526] border-[#25253C]'
              }`}
            >
              <div className="text-xs font-bold text-wachy-accent-active uppercase tracking-wider">
                Random Room Interaction
              </div>
              <div className="flex items-center justify-between text-xs py-1 gap-2">
                <span className="text-slate-400 shrink-0">Last Activity</span>
                <span className="font-semibold text-right truncate">
                  {inspectedUser.lastInteractionText}
                </span>
              </div>
              <div className="flex items-center justify-between text-xs py-1">
                <span className="text-slate-400">When</span>
                <span className="font-semibold">
                  {formatRecentTimeLabel(inspectedUser.lastInteractedAtMs)}
                </span>
              </div>
              {inspectedUser.lastRoomCode && (
                <div className="flex items-center justify-between text-xs py-1">
                  <span className="text-slate-400">Room Code</span>
                  <span className="font-mono font-semibold text-wachy-accent-active">
                    {inspectedUser.lastRoomCode}
                  </span>
                </div>
              )}
            </div>
          </>
        ) : (
          <>
            {/* Main Identity Card */}
            <div
              className={`rounded-3xl p-5 border text-center relative overflow-hidden ${
                themeMode === 'light' ? 'bg-white border-slate-200 shadow-xs' : 'bg-[#151526] border-[#25253C]'
              }`}
            >
              {/* Avatar with photo permission trigger */}
              <div className="relative w-20 h-20 mx-auto mb-3">
                <div className="w-full h-full rounded-full bg-gradient-to-tr from-wachy-accent-active to-wachy-accent-light ring-4 ring-wachy-accent-active/30 flex items-center justify-center text-2xl font-black text-white">
                  {resolvedName.charAt(0).toUpperCase()}
                </div>
                <button
                  onClick={() => onRequestPermission('gallery')}
                  className="w-7 h-7 rounded-full bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent flex items-center justify-center ring-2 ring-[#151526] absolute bottom-0 right-0 hover:scale-105 transition"
                  title="Change Avatar"
                >
                  <Camera className="w-3.5 h-3.5" />
                </button>
              </div>

              <h3 className="text-base font-bold">{resolvedName}</h3>
              <p className="text-xs text-[#00CEC9] font-medium">@{resolvedHandle}</p>

              <div className="inline-flex items-center space-x-1.5 px-3 py-1 rounded-full bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/15 text-wachy-accent-active dark:text-wachy-accent-light text-[11px] font-bold mt-2.5">
                <Sparkles className="w-3.5 h-3.5" />
                <span>Watch Party Host</span>
              </div>

              {/* Stats Bar */}
              <div
                className={`grid grid-cols-3 divide-x rounded-2xl mt-4 py-3 ${
                  themeMode === 'light'
                    ? 'bg-slate-50 divide-slate-200 text-slate-800'
                    : 'bg-[#121220] divide-[#202034] text-white'
                }`}
              >
                <div>
                  <div className="text-sm font-bold">14</div>
                  <div className="text-[10px] text-slate-400">Parties</div>
                </div>
                <div>
                  <div className="text-sm font-bold">42h</div>
                  <div className="text-[10px] text-slate-400">Hours</div>
                </div>
                <div>
                  <div className="text-sm font-bold">19</div>
                  <div className="text-[10px] text-slate-400">Friends</div>
                </div>
              </div>
            </div>

            {/* Action Buttons */}
            <div className="grid grid-cols-2 gap-2.5">
              <button
                onClick={() => onShowToast('Edit profile details dialog...')}
                className="h-11 rounded-2xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end hover:brightness-95 text-wachy-on-accent text-xs font-bold shadow-md shadow-wachy-accent-active/20 transition active:scale-95 flex items-center justify-center space-x-2"
              >
                <Edit className="w-3.5 h-3.5" />
                <span>Edit Profile</span>
              </button>

              <button
                onClick={() => onShowToast('Profile link copied to clipboard!')}
                className={`h-11 rounded-2xl border text-xs font-bold transition active:scale-95 flex items-center justify-center space-x-2 ${
                  themeMode === 'light'
                    ? 'border-slate-200 hover:bg-slate-50 text-slate-700'
                    : 'border-[#282844] hover:bg-white/5 text-slate-300'
                }`}
              >
                <Share2 className="w-3.5 h-3.5" />
                <span>Share Link</span>
              </button>
            </div>

            {/* Summary Card */}
            <div
              onClick={onNavigateSettings}
              className={`rounded-2xl p-4 border space-y-2.5 cursor-pointer hover:border-wachy-accent-active/50 transition ${
                themeMode === 'light' ? 'bg-white border-slate-200 shadow-xs' : 'bg-[#151526] border-[#25253C]'
              }`}
              title="Edit in Settings"
            >
              <div className="flex items-center justify-between">
                <div className="text-xs font-bold text-wachy-accent-active uppercase tracking-wider">
                  Preferences Summary
                </div>
                <span className="text-[10px] text-wachy-accent-active font-semibold">Edit in Settings</span>
              </div>

              <div className="flex items-center justify-between text-xs py-1">
                <span className="text-slate-400">Online Status</span>
                <span className={`font-semibold ${showOnlineStatus ? 'text-[#72B58A]' : 'text-slate-400'}`}>
                  {showOnlineStatus ? 'Visible' : 'Hidden'}
                </span>
              </div>

              <div className="flex items-center justify-between text-xs py-1">
                <span className="text-slate-400">Last Seen</span>
                <span className={`font-semibold ${lastSeenVisible ? 'text-[#72B58A]' : 'text-slate-400'}`}>
                  {lastSeenVisible ? 'Visible' : 'Hidden'}
                </span>
              </div>

              <div className="flex items-center justify-between text-xs py-1">
                <span className="text-slate-400">Invitations</span>
                <span className={`font-semibold ${invitationsAllowed ? 'text-emerald-400' : 'text-rose-400'}`}>
                  {invitationsAllowed ? 'Allowed' : 'Restricted'}
                </span>
              </div>

              <div className="flex items-center justify-between text-xs py-1">
                <span className="text-slate-400">Friend Request Alerts</span>
                <span className="font-semibold capitalize text-slate-300">
                  {friendRequestAlertMode}
                </span>
              </div>

              <div className="flex items-center justify-between text-xs py-1">
                <span className="text-slate-400">Mature Content (18+)</span>
                <span className={`font-semibold ${nsfwContentEnabled ? 'text-amber-400' : 'text-slate-300'}`}>
                  {nsfwContentEnabled ? 'Allowed (18+)' : 'Filtered'}
                </span>
              </div>

              <div className="flex items-center justify-between text-xs py-1">
                <span className="text-slate-400">Picture-in-Picture</span>
                <span className={`font-semibold ${pipEnabled ? 'text-emerald-400' : 'text-slate-400'}`}>
                  {pipEnabled ? 'Enabled' : 'Disabled'}
                </span>
              </div>

              <div className="flex items-center justify-between text-xs py-1">
                <span className="text-slate-400">App Language</span>
                <span className={`font-semibold ${themeMode === 'light' ? 'text-slate-700' : 'text-slate-300'}`}>
                  {selectedLanguage.flag} {selectedLanguage.nativeName}
                </span>
              </div>
            </div>
          </>
        )}
      </div>
    </div>
  );
};
