import { ModerationActionRecord, ModerationAppeal } from '../types/systemMessage';

const STORAGE_KEY_APPEALS = 'wachy_moderation_appeals_v1';
const DAY_MS = 86_400_000;
const BASE_NOW = Date.now();

export const APPEAL_MIN_LENGTH = 10;
export const APPEAL_MAX_LENGTH = 1000;

export function validateAppealExplanation(text: string): string | null {
  const trimmed = text.trim();
  if (!trimmed) return 'Please explain why you are appealing this action.';
  if (trimmed.length < APPEAL_MIN_LENGTH) {
    return `Please provide at least ${APPEAL_MIN_LENGTH} characters of context.`;
  }
  if (trimmed.length > APPEAL_MAX_LENGTH) {
    return `Explanation must be ${APPEAL_MAX_LENGTH} characters or fewer.`;
  }
  return null;
}

export const INITIAL_MODERATION_ACTIONS: ModerationActionRecord[] = [
  {
    id: 'mod_temp_ban_01',
    actionType: 'Temporary Ban',
    affectedFeature: 'Full Account Access',
    reason: 'Repeated room disruption reports during a public Watch Party.',
    startDateMs: BASE_NOW - DAY_MS,
    expiryDateMs: BASE_NOW + DAY_MS * 6,
    isPermanent: false,
    appealEligible: true,
    issuedBy: 'Wachy Team'
  },
  {
    id: 'mod_perm_ban_01',
    actionType: 'Permanent Ban',
    affectedFeature: 'Account Access',
    reason: 'Severe violation of Wachy Community Safety Guidelines (preview sample record).',
    startDateMs: BASE_NOW - DAY_MS * 14,
    expiryDateMs: null,
    isPermanent: true,
    appealEligible: true,
    issuedBy: 'Wachy Team'
  },
  {
    id: 'mod_chat_restrict_01',
    actionType: 'Chat Restriction',
    affectedFeature: 'Global Chat & Room Chat',
    reason: 'Spamming repeated promotional links in Global Chat.',
    startDateMs: BASE_NOW - DAY_MS * 2,
    expiryDateMs: BASE_NOW + DAY_MS * 5,
    isPermanent: false,
    appealEligible: true,
    issuedBy: 'Wachy Team'
  },
  {
    id: 'mod_feature_restrict_01',
    actionType: 'Feature Restriction',
    affectedFeature: 'Voice Mic & Public Room Hosting',
    reason: 'Unverified audio abuse reports inside a public Hangout Room.',
    startDateMs: BASE_NOW - DAY_MS * 10,
    expiryDateMs: BASE_NOW + DAY_MS * 4,
    isPermanent: false,
    appealEligible: true,
    issuedBy: 'Wachy Team'
  }
];

const SEEDED_APPEALS: ModerationAppeal[] = [
  {
    id: 'appeal_seed_chat_01',
    moderationActionId: 'mod_chat_restrict_01',
    explanation:
      'I shared the movie trailer link twice by mistake while reconnecting on mobile data. It will not happen again.',
    submittedAtMs: BASE_NOW - DAY_MS,
    status: 'pending',
    isServerAuthoritative: false
  },
  {
    id: 'appeal_seed_feat_01',
    moderationActionId: 'mod_feature_restrict_01',
    explanation: 'My microphone picked up background TV noise during the Hangout session.',
    submittedAtMs: BASE_NOW - DAY_MS * 8,
    status: 'rejected',
    teamResponse:
      'We reviewed the room report history and kept the temporary voice/hosting restriction in place until expiry. You can still join watch parties and use DM chat normally.',
    respondedAtMs: BASE_NOW - DAY_MS * 6,
    isServerAuthoritative: false
  }
];

export interface ModerationRepository {
  isBackendConnected: boolean;
  getActions(): ModerationActionRecord[];
  getAppeals(): ModerationAppeal[];
  getLatestAppealForAction(actionId: string): ModerationAppeal | undefined;
  submitAppeal(
    moderationActionId: string,
    explanation: string
  ): Promise<{ ok: true; appeal: ModerationAppeal } | { ok: false; error: string }>;
}

function loadStoredAppeals(): ModerationAppeal[] {
  try {
    const raw = localStorage.getItem(STORAGE_KEY_APPEALS);
    if (!raw) return [...SEEDED_APPEALS];
    const parsed = JSON.parse(raw) as ModerationAppeal[];
    const byId = new Map<string, ModerationAppeal>();
    [...parsed, ...SEEDED_APPEALS].forEach((a) => {
      if (!byId.has(a.id)) byId.set(a.id, a);
    });
    return Array.from(byId.values()).sort((a, b) => b.submittedAtMs - a.submittedAtMs);
  } catch {
    return [...SEEDED_APPEALS];
  }
}

function persistAppeals(appeals: ModerationAppeal[]) {
  try {
    const customOnly = appeals.filter((a) => !a.id.startsWith('appeal_seed_'));
    localStorage.setItem(STORAGE_KEY_APPEALS, JSON.stringify(customOnly));
  } catch {}
}

export const mockModerationRepository: ModerationRepository = {
  isBackendConnected: false,

  getActions() {
    return INITIAL_MODERATION_ACTIONS;
  },

  getAppeals() {
    return loadStoredAppeals();
  },

  getLatestAppealForAction(actionId: string) {
    return loadStoredAppeals()
      .filter((a) => a.moderationActionId === actionId)
      .sort((a, b) => b.submittedAtMs - a.submittedAtMs)[0];
  },

  async submitAppeal(moderationActionId: string, explanation: string) {
    const action = INITIAL_MODERATION_ACTIONS.find((a) => a.id === moderationActionId);
    if (!action) return { ok: false, error: 'Moderation record not found.' };
    if (!action.appealEligible) {
      return { ok: false, error: 'Appeals are not available for this action.' };
    }
    const validationError = validateAppealExplanation(explanation);
    if (validationError) return { ok: false, error: validationError };

    const existing = loadStoredAppeals();
    const hasPending = existing.some(
      (a) => a.moderationActionId === moderationActionId && a.status === 'pending'
    );
    if (hasPending) {
      return {
        ok: false,
        error: 'An appeal for this moderation action is already pending Wachy Team review.'
      };
    }

    // Never auto-approve or reject appeals client-side; save strictly as Pending Review.
    const appeal: ModerationAppeal = {
      id: `appeal_${Date.now()}`,
      moderationActionId,
      explanation: explanation.trim(),
      submittedAtMs: Date.now(),
      status: 'pending',
      isServerAuthoritative: false
    };

    const next = [appeal, ...existing];
    persistAppeals(next);
    return { ok: true, appeal };
  }
};
