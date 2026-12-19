import React from 'react';
import {
  WachyChatsNavIcon,
  WachyCreateNavIcon,
  WachyGlobalChatNavIcon,
  WachyHomeNavIcon,
  WachyRecentPeopleNavIcon
} from './WachyNavIcons';

export type MainNavRoute = 'home' | 'chat' | 'global_chat' | 'recent_people';

interface WachyBottomNavProps {
  currentRoute: MainNavRoute | 'recents';
  themeMode: 'dark' | 'light';
  onNavigate: (route: MainNavRoute) => void;
  onCreateParty: () => void;
}

/**
 * Wachy Floating Glass Bottom Navigation Bar
 * - Equal 5-slot grid layout: [ Home ] [ Chats ] [ + ] [ Global Chat ] [ Profile ]
 * - Central '+' creation action locked at exact horizontal center
 * - Custom-designed Wachy geometric icons with distinct filled vs stroke states
 */
export const WachyBottomNav: React.FC<WachyBottomNavProps> = ({
  currentRoute,
  themeMode,
  onNavigate,
  onCreateParty
}) => {
  const activeColorClass =
    themeMode === 'light' ? 'text-wachy-accent' : 'text-wachy-accent-dark';
  const inactiveColorClass =
    themeMode === 'light'
      ? 'text-slate-500 hover:text-slate-800'
      : 'text-slate-400 hover:text-slate-100';
  const activeBarClass =
    themeMode === 'light' ? 'bg-wachy-accent' : 'bg-wachy-accent-dark';

  const renderNavItem = (
    route: MainNavRoute,
    label: string,
    icon: React.ReactNode
  ) => {
    const isSelected = currentRoute === route;
    return (
      <button
        key={route}
        type="button"
        onClick={() => onNavigate(route)}
        aria-current={isSelected ? 'page' : undefined}
        className={`w-full h-full min-w-0 px-0.5 flex flex-col items-center justify-center rounded-2xl transition-colors duration-150 active:scale-95 cursor-pointer ${
          isSelected ? activeColorClass : inactiveColorClass
        }`}
      >
        {icon}
        <span
          className={`text-[9.5px] leading-tight mt-0.5 whitespace-nowrap truncate max-w-full tracking-tight ${
            isSelected ? 'font-bold' : 'font-medium'
          }`}
        >
          {label}
        </span>
        <span
          aria-hidden="true"
          className={`mt-0.5 h-[2.5px] w-3 rounded-full transition-opacity duration-150 ${
            isSelected ? `${activeBarClass} opacity-100` : 'opacity-0'
          }`}
        />
      </button>
    );
  };

  return (
    <div className="absolute bottom-3 left-3 right-3 z-30 pointer-events-auto select-none pb-[env(safe-area-inset-bottom,0px)]">
      <nav
        aria-label="Main Application Navigation"
        className={`h-[64px] px-2 rounded-[28px] grid grid-cols-5 items-center transition-colors ${
          themeMode === 'light'
            ? 'frosted-glass-nav-light text-slate-800'
            : 'frosted-glass-nav-dark text-white'
        }`}
      >
        {/* 1. Home */}
        {renderNavItem(
          'home',
          'Home',
          <WachyHomeNavIcon selected={currentRoute === 'home'} />
        )}

        {/* 2. Chats (DM) */}
        {renderNavItem(
          'chat',
          'Chats',
          <WachyChatsNavIcon selected={currentRoute === 'chat'} />
        )}

        {/* 3. Central '+' Create Room Action (Exact Horizontal Center) */}
        <div className="w-full h-full flex items-center justify-center">
          <button
            type="button"
            onClick={onCreateParty}
            className="w-[46px] h-[46px] rounded-[16px] bg-gradient-to-br from-wachy-accent to-wachy-accent-end hover:brightness-95 border border-white/25 text-wachy-on-accent-light flex items-center justify-center shadow-md shadow-wachy-accent/25 active:scale-95 transition-transform duration-150 cursor-pointer"
            title="Create Room"
            aria-label="Create Room"
          >
            <WachyCreateNavIcon className="w-[24px] h-[24px]" />
          </button>
        </div>

        {/* 4. Global Chat */}
        {renderNavItem(
          'global_chat',
          'Global Chat',
          <WachyGlobalChatNavIcon selected={currentRoute === 'global_chat'} />
        )}

        {/* 5. Recent People */}
        {renderNavItem(
          'recent_people',
          'Recent',
          <WachyRecentPeopleNavIcon selected={currentRoute === 'recent_people'} />
        )}
      </nav>
    </div>
  );
};
