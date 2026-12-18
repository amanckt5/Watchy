import React, { useId } from 'react';

interface NavIconProps {
  selected?: boolean;
  className?: string;
}

/**
 * 1. Home — Wachy Cinema Screening Pavilion
 * Softly pitched screening house framing an integrated cinema play prism.
 * Selected state uses a solid fill with a true transparent negative-space play cutout.
 */
export const WachyHomeNavIcon: React.FC<NavIconProps> = ({
  selected = false,
  className = 'w-[22px] h-[22px]'
}) => {
  const maskId = useId();

  const housePath =
    'M11.15 3.65 C11.65 3.25 12.35 3.25 12.85 3.65 L19.65 9.05 C20.1 9.4 20.35 9.95 20.35 10.52 V17.85 C20.35 19.4 19.1 20.65 17.55 20.65 H6.45 C4.9 20.65 3.65 19.4 3.65 17.85 V10.52 C3.65 9.95 3.9 9.4 4.35 9.05 Z';

  const playPrismPath =
    'M10.1 11.1 C10.1 10.56 10.68 10.22 11.15 10.49 L15.45 12.99 C15.92 13.26 15.92 13.94 15.45 14.21 L11.15 16.71 C10.68 16.98 10.1 16.64 10.1 16.1 Z';

  if (selected) {
    return (
      <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
        <defs>
          <mask id={maskId}>
            <rect width="24" height="24" fill="white" />
            <path d={playPrismPath} fill="black" />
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
        strokeWidth="1.8"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d={playPrismPath}
        stroke="currentColor"
        strokeWidth="1.65"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
};

/**
 * 2. Chats (DM) — Overlapping Twin Conversation Bubbles
 * Layered rounded conversation capsules representing 1-on-1 dialogue.
 * Selected state fills the primary bubble with transparent dialogue dashes and a tinted back bubble.
 */
export const WachyChatsNavIcon: React.FC<NavIconProps> = ({
  selected = false,
  className = 'w-[22px] h-[22px]'
}) => {
  const maskId = useId();

  const frontBubblePath =
    'M6.0 7.6 H13.6 C15.15 7.6 16.4 8.85 16.4 10.4 V14.8 C16.4 16.35 15.15 17.6 13.6 17.6 H7.6 L4.1 20.1 C3.75 20.35 3.25 20.08 3.3 19.65 L3.65 16.85 C3.36 16.25 3.2 15.55 3.2 14.8 V10.4 C3.2 8.85 4.45 7.6 6.0 7.6 Z';

  const backBubbleFullPath =
    'M11.8 3.4 H18.0 C19.55 3.4 20.8 4.65 20.8 6.2 V10.8 C20.8 11.65 20.42 12.42 19.82 12.94 L20.25 14.65 C20.35 15.05 19.95 15.38 19.58 15.2 L17.45 14.15 H11.8 C10.25 14.15 9.0 12.9 9.0 11.35 V6.2 C9.0 4.65 10.25 3.4 11.8 3.4 Z';

  const backBubblePeekPath =
    'M9.2 6.4 V6.2 C9.2 4.65 10.45 3.4 12.0 3.4 H18.0 C19.55 3.4 20.8 4.65 20.8 6.2 V10.9 C20.8 11.68 20.45 12.4 19.9 12.9 L20.3 14.55 C20.4 14.95 20.0 15.28 19.64 15.1 L17.85 14.2 H17.1';

  if (selected) {
    return (
      <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
        <defs>
          <mask id={maskId}>
            <rect width="24" height="24" fill="white" />
            <line
              x1="6.8"
              y1="11.4"
              x2="12.8"
              y2="11.4"
              stroke="black"
              strokeWidth="1.75"
              strokeLinecap="round"
            />
            <line
              x1="6.8"
              y1="14.1"
              x2="10.5"
              y2="14.1"
              stroke="black"
              strokeWidth="1.75"
              strokeLinecap="round"
            />
          </mask>
        </defs>
        <path d={backBubbleFullPath} fill="currentColor" fillOpacity="0.34" />
        <path d={frontBubblePath} fill="currentColor" mask={`url(#${maskId})`} />
      </svg>
    );
  }

  return (
    <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
      <path
        d={backBubblePeekPath}
        stroke="currentColor"
        strokeWidth="1.7"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d={frontBubblePath}
        stroke="currentColor"
        strokeWidth="1.8"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <line
        x1="6.8"
        y1="11.4"
        x2="12.8"
        y2="11.4"
        stroke="currentColor"
        strokeWidth="1.65"
        strokeLinecap="round"
      />
      <line
        x1="6.8"
        y1="14.1"
        x2="10.4"
        y2="14.1"
        stroke="currentColor"
        strokeWidth="1.65"
        strokeLinecap="round"
      />
    </svg>
  );
};

/**
 * 3. Create (+) — Wachy Cinema Viewfinder Plus
 * Custom rounded-arm plus framed by delicate symmetric cinema-frame corners.
 */
export const WachyCreateNavIcon: React.FC<{ className?: string }> = ({
  className = 'w-[22px] h-[22px]'
}) => {
  return (
    <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
      {/* Subtle cinema viewfinder corner arcs */}
      <path
        d="M5.2 8.2 V6.8 C5.2 5.92 5.92 5.2 6.8 5.2 H8.2"
        stroke="currentColor"
        strokeOpacity="0.58"
        strokeWidth="1.65"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M15.8 18.8 H17.2 C18.08 18.8 18.8 18.08 18.8 17.2 V15.8"
        stroke="currentColor"
        strokeOpacity="0.58"
        strokeWidth="1.65"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      {/* Sculpted rounded central plus */}
      <path
        d="M12 7.1 V16.9 M7.1 12 H16.9"
        stroke="currentColor"
        strokeWidth="2.35"
        strokeLinecap="round"
      />
    </svg>
  );
};

/**
 * 4. Global Chat — Unified Globe + Speech Sphere
 * Circular Earth silhouette whose rim flows into a lower-right chat pointer.
 * Selected state punches transparent meridian and curved equator lines through the filled sphere.
 */
export const WachyGlobalChatNavIcon: React.FC<NavIconProps> = ({
  selected = false,
  className = 'w-[22px] h-[22px]'
}) => {
  const maskId = useId();

  const globeBubblePath =
    'M11.8 3.6 C16.33 3.6 20.0 7.27 20.0 11.8 C20.0 13.45 19.51 14.99 18.67 16.28 L19.85 19.35 C20.02 19.8 19.58 20.23 19.13 20.05 L15.96 18.88 C14.74 19.59 13.32 20.0 11.8 20.0 C7.27 20.0 3.6 16.33 3.6 11.8 C3.6 7.27 7.27 3.6 11.8 3.6 Z';

  const leftMeridian = 'M11.8 3.8 C9.45 6.15 8.65 8.9 8.65 11.8 C8.65 14.7 9.45 17.45 11.8 19.8';
  const rightMeridian = 'M11.8 3.8 C14.15 6.15 14.95 8.9 14.95 11.8 C14.95 14.7 14.15 17.45 11.8 19.8';
  const equatorCurve = 'M4.0 11.4 Q11.8 13.1 19.6 11.4';

  if (selected) {
    return (
      <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
        <defs>
          <mask id={maskId}>
            <rect width="24" height="24" fill="white" />
            <path d={leftMeridian} stroke="black" strokeWidth="1.5" strokeLinecap="round" />
            <path d={rightMeridian} stroke="black" strokeWidth="1.5" strokeLinecap="round" />
            <path d={equatorCurve} stroke="black" strokeWidth="1.5" strokeLinecap="round" />
          </mask>
        </defs>
        <path d={globeBubblePath} fill="currentColor" mask={`url(#${maskId})`} />
      </svg>
    );
  }

  return (
    <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
      <path
        d={globeBubblePath}
        stroke="currentColor"
        strokeWidth="1.8"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path d={leftMeridian} stroke="currentColor" strokeWidth="1.45" strokeLinecap="round" />
      <path d={rightMeridian} stroke="currentColor" strokeWidth="1.45" strokeLinecap="round" />
      <path d={equatorCurve} stroke="currentColor" strokeWidth="1.45" strokeLinecap="round" />
    </svg>
  );
};

/**
 * 5. Profile — Wachy Member Crest Emblem
 * Softly rounded squircle identity crest framing a balanced head and shoulder arch.
 * Selected state fills the crest with a crisp transparent portrait silhouette cutout.
 */
export const WachyProfileNavIcon: React.FC<NavIconProps> = ({
  selected = false,
  className = 'w-[22px] h-[22px]'
}) => {
  const maskId = useId();

  const squircleFramePath =
    'M9.2 3.6 H14.8 C17.89 3.6 20.4 6.11 20.4 9.2 V14.8 C20.4 17.89 17.89 20.4 14.8 20.4 H9.2 C6.11 20.4 3.6 17.89 3.6 14.8 V9.2 C3.6 6.11 6.11 3.6 9.2 3.6 Z';

  const shoulderArchStrokePath =
    'M6.8 18.5 C7.5 15.75 9.55 14.35 12.0 14.35 C14.45 14.35 16.5 15.75 17.2 18.5';

  const shoulderArchCutoutPath =
    'M6.7 19.1 C7.3 15.65 9.35 14.2 12.0 14.2 C14.65 14.2 16.7 15.65 17.3 19.1 C17.38 19.55 17.02 19.95 16.56 19.95 H7.44 C6.98 19.95 6.62 19.55 6.7 19.1 Z';

  if (selected) {
    return (
      <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
        <defs>
          <mask id={maskId}>
            <rect width="24" height="24" fill="white" />
            <circle cx="12" cy="9.45" r="2.65" fill="black" />
            <path d={shoulderArchCutoutPath} fill="black" />
          </mask>
        </defs>
        <path d={squircleFramePath} fill="currentColor" mask={`url(#${maskId})`} />
      </svg>
    );
  }

  return (
    <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
      <path
        d={squircleFramePath}
        stroke="currentColor"
        strokeWidth="1.8"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <circle cx="12" cy="9.55" r="2.45" stroke="currentColor" strokeWidth="1.7" />
      <path
        d={shoulderArchStrokePath}
        stroke="currentColor"
        strokeWidth="1.75"
        strokeLinecap="round"
      />
    </svg>
  );
};

/**
 * 6. Recent People — Twin Silhouettes + Recent Time-Orbit Arc
 * Two overlapping rounded person forms crowned by a subtle orbital time arc.
 */
export const WachyRecentPeopleNavIcon: React.FC<NavIconProps> = ({
  selected = false,
  className = 'w-[22px] h-[22px]'
}) => {
  const primaryShouldersStroke =
    'M4.2 19.2 C4.6 15.9 6.8 14.3 9.5 14.3 C12.2 14.3 14.4 15.9 14.8 19.2';
  const primaryShouldersFill =
    'M4.2 19.4 C4.6 15.8 6.8 14.2 9.5 14.2 C12.2 14.2 14.4 15.8 14.8 19.4 C14.85 19.8 14.52 20.1 14.12 20.1 H4.88 C4.48 20.1 4.15 19.8 4.2 19.4 Z';
  const secondaryShouldersStroke =
    'M15.1 15.0 C17.3 15.2 19.0 16.5 19.5 19.2';
  const secondaryShouldersFill =
    'M15.1 14.9 C17.4 15.1 19.2 16.5 19.7 19.35 C19.75 19.75 19.44 20.1 19.02 20.1 H15.6 C15.4 17.9 14.9 16.3 14.2 15.2 C14.5 15.05 14.8 14.95 15.1 14.9 Z';
  const recentOrbitArc = 'M13.5 4.2 C16.3 3.9 18.8 5.2 19.9 7.6';
  const recentOrbitArrow = 'M18.1 7.2 L20.0 7.9 L20.4 5.9';

  if (selected) {
    return (
      <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
        <circle cx="15.9" cy="10.6" r="2.15" fill="currentColor" fillOpacity="0.4" />
        <path d={secondaryShouldersFill} fill="currentColor" fillOpacity="0.4" />
        <circle cx="9.5" cy="9.6" r="2.75" fill="currentColor" />
        <path d={primaryShouldersFill} fill="currentColor" />
        <path
          d={recentOrbitArc}
          stroke="currentColor"
          strokeWidth="1.75"
          strokeLinecap="round"
        />
        <path
          d={recentOrbitArrow}
          stroke="currentColor"
          strokeWidth="1.75"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
      </svg>
    );
  }

  return (
    <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
      <circle cx="9.5" cy="9.6" r="2.55" stroke="currentColor" strokeWidth="1.8" />
      <path
        d={primaryShouldersStroke}
        stroke="currentColor"
        strokeWidth="1.8"
        strokeLinecap="round"
      />
      <circle cx="15.9" cy="10.6" r="2.0" stroke="currentColor" strokeWidth="1.65" />
      <path
        d={secondaryShouldersStroke}
        stroke="currentColor"
        strokeWidth="1.65"
        strokeLinecap="round"
      />
      <path
        d={recentOrbitArc}
        stroke="currentColor"
        strokeWidth="1.65"
        strokeLinecap="round"
      />
      <path
        d={recentOrbitArrow}
        stroke="currentColor"
        strokeWidth="1.65"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
};
