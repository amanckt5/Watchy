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
  Check,
  CheckCircle,
  AlertTriangle,
  Globe,
  Bell,
  Eye
} from 'lucide-react';
import { PermissionType } from './PermissionDialogPreview';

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
  onLogout: () => void;
  onRequestPermission: (type: PermissionType) => void;
  grantedPermissions: Set<PermissionType>;
  showOnlineStatus: boolean;
  onToggleShowOnlineStatus: () => void;
  onShowToast: (msg: string) => void;
}

export const SettingsScreenPreview: React.FC<SettingsScreenPreviewProps> = ({
  themeMode,
  onNavigateBack,
  onNavigateProfile,
  onLogout,
  onRequestPermission,
  grantedPermissions,
  showOnlineStatus,
  onToggleShowOnlineStatus,
  onShowToast
}) => {
  const [stopInvitations, setStopInvitations] = useState(false);
  const [nsfwContentEnabled, setNsfwContentEnabled] = useState(false);
  const [pipEnabled, setPipEnabled] = useState(true);
  const [selectedLanguage, setSelectedLanguage] = useState<AppLanguageItem>(APP_LANGUAGES[0]);
  const [isLanguageModalOpen, setIsLanguageModalOpen] = useState(false);
  const [isNsfwNoticeOpen, setIsNsfwNoticeOpen] = useState(false);

  const handleToggleNsfw = () => {
    if (!nsfwContentEnabled) {
      setIsNsfwNoticeOpen(true);
    } else {
      setNsfwContentEnabled(false);
      onShowToast('Mature / NSFW content filtered');
    }
  };

  const handleConfirmNsfw = () => {
    setNsfwContentEnabled(true);
    setIsNsfwNoticeOpen(false);
    onShowToast('Mature / NSFW content enabled (18+)');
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
          <div className="text-[11px] font-bold text-[#6C5CE7] uppercase tracking-wider mb-2 px-1">
            Account & Identity
          </div>
          <div
            className={`rounded-2xl border overflow-hidden ${
              themeMode === 'light' ? 'bg-white border-slate-200 shadow-xs' : 'bg-[#151526] border-[#25253C]'
            }`}
          >
            <button
              onClick={onNavigateProfile}
              className="w-full p-3.5 text-left flex items-center justify-between hover:bg-[#6C5CE7]/5 transition"
            >
              <div className="flex items-center space-x-3">
                <div className="w-9 h-9 rounded-xl bg-[#6C5CE7]/10 flex items-center justify-center text-[#6C5CE7]">
                  <User className="w-5 h-5" />
                </div>
                <div>
                  <div className="text-xs font-bold">User Profile</div>
                  <div className="text-[10px] text-slate-400">Manage handle, avatar & statistics</div>
                </div>
              </div>
              <ChevronRight className="w-4 h-4 text-slate-400" />
            </button>
          </div>
        </div>

        {/* SECTION 2: WATCH PARTY PREFERENCES */}
        <div>
          <div className="text-[11px] font-bold text-[#6C5CE7] uppercase tracking-wider mb-2 px-1">
            Watch Party Preferences
          </div>
          <div
            className={`rounded-2xl border divide-y overflow-hidden ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 divide-slate-100 shadow-xs'
                : 'bg-[#151526] border-[#25253C] divide-[#202034]'
            }`}
          >
            {/* A. Stop Invitations */}
            <div className="p-3.5 flex items-center justify-between">
              <div className="flex items-center space-x-3 pr-2">
                <div className="w-9 h-9 rounded-xl bg-[#6C5CE7]/10 flex items-center justify-center text-[#6C5CE7]">
                  <Mail className="w-5 h-5" />
                </div>
                <div>
                  <div className="text-xs font-bold">Stop Invitations</div>
                  <div className="text-[10px] text-slate-400">
                    {stopInvitations ? 'Incoming party invites paused' : 'Accept party invites from everyone'}
                  </div>
                </div>
              </div>
              <button
                onClick={() => {
                  const next = !stopInvitations;
                  setStopInvitations(next);
                  onShowToast(next ? 'Party invitations stopped' : 'Party invitations allowed');
                }}
                className={`w-11 h-6 rounded-full transition-colors relative shrink-0 ${
                  stopInvitations ? 'bg-[#6C5CE7]' : 'bg-slate-600'
                }`}
              >
                <span
                  className={`w-4 h-4 rounded-full bg-white absolute top-1 transition-transform ${
                    stopInvitations ? 'right-1' : 'left-1'
                  }`}
                />
              </button>
            </div>

            {/* B. NSFW / Mature Content Filter */}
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

            {/* C. Picture-in-Picture (PiP) */}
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
                  const next = !pipEnabled;
                  setPipEnabled(next);
                  onShowToast(next ? 'PiP mode enabled' : 'PiP mode disabled');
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
          <div className="text-[11px] font-bold text-[#6C5CE7] uppercase tracking-wider mb-2 px-1">
            Privacy
          </div>
          <div
            className={`rounded-2xl border overflow-hidden ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 shadow-xs'
                : 'bg-[#151526] border-[#25253C]'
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
          </div>
        </div>

        {/* SECTION 3: APP LANGUAGE */}
        <div>
          <div className="text-[11px] font-bold text-[#6C5CE7] uppercase tracking-wider mb-2 px-1">
            Language & Region
          </div>
          <div
            className={`rounded-2xl border overflow-hidden ${
              themeMode === 'light' ? 'bg-white border-slate-200 shadow-xs' : 'bg-[#151526] border-[#25253C]'
            }`}
          >
            <button
              onClick={() => setIsLanguageModalOpen(true)}
              className="w-full p-3.5 text-left flex items-center justify-between hover:bg-[#6C5CE7]/5 transition"
            >
              <div className="flex items-center space-x-3">
                <div className="w-9 h-9 rounded-xl bg-[#6C5CE7]/10 flex items-center justify-center text-[#6C5CE7]">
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

        {/* SECTION 4: APP PERMISSIONS */}
        <div>
          <div className="text-[11px] font-bold text-[#6C5CE7] uppercase tracking-wider mb-2 px-1">
            System Permissions
          </div>
          <div
            className={`rounded-2xl border divide-y overflow-hidden ${
              themeMode === 'light'
                ? 'bg-white border-slate-200 divide-slate-100 shadow-xs'
                : 'bg-[#151526] border-[#25253C] divide-[#202034]'
            }`}
          >
            {/* Notifications */}
            <div className="p-3.5 flex items-center justify-between">
              <div className="flex items-center space-x-3">
                <div className="w-9 h-9 rounded-xl bg-[#6C5CE7]/10 flex items-center justify-center text-[#6C5CE7]">
                  <Bell className="w-5 h-5" />
                </div>
                <div>
                  <div className="text-xs font-bold">Notifications</div>
                  <div className="text-[10px] text-slate-400">
                    {grantedPermissions.has('notifications') ? 'Allowed' : 'Permission needed'}
                  </div>
                </div>
              </div>
              {grantedPermissions.has('notifications') ? (
                <span className="text-xs font-bold text-emerald-400 flex items-center space-x-1">
                  <Check className="w-3.5 h-3.5" />
                  <span>Active</span>
                </span>
              ) : (
                <button
                  onClick={() => onRequestPermission('notifications')}
                  className="px-3 py-1 rounded-lg bg-[#6C5CE7] text-white text-[11px] font-bold"
                >
                  Allow
                </button>
              )}
            </div>

            {/* Microphone */}
            <div className="p-3.5 flex items-center justify-between">
              <div className="flex items-center space-x-3">
                <div className="w-9 h-9 rounded-xl bg-[#00CEC9]/10 flex items-center justify-center text-[#00CEC9]">
                  <Mic className="w-5 h-5" />
                </div>
                <div>
                  <div className="text-xs font-bold">Microphone</div>
                  <div className="text-[10px] text-slate-400">
                    {grantedPermissions.has('microphone') ? 'Allowed for voice party' : 'Permission needed'}
                  </div>
                </div>
              </div>
              {grantedPermissions.has('microphone') ? (
                <span className="text-xs font-bold text-emerald-400 flex items-center space-x-1">
                  <Check className="w-3.5 h-3.5" />
                  <span>Active</span>
                </span>
              ) : (
                <button
                  onClick={() => onRequestPermission('microphone')}
                  className="px-3 py-1 rounded-lg bg-[#6C5CE7] text-white text-[11px] font-bold"
                >
                  Allow
                </button>
              )}
            </div>

            {/* Photos & Gallery */}
            <div className="p-3.5 flex items-center justify-between">
              <div className="flex items-center space-x-3">
                <div className="w-9 h-9 rounded-xl bg-[#FD79A8]/10 flex items-center justify-center text-[#FD79A8]">
                  <Image className="w-5 h-5" />
                </div>
                <div>
                  <div className="text-xs font-bold">Photos & Storage</div>
                  <div className="text-[10px] text-slate-400">
                    {grantedPermissions.has('gallery') ? 'Allowed for avatars' : 'Permission needed'}
                  </div>
                </div>
              </div>
              {grantedPermissions.has('gallery') ? (
                <span className="text-xs font-bold text-emerald-400 flex items-center space-x-1">
                  <Check className="w-3.5 h-3.5" />
                  <span>Active</span>
                </span>
              ) : (
                <button
                  onClick={() => onRequestPermission('gallery')}
                  className="px-3 py-1 rounded-lg bg-[#6C5CE7] text-white text-[11px] font-bold"
                >
                  Allow
                </button>
              )}
            </div>
          </div>
        </div>

        {/* SECTION 5: SESSION & DANGER ZONE */}
        <div>
          <div className="text-[11px] font-bold text-rose-400 uppercase tracking-wider mb-2 px-1">
            Session
          </div>
          <div
            className={`rounded-2xl border overflow-hidden ${
              themeMode === 'light' ? 'bg-white border-slate-200 shadow-xs' : 'bg-[#151526] border-[#25253C]'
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
                  <div className="text-[10px] text-slate-400">Sign out from this device</div>
                </div>
              </div>
              <ChevronRight className="w-4 h-4 text-rose-400" />
            </button>
          </div>
        </div>

        {/* Footer info */}
        <div className="pt-2 pb-4 text-center">
          <div className="text-[11px] font-semibold text-slate-400">Wachy v1.0.0 (Build 42)</div>
          <div className="text-[10px] text-slate-500 mt-0.5">Synchronized Video Watch Party Engine</div>
        </div>
      </div>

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
                className="w-full h-11 rounded-xl bg-[#6C5CE7] hover:bg-[#5849DF] text-white text-xs font-bold transition active:scale-95"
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
                      setSelectedLanguage(lang);
                      setIsLanguageModalOpen(false);
                      onShowToast(`Language set to ${lang.englishName}`);
                    }}
                    className={`w-full p-2.5 rounded-xl text-left flex items-center justify-between text-xs transition ${
                      isSelected
                        ? 'bg-[#6C5CE7]/20 border border-[#6C5CE7] text-[#6C5CE7] dark:text-white font-bold'
                        : 'hover:bg-white/5 text-slate-300'
                    }`}
                  >
                    <span>
                      {lang.flag} {lang.nativeName} ({lang.englishName})
                    </span>
                    {isSelected && <Check className="w-4 h-4 text-[#6C5CE7]" />}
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
    </div>
  );
};
