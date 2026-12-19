import React from 'react';
import { Bell, Mic, Image, Shield, X, Check } from 'lucide-react';

export type PermissionType = 'notifications' | 'microphone' | 'gallery';

interface PermissionDialogPreviewProps {
  type: PermissionType;
  onGrant: () => void;
  onDismiss: () => void;
  themeMode: 'dark' | 'light';
}

export const PermissionDialogPreview: React.FC<PermissionDialogPreviewProps> = ({
  type,
  onGrant,
  onDismiss,
  themeMode
}) => {
  const getDetails = () => {
    switch (type) {
      case 'notifications':
        return {
          title: 'Allow Notifications?',
          description: 'Wachy needs notification access to alert you when friends invite you to watch parties or mention you in chat.',
          icon: Bell,
          color: '#6C5CE7'
        };
      case 'microphone':
        return {
          title: 'Allow Microphone Access?',
          description: 'Wachy requires microphone access for low-latency live voice chat and synchronized audio reactions during watch parties.',
          icon: Mic,
          color: '#00CEC9'
        };
      case 'gallery':
        return {
          title: 'Allow Photo & Media Access?',
          description: 'Wachy needs storage and photo access so you can customize your avatar and upload custom party room banners.',
          icon: Image,
          color: '#FD79A8'
        };
    }
  };

  const details = getDetails();
  const IconComp = details.icon;

  return (
    <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-center justify-center p-4">
      <div
        className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl text-center transform transition-all ${
          themeMode === 'light'
            ? 'bg-white border-slate-200 text-slate-900'
            : 'bg-[#151526] border-[#2A2A42] text-white'
        }`}
      >
        <div
          className="w-14 h-14 rounded-2xl mx-auto mb-3 flex items-center justify-center shadow-lg"
          style={{ backgroundColor: `${details.color}20`, color: details.color }}
        >
          <IconComp className="w-7 h-7" />
        </div>

        <h4 className="text-base font-bold mb-1.5">{details.title}</h4>
        <p
          className={`text-xs leading-relaxed mb-5 ${
            themeMode === 'light' ? 'text-slate-600' : 'text-slate-300'
          }`}
        >
          {details.description}
        </p>

        <div className="flex flex-col space-y-2">
          <button
            onClick={onGrant}
            className="w-full h-11 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end hover:brightness-95 text-wachy-on-accent text-xs font-bold shadow-md shadow-wachy-accent-active/30 transition active:scale-95 flex items-center justify-center space-x-1.5"
          >
            <Check className="w-4 h-4" />
            <span>Allow Permission</span>
          </button>
          <button
            onClick={onDismiss}
            className={`w-full h-10 rounded-xl text-xs font-semibold transition ${
              themeMode === 'light'
                ? 'text-slate-500 hover:bg-slate-100'
                : 'text-slate-400 hover:bg-white/5'
            }`}
          >
            Not Now
          </button>
        </div>
      </div>
    </div>
  );
};
