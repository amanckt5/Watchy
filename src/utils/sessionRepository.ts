import { clearLocalSessionOnly } from './usernameValidation';

export interface SessionRevocationResult {
  ok: boolean;
  isServerAuthoritative: boolean;
  revokedCount?: number;
  errorMessage?: string;
}

export interface SessionRepository {
  logoutCurrentDevice(): Promise<void>;
  revokeAllDevices(): Promise<SessionRevocationResult>;
}

/**
 * Honest mock session repository:
 * - Ordinary logout clears only this device's local session flag.
 * - Multi-device revocation fails closed until Supabase Auth global revocation is connected.
 */
export const mockSessionRepository: SessionRepository = {
  async logoutCurrentDevice(): Promise<void> {
    clearLocalSessionOnly();
  },

  async revokeAllDevices(): Promise<SessionRevocationResult> {
    await new Promise((resolve) => setTimeout(resolve, 350));
    return {
      ok: false,
      isServerAuthoritative: false,
      errorMessage:
        'Could not log out from all devices because Supabase session revocation is not connected yet. Use regular Log Out to sign out of this device only.'
    };
  }
};
