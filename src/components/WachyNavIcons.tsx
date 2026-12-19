import React, { useId } from 'react';

interface NavIconProps {
  selected?: boolean;
  className?: string;
}

/**
 * 1. Home — Classic Symmetric Rounded House
 * Mathematically centered on a 24x24 grid (center 12, 12) with a clean doorway arch.
 * Selected state fills the house with a crisp transparent doorway cutout.
 */
export const WachyHomeNavIcon: React.FC<NavIconProps> = ({
  selected = false,
  className = 'w-[24px] h-[24px]'
}) => {
  const maskId = useId();

  const housePath =
    'M10.85 3.85 C11.52 3.30 12.48 3.30 13.15 3.85 L19.75 9.25 C20.22 9.64 20.50 10.22 20.50 10.83 V18.00 C20.50 19.38 19.38 20.50 18.00 20.50 H6.00 C4.62 20.50 3.50 19.38 3.50 18.00 V10.83 C3.50 10.22 3.78 9.64 4.25 9.25 Z';

  const doorStrokePath =
    'M9.35 20.50 V16.00 C9.35 14.54 10.54 13.35 12.00 13.35 C13.46 13.35 14.65 14.54 14.65 16.00 V20.50';

  const doorCutoutPath =
    'M9.30 20.75 V16.05 C9.30 14.56 10.51 13.35 12.00 13.35 C13.49 13.35 14.70 14.56 14.70 16.05 V20.75 Z';

  if (selected) {
    return (
      <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
        <defs>
          <mask id={maskId}>
            <rect width="24" height="24" fill="white" />
            <path d={doorCutoutPath} fill="black" />
          </mask>
        </defs>
        <path d={housePath} fill="currentColor" mask={`url(#${maskId})`} />
      </svg>
    );
  }

  return (
    <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
      <path
        d={housePath}
        stroke="currentColor"
        strokeWidth="1.85"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d={doorStrokePath}
        stroke="currentColor"
        strokeWidth="1.75"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
};

/**
 * 2. Chats (DM) — Clean Rounded Speech Bubble
 * Single symmetric message bubble with three evenly spaced dots at cy=10.5.
 * Selected state punches transparent dots through the filled bubble.
 */
export const WachyChatsNavIcon: React.FC<NavIconProps> = ({
  selected = false,
  className = 'w-[24px] h-[24px]'
}) => {
  const maskId = useId();

  const bubblePath =
    'M7.40 4.10 H16.60 C18.75 4.10 20.50 5.85 20.50 8.00 V13.00 C20.50 15.15 18.75 16.90 16.60 16.90 H10.55 L6.25 19.95 C5.78 20.28 5.13 19.95 5.13 19.37 V16.22 C4.13 15.52 3.50 14.34 3.50 13.00 V8.00 C3.50 5.85 5.25 4.10 7.40 4.10 Z';

  if (selected) {
    return (
      <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
        <defs>
          <mask id={maskId}>
            <rect width="24" height="24" fill="white" />
            <circle cx="8.6" cy="10.5" r="1.1" fill="black" />
            <circle cx="12" cy="10.5" r="1.1" fill="black" />
            <circle cx="15.4" cy="10.5" r="1.1" fill="black" />
          </mask>
        </defs>
        <path d={bubblePath} fill="currentColor" mask={`url(#${maskId})`} />
      </svg>
    );
  }

  return (
    <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
      <path
        d={bubblePath}
        stroke="currentColor"
        strokeWidth="1.85"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <circle cx="8.6" cy="10.5" r="1" fill="currentColor" />
      <circle cx="12" cy="10.5" r="1" fill="currentColor" />
      <circle cx="15.4" cy="10.5" r="1" fill="currentColor" />
    </svg>
  );
};

/**
 * 3. Create (+) — Clean Centered Rounded Plus
 * Pure bold rounded cross strictly centered at (12, 12).
 */
export const WachyCreateNavIcon: React.FC<{ className?: string }> = ({
  className = 'w-[24px] h-[24px]'
}) => {
  return (
    <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
      <path
        d="M12 5.5 V18.5 M5.5 12 H18.5"
        stroke="currentColor"
        strokeWidth="2.5"
        strokeLinecap="round"
      />
    </svg>
  );
};

/**
 * 4. Global Chat — Geometrically Symmetric Globe
 * Exact circle (cx=12, cy=12, r=8.5), centered ellipse meridian (rx=3.8, ry=8.5),
 * and straight horizontal equator for crisp legibility at 24px.
 */
export const WachyGlobalChatNavIcon: React.FC<NavIconProps> = ({
  selected = false,
  className = 'w-[24px] h-[24px]'
}) => {
  const maskId = useId();

  if (selected) {
    return (
      <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
        <defs>
          <mask id={maskId}>
            <rect width="24" height="24" fill="white" />
            <ellipse cx="12" cy="12" rx="3.8" ry="8.5" stroke="black" strokeWidth="1.6" />
            <line x1="3.5" y1="12" x2="20.5" y2="12" stroke="black" strokeWidth="1.6" strokeLinecap="round" />
          </mask>
        </defs>
        <circle cx="12" cy="12" r="8.5" fill="currentColor" mask={`url(#${maskId})`} />
      </svg>
    );
  }

  return (
    <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
      <circle cx="12" cy="12" r="8.5" stroke="currentColor" strokeWidth="1.85" />
      <ellipse cx="12" cy="12" rx="3.8" ry="8.5" stroke="currentColor" strokeWidth="1.55" />
      <line x1="3.8" y1="12" x2="20.2" y2="12" stroke="currentColor" strokeWidth="1.55" strokeLinecap="round" />
    </svg>
  );
};

/**
 * 5. Profile — Clean Member Crest Emblem (retained export for reuse)
 * Geometrically symmetric rounded squircle framing balanced head and shoulders.
 */
export const WachyProfileNavIcon: React.FC<NavIconProps> = ({
  selected = false,
  className = 'w-[24px] h-[24px]'
}) => {
  const maskId = useId();

  const shoulderStroke =
    'M6.4 19.2 C7.1 15.8 9.3 14.3 12.0 14.3 C14.7 14.3 16.9 15.8 17.6 19.2';
  const shoulderCutout =
    'M6.3 19.8 C7.0 15.7 9.2 14.1 12.0 14.1 C14.8 14.1 17.0 15.7 17.7 19.8 Z';

  if (selected) {
    return (
      <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
        <defs>
          <mask id={maskId}>
            <rect width="24" height="24" fill="white" />
            <circle cx="12" cy="9.4" r="2.75" fill="black" />
            <path d={shoulderCutout} fill="black" />
          </mask>
        </defs>
        <rect x="3.5" y="3.5" width="17" height="17" rx="5.5" fill="currentColor" mask={`url(#${maskId})`} />
      </svg>
    );
  }

  return (
    <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
      <rect x="3.5" y="3.5" width="17" height="17" rx="5.5" stroke="currentColor" strokeWidth="1.85" />
      <circle cx="12" cy="9.4" r="2.55" stroke="currentColor" strokeWidth="1.75" />
      <path d={shoulderStroke} stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" />
    </svg>
  );
};

/**
 * 6. Recent People — Twin Silhouettes + Recent Time-Orbit Arc
 * Preserves the exact twin-people + curved time arrow design, enlarged slightly
 * and re-aligned cleanly on the 24x24 grid.
 */
export const WachyRecentPeopleNavIcon: React.FC<NavIconProps> = ({
  selected = false,
  className = 'w-[24px] h-[24px]'
}) => {
  const primaryShouldersStroke =
    'M3.6 19.6 C4.0 15.85 6.2 14.1 9.0 14.1 C11.8 14.1 14.0 15.85 14.4 19.6';
  const primaryShouldersFill =
    'M3.6 19.7 C4.0 15.85 6.2 14.0 9.0 14.0 C11.8 14.0 14.0 15.85 14.4 19.7 C14.44 20.12 14.10 20.45 13.68 20.45 H4.32 C3.90 20.45 3.56 20.12 3.6 19.7 Z';
  const secondaryShouldersStroke =
    'M15.2 14.8 C17.55 15.0 19.4 16.5 19.95 19.6';
  const secondaryShouldersFill =
    'M15.1 14.7 C17.6 14.95 19.55 16.5 20.1 19.7 C20.16 20.1 19.84 20.45 19.42 20.45 H15.55 C15.35 18.0 14.85 16.25 14.15 15.05 C14.45 14.88 14.78 14.76 15.1 14.7 Z';
  const recentOrbitArc = 'M13.2 3.9 C16.2 3.55 18.9 4.95 20.1 7.65';
  const recentOrbitArrow = 'M18.15 7.2 L20.15 7.95 L20.6 5.85';

  if (selected) {
    return (
      <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
        <circle cx="15.8" cy="10.3" r="2.2" fill="currentColor" fillOpacity="0.42" />
        <path d={secondaryShouldersFill} fill="currentColor" fillOpacity="0.42" />
        <circle cx="9.0" cy="9.2" r="2.85" fill="currentColor" />
        <path d={primaryShouldersFill} fill="currentColor" />
        <path
          d={recentOrbitArc}
          stroke="currentColor"
          strokeWidth="1.8"
          strokeLinecap="round"
        />
        <path
          d={recentOrbitArrow}
          stroke="currentColor"
          strokeWidth="1.8"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
      </svg>
    );
  }

  return (
    <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
      <circle cx="9.0" cy="9.2" r="2.65" stroke="currentColor" strokeWidth="1.85" />
      <path
        d={primaryShouldersStroke}
        stroke="currentColor"
        strokeWidth="1.85"
        strokeLinecap="round"
      />
      <circle cx="15.8" cy="10.3" r="2.1" stroke="currentColor" strokeWidth="1.7" />
      <path
        d={secondaryShouldersStroke}
        stroke="currentColor"
        strokeWidth="1.7"
        strokeLinecap="round"
      />
      <path
        d={recentOrbitArc}
        stroke="currentColor"
        strokeWidth="1.7"
        strokeLinecap="round"
      />
      <path
        d={recentOrbitArrow}
        stroke="currentColor"
        strokeWidth="1.7"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
};
