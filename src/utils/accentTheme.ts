export interface WachyAccentPreset {
  id: string;
  name: string;
  lightPrimary: string;
  darkPrimary: string;
  gradientStart: string;
  gradientMiddle: string;
  gradientEnd: string;
  onLightPrimary: string;
  onDarkPrimary: string;
}

export const ACCENT_STORAGE_KEY = 'wachy_accent_color';

export const WACHY_ACCENT_PRESETS: WachyAccentPreset[] = [
  {
    id: 'default',
    name: 'Default',
    lightPrimary: '#6C5CE7',
    darkPrimary: '#8C7FF8',
    gradientStart: '#6C5CE7',
    gradientMiddle: '#7668EC',
    gradientEnd: '#8273F5',
    onLightPrimary: '#FFFFFF',
    onDarkPrimary: '#12101A'
  },
  {
    id: 'cotton_candy',
    name: 'Cotton Candy Pink',
    lightPrimary: '#D96497',
    darkPrimary: '#F29BC0',
    gradientStart: '#D96497',
    gradientMiddle: '#E67DAA',
    gradientEnd: '#F08FB9',
    onLightPrimary: '#FFFFFF',
    onDarkPrimary: '#280D1B'
  },
  {
    id: 'lavender',
    name: 'Lavender',
    lightPrimary: '#846BD1',
    darkPrimary: '#B09EF0',
    gradientStart: '#846BD1',
    gradientMiddle: '#977FE2',
    gradientEnd: '#A28EE8',
    onLightPrimary: '#FFFFFF',
    onDarkPrimary: '#1A1133'
  },
  {
    id: 'baby_blue',
    name: 'Baby Blue',
    lightPrimary: '#478FD1',
    darkPrimary: '#7FBBEF',
    gradientStart: '#478FD1',
    gradientMiddle: '#5EA4E2',
    gradientEnd: '#6EAFE8',
    onLightPrimary: '#FFFFFF',
    onDarkPrimary: '#0A2033'
  },
  {
    id: 'peach',
    name: 'Peach',
    lightPrimary: '#D67554',
    darkPrimary: '#F2A586',
    gradientStart: '#D67554',
    gradientMiddle: '#E48A69',
    gradientEnd: '#EE9676',
    onLightPrimary: '#FFFFFF',
    onDarkPrimary: '#2B140C'
  },
  {
    id: 'mint',
    name: 'Mint',
    lightPrimary: '#2C9C7F',
    darkPrimary: '#62C9AE',
    gradientStart: '#2C9C7F',
    gradientMiddle: '#3DB394',
    gradientEnd: '#4BBFA1',
    onLightPrimary: '#FFFFFF',
    onDarkPrimary: '#09241D'
  },
  {
    id: 'butter_yellow',
    name: 'Butter Yellow',
    lightPrimary: '#C9981F',
    darkPrimary: '#EACA63',
    gradientStart: '#C9981F',
    gradientMiddle: '#D9A832',
    gradientEnd: '#E0B848',
    onLightPrimary: '#261C03',
    onDarkPrimary: '#241B04'
  },
  {
    id: 'coral',
    name: 'Coral',
    lightPrimary: '#D96262',
    darkPrimary: '#F09494',
    gradientStart: '#D96262',
    gradientMiddle: '#E67777',
    gradientEnd: '#EC8080',
    onLightPrimary: '#FFFFFF',
    onDarkPrimary: '#2B0F0F'
  },
  {
    id: 'periwinkle',
    name: 'Periwinkle',
    lightPrimary: '#5C72CE',
    darkPrimary: '#90A1EC',
    gradientStart: '#5C72CE',
    gradientMiddle: '#6F85E0',
    gradientEnd: '#7D91E2',
    onLightPrimary: '#FFFFFF',
    onDarkPrimary: '#111833'
  },
  {
    id: 'rose',
    name: 'Rose',
    lightPrimary: '#C6567A',
    darkPrimary: '#E58AA6',
    gradientStart: '#C6567A',
    gradientMiddle: '#D66C8E',
    gradientEnd: '#DC7696',
    onLightPrimary: '#FFFFFF',
    onDarkPrimary: '#290C16'
  },
  {
    id: 'aqua',
    name: 'Aqua',
    lightPrimary: '#2496A6',
    darkPrimary: '#5EC4D2',
    gradientStart: '#2496A6',
    gradientMiddle: '#36ABBC',
    gradientEnd: '#44B5C4',
    onLightPrimary: '#FFFFFF',
    onDarkPrimary: '#072327'
  },
  {
    id: 'lilac',
    name: 'Lilac',
    lightPrimary: '#9A66C2',
    darkPrimary: '#C39BE2',
    gradientStart: '#9A66C2',
    gradientMiddle: '#AA77D2',
    gradientEnd: '#B386D6',
    onLightPrimary: '#FFFFFF',
    onDarkPrimary: '#221030'
  },
  {
    id: 'sage',
    name: 'Sage',
    lightPrimary: '#558667',
    darkPrimary: '#8AB59A',
    gradientStart: '#558667',
    gradientMiddle: '#679979',
    gradientEnd: '#74A386',
    onLightPrimary: '#FFFFFF',
    onDarkPrimary: '#0F2116'
  }
];

