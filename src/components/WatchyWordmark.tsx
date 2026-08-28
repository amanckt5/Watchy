import React from 'react';

export type WordmarkSize = 'sm' | 'md' | 'lg' | 'xl';

interface WatchyWordmarkProps {
  size?: WordmarkSize;
  className?: string;
  themeMode?: 'light' | 'dark';
}

/**
 * Reusable official Watchy Brand Wordmark component.
 * Single source of truth for Watchy logo text throughout the app.
 * - LIGHT MODE: Black text (#0F172A / slate-900)
 * - DARK MODE: White text (#FFFFFF)
 * - Clean, bold/black typography with balanced tracking, strictly no gradients, glows, or accent tints.
 */
export const WatchyWordmark: React.FC<WatchyWordmarkProps> = ({
  size = 'md',
  className = '',
  themeMode
}) => {
  const sizeClasses: Record<WordmarkSize, string> = {
    sm: 'text-sm tracking-[0.14em]',
    md: 'text-base tracking-[0.16em]',
    lg: 'text-2xl tracking-[0.18em]',
    xl: 'text-3xl tracking-[0.2em]',
  };

  const colorClass = themeMode
    ? themeMode === 'light'
      ? 'text-[#0F172A]'
      : 'text-white'
    : 'text-[#0F172A] dark:text-white';

  return (
    <span
      className={`font-black uppercase select-none ${sizeClasses[size]} ${colorClass} ${className}`}
      aria-label="WATCHY"
    >
      WATCHY
    </span>
  );
};
