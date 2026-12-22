import React, { useState } from 'react';
import {
  ArrowLeft,
  User,
  Mail,
  Shield,
  PictureInPicture,
  Mic,
  Image,
  ChevronRight,
  LogOut,
  MonitorSmartphone,
  Check,
  CheckCircle,
  AlertTriangle,
  Globe,
  Bell,
  Eye,
  Palette,
  X,
  Clock
} from 'lucide-react';
import { PermissionType } from './PermissionDialogPreview';
import {
  DEFAULT_ACCENT_PRESET,
  getAccentPresetById,
  WACHY_ACCENT_PRESETS
} from '../utils/accentTheme';

export interface AppLanguageItem {
  code: string;
  nativeName: string;
  englishName: string;
  flag: string;
}

export const APP_LANGUAGES: AppLanguageItem[] = [
  { code: 'en', nativeName: 'English', englishName: 'English', flag: '🇺🇸' },
  { code: 'es', nativeName: 'Español', englishName: 'Spanish', flag: '🇪🇸' },
  { code: 'hi', nativeName: 'हिन्दी', englishName: 'Hindi', flag: '🇮🇳' },
  { code: 'fr', nativeName: 'Français', englishName: 'French', flag: '🇫🇷' },
  { code: 'de', nativeName: 'Deutsch', englishName: 'German', flag: '🇩🇪' },
  { code: 'ja', nativeName: '日本語', englishName: 'Japanese', flag: '🇯🇵' },
  { code: 'pt', nativeName: 'Português', englishName: 'Portuguese', flag: '🇧🇷' },
  { code: 'ko', nativeName: '한국어', englishName: 'Korean', flag: '🇰🇷' }
];

interface SettingsScreenPreviewProps {
  themeMode: 'dark' | 'light';
  onNavigateBack: () => void;
  onNavigateProfile: () => void;
  onNavigateSystemMessages: () => void;
  onLogout: () => void;
  onLogoutAllDevices?: () => void;
  isRevokingAllSessions?: boolean;
  sessionErrorMessage?: string | null;
  onDismissSessionError?: () => void;
  onRequestPermission: (type: PermissionType) => void;
  grantedPermissions: Set<PermissionType>;
  showOnlineStatus: boolean;
  onToggleShowOnlineStatus: () => void;
  lastSeenVisible: boolean;
  onToggleLastSeen: () => void;
  invitationsAllowed: boolean;
  onToggleInvitations: () => void;
  friendRequestAlertMode: 'popup' | 'silent';
  onChangeFriendRequestAlertMode: (mode: 'popup' | 'silent') => void;
  nsfwContentEnabled: boolean;
  onToggleNsfw: () => void;
  pipEnabled: boolean;
  onTogglePip: () => void;
  selectedLanguage: AppLanguageItem;
  onSelectLanguage: (lang: AppLanguageItem) => void;
  selectedAccentId: string;
  onSelectAccent: (accentId: string) => void;
  onShowToast: (msg: string) => void;
}

