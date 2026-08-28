import React from 'react';
import {
  Home as HomeIcon,
  MessageSquare,
  Plus,
  MessageCircle,
  Clock
} from 'lucide-react';

export type MainNavRoute = 'home' | 'global_chat' | 'chat' | 'recents';

interface WatchyBottomNavProps {
  currentRoute: MainNavRoute;
  themeMode: 'dark' | 'light';
  onNavigate: (route: MainNavRoute) => void;
  onCreateParty: () => void;
}

/**
 * Watchy Main App Floating Glass Bottom Navigation Bar
 * - Available exclusively on main app / home-level screens (Home, Global Chat, Chat, Recents)
 * - Floating rounded pill with visible separation from left, right, and bottom edges
 * - High-craft translucent backdrop blur glass effect
 * - Balanced medium height with comfortable touch targets
 * - Central prominent '+' action for creating watch parties
 */
export const WatchyBottomNav: React.FC<WatchyBottomNavProps> = ({
  currentRoute,
  themeMode,
  onNavigate,
  onCreateParty
}) => {
  return (
    <div className="absolute bottom-3 left-3 right-3 z-30 pointer-events-auto select-none">
      <nav
        aria-label="Main Application Navigation"
        className={`h-[62px] px-3 rounded-[24px] border backdrop-blur-lg flex items-center justify-between shadow-2xl transition-all ${
          themeMode === 'light'
            ? 'bg-white/88 border-slate-200/90 text-slate-800 shadow-slate-900/10'
            : 'bg-[#161626]/88 border-white/10 text-white shadow-black/40'
        }`}
      >
        {/* 1. Home */}
        <button
          type="button"
          onClick={() => onNavigate('home')}
          className={`flex-1 flex flex-col items-center justify-center py-1.5 rounded-2xl transition-colors cursor-pointer ${
            currentRoute === 'home'
              ? 'text-[#6C5CE7]'
              : themeMode === 'light'
              ? 'text-slate-400 hover:text-slate-800'
              : 'text-slate-400 hover:text-white'
          }`}
        >
          <HomeIcon className="w-5 h-5" />
          <span className={`text-[10px] mt-0.5 ${currentRoute === 'home' ? 'font-bold' : 'font-medium'}`}>
            Home
          </span>
        </button>

        {/* 2. Global Chat */}
        <button
          type="button"
          onClick={() => onNavigate('global_chat')}
          className={`flex-1 flex flex-col items-center justify-center py-1.5 rounded-2xl transition-colors cursor-pointer ${
            currentRoute === 'global_chat'
              ? 'text-[#6C5CE7]'
              : themeMode === 'light'
              ? 'text-slate-400 hover:text-slate-800'
              : 'text-slate-400 hover:text-white'
          }`}
        >
          <MessageSquare className="w-5 h-5" />
          <span className={`text-[10px] mt-0.5 ${currentRoute === 'global_chat' ? 'font-bold' : 'font-medium'}`}>
            Global Chat
          </span>
        </button>

        {/* 3. Central '+' Prominent Party Creation Action */}
        <div className="flex items-center justify-center px-1">
          <button
            type="button"
            onClick={onCreateParty}
            className="w-11 h-11 rounded-full bg-[#6C5CE7] hover:bg-[#5849DF] text-white flex items-center justify-center shadow-lg shadow-[#6C5CE7]/35 active:scale-95 transition-transform cursor-pointer"
            title="Create Watch Party Room"
            aria-label="Create Watch Party Room"
          >
            <Plus className="w-6 h-6 stroke-[2.5]" />
          </button>
        </div>

        {/* 4. Chat */}
        <button
          type="button"
          onClick={() => onNavigate('chat')}
          className={`flex-1 flex flex-col items-center justify-center py-1.5 rounded-2xl transition-colors cursor-pointer ${
            currentRoute === 'chat'
              ? 'text-[#6C5CE7]'
              : themeMode === 'light'
              ? 'text-slate-400 hover:text-slate-800'
              : 'text-slate-400 hover:text-white'
          }`}
        >
          <MessageCircle className="w-5 h-5" />
          <span className={`text-[10px] mt-0.5 ${currentRoute === 'chat' ? 'font-bold' : 'font-medium'}`}>
            Chat
          </span>
        </button>

        {/* 5. Recents */}
        <button
          type="button"
          onClick={() => onNavigate('recents')}
          className={`flex-1 flex flex-col items-center justify-center py-1.5 rounded-2xl transition-colors cursor-pointer ${
            currentRoute === 'recents'
              ? 'text-[#6C5CE7]'
              : themeMode === 'light'
              ? 'text-slate-400 hover:text-slate-800'
              : 'text-slate-400 hover:text-white'
          }`}
        >
          <Clock className="w-5 h-5" />
          <span className={`text-[10px] mt-0.5 ${currentRoute === 'recents' ? 'font-bold' : 'font-medium'}`}>
            Recents
          </span>
        </button>
      </nav>
    </div>
  );
};