export const DEFAULT_ACCENT_PRESET = WACHY_ACCENT_PRESETS[0];

export function getAccentPresetById(id: string | null | undefined): WachyAccentPreset {
  if (!id) return DEFAULT_ACCENT_PRESET;
  return WACHY_ACCENT_PRESETS.find((preset) => preset.id === id) ?? DEFAULT_ACCENT_PRESET;
}

export function loadSavedAccentId(): string {
  try {
    const raw = window.localStorage.getItem(ACCENT_STORAGE_KEY);
    return getAccentPresetById(raw).id;
  } catch {
    return DEFAULT_ACCENT_PRESET.id;
  }
}

export function saveAccentId(id: string): void {
  try {
    window.localStorage.setItem(ACCENT_STORAGE_KEY, getAccentPresetById(id).id);
  } catch {
    // Storage unavailable; session state still updates immediately.
  }
}

export function applyAccentCssVars(preset: WachyAccentPreset, themeMode: 'dark' | 'light'): void {
  const root = document.documentElement;
  const isDark = themeMode === 'dark';
  const active = isDark ? preset.darkPrimary : preset.lightPrimary;
  const onActive = isDark ? preset.onDarkPrimary : preset.onLightPrimary;

  root.style.setProperty('--wachy-accent', preset.lightPrimary);
  root.style.setProperty('--wachy-accent-dark', preset.darkPrimary);
  root.style.setProperty('--wachy-accent-active', active);
  root.style.setProperty('--wachy-accent-start', preset.gradientStart);
  root.style.setProperty('--wachy-accent-middle', preset.gradientMiddle);
  root.style.setProperty('--wachy-accent-end', preset.gradientEnd);
  root.style.setProperty('--wachy-on-accent', onActive);
  root.style.setProperty('--wachy-on-accent-light', preset.onLightPrimary);
  root.style.setProperty('--wachy-accent-light', preset.darkPrimary);
}

/**
 * Primary bottom-navigation swipe order (strictly excludes the central '+' Create Room action).
 */
export const PRIMARY_SWIPE_ORDER = ['home', 'chat', 'global_chat', 'recent_people'] as const;
export type PrimarySwipeRoute = (typeof PRIMARY_SWIPE_ORDER)[number];

export function getNextSwipeRoute(
  currentRoute: string,
  direction: 'left' | 'right'
): PrimarySwipeRoute | null {
  const idx = PRIMARY_SWIPE_ORDER.indexOf(currentRoute as PrimarySwipeRoute);
  if (idx === -1) return null;
  const targetIdx = direction === 'left' ? idx + 1 : idx - 1;
  return PRIMARY_SWIPE_ORDER[targetIdx] ?? null;
}