export const SettingsScreenPreview: React.FC<SettingsScreenPreviewProps> = ({
  themeMode,
  onNavigateBack,
  onNavigateProfile,
  onNavigateSystemMessages,
  onLogout,
  onLogoutAllDevices,
  isRevokingAllSessions = false,
  sessionErrorMessage = null,
  onDismissSessionError,
  onRequestPermission,
  grantedPermissions,
  showOnlineStatus,
  onToggleShowOnlineStatus,
  lastSeenVisible,
  onToggleLastSeen,
  invitationsAllowed,
  onToggleInvitations,
  friendRequestAlertMode,
  onChangeFriendRequestAlertMode,
  nsfwContentEnabled,
  onToggleNsfw,
  pipEnabled,
  onTogglePip,
  selectedLanguage,
  onSelectLanguage,
  selectedAccentId,
  onSelectAccent,
  onShowToast
}) => {
  const [isLanguageModalOpen, setIsLanguageModalOpen] = useState(false);
  const [isAccentModalOpen, setIsAccentModalOpen] = useState(false);
  const [isNsfwNoticeOpen, setIsNsfwNoticeOpen] = useState(false);
  const [isFriendAlertModalOpen, setIsFriendAlertModalOpen] = useState(false);
  const [isLogoutAllConfirmOpen, setIsLogoutAllConfirmOpen] = useState(false);
  const currentAccent = getAccentPresetById(selectedAccentId);
  const currentAccentColor =
    themeMode === 'dark' ? currentAccent.darkPrimary : currentAccent.lightPrimary;

  const handleToggleNsfw = () => {
    if (!nsfwContentEnabled) {
      setIsNsfwNoticeOpen(true);
    } else {
      onToggleNsfw();
      onShowToast('Mature / NSFW content filtered');
    }
  };

  const handleConfirmNsfw = () => {
    onToggleNsfw();
    setIsNsfwNoticeOpen(false);
    onShowToast('Mature / NSFW content allowed (18+)');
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
              themeMode === 'light' ? 'hover:bg-slate-100 text-slate-700' : 'hover:bg-white/10 text-slate-300'
            }`}
            title="Back"
          >
            <ArrowLeft className="w-4 h-4" />
          </button>
          <div>
            <h3 className="text-sm font-bold tracking-tight">Settings</h3>
            <p className={`text-[10px] ${themeMode === 'light' ? 'text-slate-500' : 'text-slate-400'}`}>
              Wachy Application Preferences
            </p>
          </div>
        </div>
      </div>

      {/* Settings Options Scrollable List */}
      <div className="flex-1 overflow-y-auto p-3.5 space-y-4 custom-scrollbar">
        {/* SECTION 1: ACCOUNT & IDENTITY */}
        <div>
          <div className="text-[11px] font-bold text-wachy-accent-active uppercase tracking-wider mb-2 px-1">
            Account & Identity
          </div>
          <div
            className={`rounded-2xl border divide-y overflow-hidden ${
              themeMode === 'light' ? 'bg-white border-slate-200 divide-slate-100 shadow-xs' : 'bg-[#151526] border-[#25253C] divide-[#202034]'
            }`}
          >
            <button
              onClick={onNavigateProfile}
              className="w-full p-3.5 text-left flex items-center justify-between hover:bg-wachy-accent/5 transition"
            >
              <div className="flex items-center space-x-3">
                <div className="w-9 h-9 rounded-xl bg-wachy-accent/12 flex items-center justify-center text-wachy-accent-active">
                  <User className="w-5 h-5" />
                </div>
                <div>
                  <div className="text-xs font-bold">User Profile</div>
                  <div className="text-[10px] text-slate-400">Manage handle, avatar & statistics</div>
                </div>
              </div>
              <ChevronRight className="w-4 h-4 text-slate-400" />
            </button>

            <button
              onClick={onNavigateSystemMessages}
              className="w-full p-3.5 text-left flex items-center justify-between hover:bg-wachy-accent/5 transition"
            >
              <div className="flex items-center space-x-3">
                <div className="w-9 h-9 rounded-xl bg-wachy-accent/12 flex items-center justify-center text-wachy-accent-active">
                  <Bell className="w-5 h-5" />
                </div>
                <div>
                  <div className="text-xs font-bold">Wachy Messages</div>
                  <div className="text-[10px] text-slate-400">Official announcements & system updates</div>
                </div>
              </div>
              <ChevronRight className="w-4 h-4 text-slate-400" />
            </button>
          </div>
        </div>

        {/* SECTION 2: WATCH PARTY PREFERENCES */}
        <div>
          <div className="text-[11px] font-bold text-wachy-accent-active uppercase tracking-wider mb-2 px-1">
            Watch Party Preferences
          </div>
          <div
            className={`rounded-2xl border divide-y overflow-hidden ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 divide-slate-100 shadow-xs'
                : 'bg-[#151526] border-[#25253C] divide-[#202034]'
            }`}
          >
            {/* A. Invitations Toggle */}
            <div className="p-3.5 flex items-center justify-between">
              <div className="flex items-center space-x-3 pr-2">
                <div className="w-9 h-9 rounded-xl bg-wachy-accent/12 flex items-center justify-center text-wachy-accent-active">
                  <Mail className="w-5 h-5" />
                </div>
                <div>
                  <div className="text-xs font-bold">Invitations</div>
                  <div className="text-[10px] text-slate-400">
                    {invitationsAllowed ? 'Accept party invitations from everyone' : 'Watch party invitations restricted'}
                  </div>
                </div>
              </div>
              <button
                onClick={() => {
                  onToggleInvitations();
                  onShowToast(!invitationsAllowed ? 'Party invitations allowed' : 'Party invitations restricted');
                }}
                className={`w-11 h-6 rounded-full transition-colors relative shrink-0 ${
                  invitationsAllowed ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end' : 'bg-slate-600'
                }`}
              >
                <span
                  className={`w-4 h-4 rounded-full bg-white absolute top-1 transition-transform ${
                    invitationsAllowed ? 'right-1' : 'left-1'
                  }`}
                />
              </button>
            </div>

            {/* B. Friend Request Alerts Value Row */}
            <button
              onClick={() => setIsFriendAlertModalOpen(true)}
              className="w-full p-3.5 text-left flex items-center justify-between hover:bg-wachy-accent/5 transition cursor-pointer"
            >
              <div className="flex items-center space-x-3">
                <div className="w-9 h-9 rounded-xl bg-wachy-accent/12 flex items-center justify-center text-wachy-accent-active">
                  <Bell className="w-5 h-5" />
                </div>
                <div>
                  <div className="text-xs font-bold">Friend Request Alerts</div>
                  <div className="text-[10px] text-slate-400">
                    {friendRequestAlertMode === 'popup' ? 'Show immediate in-app popup on arrival' : 'Add to notifications without interruption'}
                  </div>
                </div>
              </div>
              <div className="flex items-center space-x-1.5 text-slate-400">
                <span className="text-xs font-semibold capitalize">{friendRequestAlertMode}</span>
                <ChevronRight className="w-4 h-4" />
              </div>
            </button>

            {/* C. NSFW / Mature Content Filter Toggle */}
            <div className="p-3.5 flex items-center justify-between">
              <div className="flex items-center space-x-3 pr-2">
                <div className="w-9 h-9 rounded-xl bg-[#FD79A8]/10 flex items-center justify-center text-[#FD79A8]">
                  <Shield className="w-5 h-5" />
                </div>
                <div>
                  <div className="text-xs font-bold">NSFW / Mature Content</div>
                  <div className="text-[10px] text-slate-400">
                    {nsfwContentEnabled ? 'Mature rooms visible (18+)' : 'Hide 18+ and mature rooms'}
                  </div>
                </div>
              </div>
              <button
                onClick={handleToggleNsfw}
                className={`w-11 h-6 rounded-full transition-colors relative shrink-0 ${
                  nsfwContentEnabled ? 'bg-[#FD79A8]' : 'bg-slate-600'
                }`}
              >
                <span
                  className={`w-4 h-4 rounded-full bg-white absolute top-1 transition-transform ${
                    nsfwContentEnabled ? 'right-1' : 'left-1'
                  }`}
                />
              </button>
            </div>

            {/* D. Picture-in-Picture (PiP) */}
            <div className="p-3.5 flex items-center justify-between">
              <div className="flex items-center space-x-3 pr-2">
                <div className="w-9 h-9 rounded-xl bg-[#00CEC9]/10 flex items-center justify-center text-[#00CEC9]">
                  <PictureInPicture className="w-5 h-5" />
                </div>
                <div>
                  <div className="text-xs font-bold">Picture-in-Picture (PiP)</div>
                  <div className="text-[10px] text-slate-400">
                    {pipEnabled ? 'Float video when switching apps' : 'Stop video playback on exit'}
                  </div>
                </div>
              </div>
              <button
                onClick={() => {
                  onTogglePip();
                  onShowToast(!pipEnabled ? 'PiP mode enabled' : 'PiP mode disabled');
                }}
                className={`w-11 h-6 rounded-full transition-colors relative shrink-0 ${
                  pipEnabled ? 'bg-[#00CEC9]' : 'bg-slate-600'
                }`}
              >
                <span
                  className={`w-4 h-4 rounded-full bg-white absolute top-1 transition-transform ${
                    pipEnabled ? 'right-1' : 'left-1'
                  }`}
                />
              </button>
            </div>
          </div>
        </div>

        {/* SECTION 2B: PRIVACY */}
        <div>
          <div className="text-[11px] font-bold text-wachy-accent-active uppercase tracking-wider mb-2 px-1">
            Privacy
          </div>
          <div
            className={`rounded-2xl border divide-y overflow-hidden ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 divide-slate-100 shadow-xs'
                : 'bg-[#151526] border-[#25253C] divide-[#202034]'
            }`}
          >
            <div className="p-3.5 flex items-center justify-between">
              <div className="flex items-center space-x-3 pr-2">
                <div className="w-9 h-9 rounded-xl bg-[#72B58A]/15 flex items-center justify-center text-[#72B58A]">
                  <Eye className="w-5 h-5" />
                </div>
                <div>
                  <div className="text-xs font-bold">Show my online status</div>
                  <div className="text-[10px] text-slate-400">
                    {showOnlineStatus
                      ? 'Visible as a subtle ring on your profile picture'
                      : 'Online presence hidden from other users'}
                  </div>
                </div>
              </div>
              <button
                type="button"
                role="switch"
                aria-checked={showOnlineStatus}
                aria-label="Show my online status"
                onClick={() => {
                  onToggleShowOnlineStatus();
                  onShowToast(
                    !showOnlineStatus
                      ? 'Online status indicator visible'
                      : 'Online status indicator hidden'
                  );
                }}
                className={`w-11 h-6 rounded-full transition-colors relative shrink-0 ${
                  showOnlineStatus ? 'bg-[#72B58A]' : 'bg-slate-600'
                }`}
              >
                <span
                  className={`w-4 h-4 rounded-full bg-white absolute top-1 transition-transform ${
                    showOnlineStatus ? 'right-1' : 'left-1'
                  }`}
                />
              </button>
            </div>

            <div className="p-3.5 flex items-center justify-between">
              <div className="flex items-center space-x-3 pr-2">
                <div className="w-9 h-9 rounded-xl bg-[#72B58A]/15 flex items-center justify-center text-[#72B58A]">
                  <Clock className="w-5 h-5" />
                </div>
                <div>
                  <div className="text-xs font-bold">Show my last seen</div>
                  <div className="text-[10px] text-slate-400">
                    {lastSeenVisible
                      ? 'Last active time visible to other users'
                      : 'Last active time hidden from other users'}
                  </div>
                </div>
              </div>
              <button
                type="button"
                role="switch"
                aria-checked={lastSeenVisible}
                aria-label="Show my last seen"
                onClick={() => {
                  onToggleLastSeen();
                  onShowToast(
                    !lastSeenVisible
                      ? 'Last seen visible to others'
                      : 'Last seen hidden from others'
                  );
                }}
                className={`w-11 h-6 rounded-full transition-colors relative shrink-0 ${
                  lastSeenVisible ? 'bg-[#72B58A]' : 'bg-slate-600'
                }`}
              >
                <span
                  className={`w-4 h-4 rounded-full bg-white absolute top-1 transition-transform ${
                    lastSeenVisible ? 'right-1' : 'left-1'
                  }`}
                />
              </button>
            </div>
          </div>
        </div>

        {/* SECTION 3: APPEARANCE (APP ACCENT COLOUR) */}
        <div>
          <div className="text-[11px] font-bold text-wachy-accent-active uppercase tracking-wider mb-2 px-1">
            Appearance
          </div>
          <div
            className={`rounded-2xl border overflow-hidden ${
              themeMode === 'light' ? 'bg-white border-slate-200 shadow-xs' : 'bg-[#151526] border-[#25253C]'
            }`}
          >
            <button
              type="button"
              onClick={() => setIsAccentModalOpen(true)}
              className="w-full p-3.5 text-left flex items-center justify-between hover:bg-wachy-accent/5 transition cursor-pointer"
            >
              <div className="flex items-center space-x-3">
                <div className="w-9 h-9 rounded-xl bg-wachy-accent/12 flex items-center justify-center text-wachy-accent-active">
                  <Palette className="w-5 h-5" />
                </div>
                <div>
                  <div className="text-xs font-bold">App Accent Colour</div>
                  <div className="text-[10px] text-slate-400">
                    Buttons, tabs, switches & highlights
                  </div>
                </div>
              </div>
              <div className="flex items-center space-x-2 text-slate-400">
                <span
                  className="w-4 h-4 rounded-full border border-white/25 shrink-0"
                  style={{ backgroundColor: currentAccentColor }}
                  aria-hidden="true"
                />
                <span className="text-[11px] font-semibold truncate max-w-[84px]">
                  {currentAccent.name}
                </span>
                <ChevronRight className="w-4 h-4 shrink-0" />
              </div>
            </button>
          </div>
        </div>

        {/* SECTION 3B: APP LANGUAGE */}
        <div>
          <div className="text-[11px] font-bold text-wachy-accent-active uppercase tracking-wider mb-2 px-1">
            Language & Region
          </div>
          <div
            className={`rounded-2xl border overflow-hidden ${
              themeMode === 'light' ? 'bg-white border-slate-200 shadow-xs' : 'bg-[#151526] border-[#25253C]'
            }`}
          >
            <button
              onClick={() => setIsLanguageModalOpen(true)}
              className="w-full p-3.5 text-left flex items-center justify-between hover:bg-wachy-accent/5 transition"
            >
              <div className="flex items-center space-x-3">
                <div className="w-9 h-9 rounded-xl bg-wachy-accent/12 flex items-center justify-center text-wachy-accent-active">
                  <Globe className="w-5 h-5" />
                </div>
                <div>
                  <div className="text-xs font-bold">App Language</div>
                  <div className="text-[10px] text-slate-400">
                    {selectedLanguage.flag} {selectedLanguage.nativeName} ({selectedLanguage.englishName})
                  </div>
                </div>
              </div>
              <div className="flex items-center space-x-1.5 text-slate-400">
                <span className="text-xs font-semibold">{selectedLanguage.nativeName}</span>
                <ChevronRight className="w-4 h-4" />
              </div>
            </button>
          </div>
        </div>



        {/* SECTION 5: SESSION & DANGER ZONE */}
        <div>
          <div className="text-[11px] font-bold text-rose-400 uppercase tracking-wider mb-2 px-1">
            Session
          </div>
          <div
            className={`rounded-2xl border divide-y overflow-hidden ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 divide-slate-100 shadow-xs'
                : 'bg-[#151526] border-[#25253C] divide-[#202034]'
            }`}
          >
            <button
              onClick={onLogout}
              className="w-full p-3.5 text-left flex items-center justify-between hover:bg-rose-500/10 text-rose-400 transition"
            >
              <div className="flex items-center space-x-3">
                <div className="w-9 h-9 rounded-xl bg-rose-500/10 flex items-center justify-center text-rose-400">
                  <LogOut className="w-5 h-5" />
                </div>
                <div>
                  <div className="text-xs font-bold">Log Out</div>
                  <div className="text-[10px] text-slate-400">Sign out from this device only</div>
                </div>
              </div>
              <ChevronRight className="w-4 h-4 text-rose-400" />
            </button>

            <button
              type="button"
              onClick={() => {
                if (!isRevokingAllSessions) {
                  onDismissSessionError?.();
                  setIsLogoutAllConfirmOpen(true);
                }
              }}
              className="w-full p-3.5 text-left flex items-center justify-between hover:bg-rose-500/10 text-rose-500 transition"
            >
              <div className="flex items-center space-x-3">
                <div className="w-9 h-9 rounded-xl bg-rose-500/15 flex items-center justify-center text-rose-500">
                  <MonitorSmartphone className="w-5 h-5" />
                </div>
                <div>
                  <div className="text-xs font-bold">
                    {isRevokingAllSessions ? 'Revoking All Sessions...' : 'Log Out from All Devices'}
                  </div>
                  <div className="text-[10px] text-slate-400">
                    Terminate all active sessions including this device
                  </div>
                </div>
              </div>
              <ChevronRight className="w-4 h-4 text-rose-500" />
            </button>
          </div>
        </div>

        {/* Footer info */}
        <div className="pt-2 pb-4 text-center">
          <div className="text-[11px] font-semibold text-slate-400">Wachy v1.0.0 (Build 42)</div>
          <div className="text-[10px] text-slate-500 mt-0.5">Synchronized Video Watch Party Engine</div>
        </div>
      </div>

      {/* Confirm Log Out from All Devices */}
      {isLogoutAllConfirmOpen && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <div
            className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl text-center ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 text-slate-900'
                : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <div className="w-12 h-12 rounded-2xl bg-rose-500/15 text-rose-500 mx-auto mb-3 flex items-center justify-center">
              <MonitorSmartphone className="w-6 h-6" />
            </div>
            <h4 className="text-base font-bold mb-1">Log Out from All Devices?</h4>
            <p className="text-xs text-slate-400 mb-4 leading-relaxed">
              All active Wachy sessions across every device — including this device — will be
              terminated. Ordinary Log Out affects only this device.
            </p>
            <div className="flex flex-col space-y-2">
              <button
                type="button"
                disabled={isRevokingAllSessions}
                onClick={() => {
                  setIsLogoutAllConfirmOpen(false);
                  onLogoutAllDevices?.();
                }}
                className="w-full h-11 rounded-xl bg-rose-600 hover:bg-rose-700 text-white text-xs font-bold transition active:scale-95"
              >
                Log Out All
              </button>
              <button
                type="button"
                onClick={() => setIsLogoutAllConfirmOpen(false)}
                className="w-full h-10 rounded-xl text-xs text-slate-400 hover:bg-white/5"
              >
                Cancel
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Honest Session Revocation Error Modal */}
      {sessionErrorMessage && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <div
            className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl text-center ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 text-slate-900'
                : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <div className="w-12 h-12 rounded-2xl bg-rose-500/15 text-rose-400 mx-auto mb-3 flex items-center justify-center">
              <AlertTriangle className="w-6 h-6" />
            </div>
            <h4 className="text-sm font-bold mb-1.5">Couldn't Log Out All Devices</h4>
            <p className="text-xs text-slate-400 mb-4 leading-relaxed">{sessionErrorMessage}</p>
            <button
              type="button"
              onClick={() => onDismissSessionError?.()}
              className="w-full h-10 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent text-xs font-bold"
            >
              OK
            </button>
          </div>
        </div>
      )}

      {/* Mature Content / NSFW Notice Dialog */}
      {isNsfwNoticeOpen && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <div
            className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl text-center ${
              themeMode === 'light' ? 'bg-white border-slate-200 text-slate-900' : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <div className="w-12 h-12 rounded-2xl bg-amber-500/20 text-amber-400 mx-auto mb-3 flex items-center justify-center">
              <AlertTriangle className="w-6 h-6" />
            </div>
            <h4 className="text-base font-bold mb-1">Mature Content Notice</h4>
            <p className="text-xs text-slate-300 mb-4 leading-relaxed">
              You are enabling mature/NSFW party rooms. Age-gating and formal identity eligibility will be required in a future release. Confirm you wish to reveal mature room listings?
            </p>
            <div className="flex flex-col space-y-2">
              <button
                onClick={handleConfirmNsfw}
                className="w-full h-11 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end hover:brightness-95 text-wachy-on-accent text-xs font-bold transition active:scale-95"
              >
                Confirm (18+)
              </button>
              <button
                onClick={() => setIsNsfwNoticeOpen(false)}
                className="w-full h-10 rounded-xl text-xs text-slate-400 hover:bg-white/5"
              >
                Cancel
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Language Picker Dialog */}
      {isLanguageModalOpen && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <div
            className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl max-h-[85%] flex flex-col ${
              themeMode === 'light' ? 'bg-white border-slate-200 text-slate-900' : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <h4 className="text-base font-bold mb-3">Select Language</h4>

            <div className="space-y-1 overflow-y-auto custom-scrollbar flex-1 pr-1">
              {APP_LANGUAGES.map((lang) => {
                const isSelected = selectedLanguage.code === lang.code;
                return (
                  <button
                    key={lang.code}
                    onClick={() => {
                      onSelectLanguage(lang);
                      setIsLanguageModalOpen(false);
                      onShowToast(`Language set to ${lang.englishName}`);
                    }}
                    className={`w-full p-2.5 rounded-xl text-left flex items-center justify-between text-xs transition ${
                      isSelected
                        ? 'bg-wachy-accent/20 border border-wachy-accent-active text-wachy-accent-active font-bold'
                        : 'hover:bg-white/5 text-slate-300'
                    }`}
                  >
                    <span>
                      {lang.flag} {lang.nativeName} ({lang.englishName})
                    </span>
                    {isSelected && <Check className="w-4 h-4 text-wachy-accent-active" />}
                  </button>
                );
              })}
            </div>

            <button
              onClick={() => setIsLanguageModalOpen(false)}
              className="mt-3 w-full h-10 rounded-xl bg-white/10 hover:bg-white/20 text-xs font-semibold"
            >
              Cancel
            </button>
          </div>
        </div>
      )}

      {/* App Accent Colour Picker Modal */}
      {isAccentModalOpen && (
        <div
          className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-3"
          data-no-swipe="true"
        >
          <div
            className={`w-full max-w-[332px] rounded-3xl p-4 border shadow-2xl max-h-[90%] flex flex-col ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 text-slate-900'
                : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <div className="flex items-start justify-between mb-3">
              <div>
                <h4 className="text-sm font-bold leading-tight">App Accent Colour</h4>
                <p className={`text-[10px] mt-0.5 ${themeMode === 'light' ? 'text-slate-500' : 'text-slate-400'}`}>
                  Applies instantly across Wachy
                </p>
              </div>
              <button
                type="button"
                onClick={() => setIsAccentModalOpen(false)}
                aria-label="Close accent colour picker"
                className={`w-7 h-7 rounded-full flex items-center justify-center transition ${
                  themeMode === 'light' ? 'hover:bg-slate-100 text-slate-500' : 'hover:bg-white/10 text-slate-400'
                }`}
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {/* Live Preview Card */}
            <div
              className={`rounded-2xl p-3 mb-3 border transition-colors ${
                themeMode === 'light'
                  ? 'bg-slate-50 border-wachy-accent/30'
                  : 'bg-white/[0.04] border-wachy-accent-dark/30'
              }`}
            >
              <div className="flex items-center justify-between mb-2">
                <div className="flex items-center space-x-2 min-w-0">
                  <span
                    className="w-2.5 h-2.5 rounded-full shrink-0 bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end"
                    aria-hidden="true"
                  />
                  <span className="text-[11px] font-semibold truncate">
                    Preview · {currentAccent.name}
                  </span>
                </div>
                <div className="w-9 h-5 rounded-full bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end relative shrink-0">
                  <span className="w-3.5 h-3.5 rounded-full bg-wachy-on-accent absolute top-[3px] right-[3px]" />
                </div>
              </div>
              <div className="flex items-center space-x-2 mb-2.5">
                <span className="px-2.5 py-1 rounded-lg bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent text-[10px] font-bold">
                  Join Party
                </span>
                <span className="px-2.5 py-1 rounded-lg bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/15 text-wachy-accent-active text-[10px] font-semibold">
                  Active Tab
                </span>
              </div>
              <div className="h-1.5 w-full rounded-full bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/20 overflow-hidden">
                <div className="h-full w-2/3 rounded-full bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end" />
              </div>
            </div>

            {/* Swatch Grid */}
            <div className="grid grid-cols-3 gap-2 overflow-y-auto custom-scrollbar flex-1 pr-0.5">
              {WACHY_ACCENT_PRESETS.map((preset) => {
                const isSelected = preset.id === currentAccent.id;
                const swatchHex =
                  themeMode === 'dark' ? preset.darkPrimary : preset.lightPrimary;
                const checkHex =
                  themeMode === 'dark' ? preset.onDarkPrimary : preset.onLightPrimary;

                return (
                  <button
                    key={preset.id}
                    type="button"
                    aria-pressed={isSelected}
                    onClick={() => {
                      onSelectAccent(preset.id);
                      onShowToast(
                        preset.id === DEFAULT_ACCENT_PRESET.id
                          ? 'App accent reset to Default'
                          : `App accent set to ${preset.name}`
                      );
                    }}
                    className={`rounded-2xl p-2 border flex flex-col items-center justify-start gap-1.5 transition cursor-pointer active:scale-95 ${
                      isSelected
                        ? themeMode === 'light'
                          ? 'bg-wachy-accent/10 border-wachy-accent'
                          : 'bg-wachy-accent-dark/15 border-wachy-accent-dark'
                        : themeMode === 'light'
                          ? 'bg-slate-50 border-slate-200 hover:border-slate-300'
                          : 'bg-white/[0.03] border-white/10 hover:border-white/25'
                    }`}
                  >
                    <span
                      className="w-8 h-8 rounded-full flex items-center justify-center shadow-sm"
                      style={{ backgroundColor: swatchHex }}
                    >
                      {isSelected && (
                        <Check className="w-4 h-4 stroke-[2.5]" style={{ color: checkHex }} />
                      )}
                    </span>
                    <span
                      className={`text-[9.5px] leading-[11px] text-center ${
                        isSelected ? 'font-bold text-wachy-accent-active' : 'font-medium'
                      }`}
                    >
                      {preset.name}
                    </span>
                  </button>
                );
              })}
            </div>

            <div className="mt-3 pt-2 border-t border-white/10 flex items-center justify-between">
              <button
                type="button"
                disabled={currentAccent.id === DEFAULT_ACCENT_PRESET.id}
                onClick={() => {
                  onSelectAccent(DEFAULT_ACCENT_PRESET.id);
                  onShowToast('App accent reset to Default');
                }}
                className={`text-[11px] font-semibold px-2 py-1.5 rounded-lg transition ${
                  currentAccent.id === DEFAULT_ACCENT_PRESET.id
                    ? 'opacity-40 cursor-not-allowed'
                    : 'text-wachy-accent-active hover:bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10 cursor-pointer'
                }`}
              >
                Reset to Default
              </button>
              <button
                type="button"
                onClick={() => setIsAccentModalOpen(false)}
                className="px-4 py-1.5 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent text-xs font-bold transition active:scale-95 cursor-pointer"
              >
                Done
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Friend Request Alert Modal */}
      {isFriendAlertModalOpen && (
        <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
          <div
            className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl flex flex-col ${
              themeMode === 'light' ? 'bg-white border-slate-200 text-slate-900' : 'bg-[#151528] border-[#2A2A44] text-white'
            }`}
          >
            <h4 className="text-base font-bold mb-3">Friend Request Alerts</h4>
            <div className="space-y-2 mb-4">
              {[
                { mode: 'popup', label: 'Popup', desc: 'Show immediate in-app popup on arrival' },
                { mode: 'silent', label: 'Silent', desc: 'Add to notifications without interruption' }
              ].map((item) => {
                const isSelected = friendRequestAlertMode === item.mode;
                return (
                  <button
                    key={item.mode}
                    onClick={() => {
                      onChangeFriendRequestAlertMode(item.mode as 'popup' | 'silent');
                      setIsFriendAlertModalOpen(false);
                      onShowToast(`Friend request alerts set to ${item.label}`);
                    }}
                    className={`w-full p-3 rounded-2xl text-left flex items-center justify-between text-xs transition border ${
                      isSelected
                        ? 'bg-wachy-accent/20 border-wachy-accent-active text-wachy-accent-active font-bold'
                        : themeMode === 'light' ? 'bg-slate-50 border-slate-200 text-slate-700' : 'bg-white/5 border-white/10 text-slate-300'
                    }`}
                  >
                    <div>
                      <div className="font-bold">{item.label}</div>
                      <div className="text-[10px] text-slate-400 mt-0.5">{item.desc}</div>
                    </div>
                    {isSelected && <Check className="w-4 h-4 text-wachy-accent-active shrink-0" />}
                  </button>
                );
              })}
            </div>
            <button
              onClick={() => setIsFriendAlertModalOpen(false)}
              className="w-full h-10 rounded-xl bg-white/10 hover:bg-white/20 text-xs font-semibold"
            >
              Cancel
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
