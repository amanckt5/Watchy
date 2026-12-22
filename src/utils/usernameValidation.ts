/**
 * Client-side username validation & mock availability check boundary.
 *
 * NOTE: Client-side validation checks format only. Final uniqueness MUST be
 * enforced server-side with a database UNIQUE constraint (e.g. Supabase Postgres).
 */
export const USERNAME_MIN_LENGTH = 3;
export const USERNAME_MAX_LENGTH = 20;

const USERNAME_REGEX = /^[a-z0-9][a-z0-9._]*[a-z0-9]$/;

export const RESERVED_USERNAMES = new Set([
  'admin',
  'administrator',
  'wachy',
  'wachyteam',
  'wachy_team',
  'support',
  'moderator',
  'mod',
  'system',
  'owner',
  'official',
  'security',
  'help'
]);

const MOCK_TAKEN_USERNAMES = new Set([
  'alex_watcher',
  'maya_streams',
  'kenji_s',
  'elena_chill',
  'marcus_v',
  'chloe_b'
]);

export const STORAGE_KEY_PROFILE = 'wachy_user_profile_v1';
export const STORAGE_KEY_LOCAL_SESSION = 'wachy_local_session_active_v1';

export interface PersistedUserProfile {
  name: string;
  username: string;
  dob: string;
  gender: 'male' | 'female' | 'other';
  profileCompleted: boolean;
}

export type UsernameAvailabilityStatus =
  | 'idle'
  | 'checking'
  | 'available'
  | 'taken'
  | 'invalid'
  | 'error';

export interface UsernameAvailabilityResult {
  username: string;
  isAvailable: boolean;
  message: string;
  isServerAuthoritative: boolean;
}

export interface UsernameRepository {
  checkAvailability(username: string): Promise<UsernameAvailabilityResult>;
}

export function normalizeUsername(raw: string): string {
  return raw.trim().replace(/^@+/, '').toLowerCase();
}

export function sanitizeUsernameInput(raw: string): string {
  return raw
    .replace(/^@+/, '')
    .toLowerCase()
    .replace(/[^a-z0-9._]/g, '')
    .slice(0, USERNAME_MAX_LENGTH);
}

export function validateUsernameFormat(raw: string): string | null {
  const value = normalizeUsername(raw);
  if (!value) return 'Username is required.';
  if (value.length < USERNAME_MIN_LENGTH) {
    return `Username must be at least ${USERNAME_MIN_LENGTH} characters.`;
  }
  if (value.length > USERNAME_MAX_LENGTH) {
    return `Username must be ${USERNAME_MAX_LENGTH} characters or fewer.`;
  }
  if (raw.includes(' ')) return 'Username cannot contain spaces.';
  if (/[^a-z0-9._]/.test(value)) {
    return 'Only lowercase letters, numbers, dots (.) and underscores (_) are allowed.';
  }
  if (!/^[a-z0-9]/.test(value)) return 'Username must start with a letter or number.';
  if (!/[a-z0-9]$/.test(value)) return 'Username must end with a letter or number.';
  if (value.includes('..') || value.includes('__') || value.includes('._') || value.includes('_.')) {
    return 'Avoid consecutive dots or underscores.';
  }
  if (!USERNAME_REGEX.test(value)) {
    return 'Enter a valid username using letters, numbers, dots, or underscores.';
  }
  if (RESERVED_USERNAMES.has(value)) return 'This username is reserved by Wachy.';
  return null;
}

export function loadPersistedProfile(): PersistedUserProfile | null {
  try {
    const raw = localStorage.getItem(STORAGE_KEY_PROFILE);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Partial<PersistedUserProfile>;
    if (!parsed.profileCompleted || !parsed.username || validateUsernameFormat(parsed.username) !== null) {
      return null;
    }
    return {
      name: parsed.name || 'Wachy User',
      username: normalizeUsername(parsed.username),
      dob: parsed.dob || '',
      gender: parsed.gender || 'other',
      profileCompleted: true
    };
  } catch {
    return null;
  }
}

export function savePersistedProfile(profile: PersistedUserProfile): void {
  try {
    const normalized: PersistedUserProfile = {
      ...profile,
      name: profile.name.trim(),
      username: normalizeUsername(profile.username),
      profileCompleted: true
    };
    localStorage.setItem(STORAGE_KEY_PROFILE, JSON.stringify(normalized));
    localStorage.setItem(STORAGE_KEY_LOCAL_SESSION, 'true');
  } catch {}
}

export function hasLocalSession(): boolean {
  try {
    return localStorage.getItem(STORAGE_KEY_LOCAL_SESSION) === 'true' && loadPersistedProfile() !== null;
  } catch {
    return false;
  }
}

export function clearLocalSessionOnly(): void {
  try {
    localStorage.setItem(STORAGE_KEY_LOCAL_SESSION, 'false');
  } catch {}
}

export const mockUsernameRepository: UsernameRepository = {
  async checkAvailability(rawUsername: string): Promise<UsernameAvailabilityResult> {
    const username = normalizeUsername(rawUsername);
    const formatError = validateUsernameFormat(username);
    if (formatError) {
      return {
        username,
        isAvailable: false,
        message: formatError,
        isServerAuthoritative: false
      };
    }

    await new Promise((resolve) => setTimeout(resolve, 260));
    const currentOwn = loadPersistedProfile()?.username;
    const isTaken = username !== currentOwn && MOCK_TAKEN_USERNAMES.has(username);

    return isTaken
      ? {
          username,
          isAvailable: false,
          message: `@${username} is already taken. Try another handle.`,
          isServerAuthoritative: false
        }
      : {
          username,
          isAvailable: true,
          message: `@${username} looks available (preview check — final uniqueness verified by server).`,
          isServerAuthoritative: false
        };
  }
};
