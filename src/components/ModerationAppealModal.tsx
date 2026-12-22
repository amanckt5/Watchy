import React, { useState } from 'react';
import {
  AlertCircle,
  CheckCircle2,
  Gavel,
  Hourglass,
  Info,
  RefreshCw,
  X
} from 'lucide-react';
import { ModerationActionRecord, ModerationAppeal } from '../types/systemMessage';
import {
  APPEAL_MAX_LENGTH,
  APPEAL_MIN_LENGTH,
  validateAppealExplanation
} from '../utils/moderationRepository';

interface ModerationAppealModalProps {
  themeMode: 'dark' | 'light';
  action: ModerationActionRecord;
  existingAppeal?: ModerationAppeal;
  isSubmitting: boolean;
  errorMessage: string | null;
  confirmationMessage: string | null;
  onSubmitAppeal: (explanation: string) => void;
  onClose: () => void;
}

export const AppealStatusPill: React.FC<{ status: ModerationAppeal['status'] }> = ({ status }) => {
  const styles =
    status === 'pending'
      ? 'bg-amber-500/15 text-amber-400 border-amber-500/30'
      : status === 'approved'
      ? 'bg-emerald-500/15 text-emerald-400 border-emerald-500/30'
      : 'bg-rose-500/15 text-rose-400 border-rose-500/30';
  const label =
    status === 'pending' ? 'Pending Review' : status === 'approved' ? 'Approved' : 'Rejected';
  return (
    <span className={`text-[9px] px-2 py-0.5 rounded-md font-bold border ${styles}`}>{label}</span>
  );
};

export const DurationPill: React.FC<{ isPermanent: boolean }> = ({ isPermanent }) => (
  <span
    className={`text-[9px] px-2 py-0.5 rounded-md font-bold ${
      isPermanent ? 'bg-rose-500/15 text-rose-400' : 'bg-amber-500/15 text-amber-400'
    }`}
  >
    {isPermanent ? 'Permanent' : 'Temporary'}
  </span>
);

export const ModerationAppealModal: React.FC<ModerationAppealModalProps> = ({
  themeMode,
  action,
  existingAppeal,
  isSubmitting,
  errorMessage,
  confirmationMessage,
  onSubmitAppeal,
  onClose
}) => {
  const [explanation, setExplanation] = useState('');
  const hasPending = existingAppeal?.status === 'pending';
  const isPermanent = action.isPermanent || !action.expiryDateMs;
  const inlineError = explanation.length > 0 ? validateAppealExplanation(explanation) : null;
  const canSubmit =
    !hasPending &&
    action.appealEligible &&
    !isSubmitting &&
    validateAppealExplanation(explanation) === null;

  return (
    <div className="absolute inset-0 bg-black/75 backdrop-blur-xs z-50 flex items-end justify-center p-2">
      <div
        className={`w-full rounded-3xl p-4 border shadow-2xl max-h-[90%] flex flex-col ${
          themeMode === 'light'
            ? 'bg-white border-slate-200 text-slate-900'
            : 'bg-[#151528] border-[#2A2A44] text-white'
        }`}
      >
        {/* Header */}
        <div className="flex items-start justify-between mb-3 shrink-0">
          <div className="flex items-center space-x-2.5">
            <div className="w-9 h-9 rounded-xl bg-rose-500/15 text-rose-400 flex items-center justify-center shrink-0">
              <Gavel className="w-4 h-4" />
            </div>
            <div>
              <h4 className="text-sm font-bold leading-tight">
                {hasPending ? 'Appeal Status' : 'Moderation Appeal'}
              </h4>
              <p className="text-[10px] text-slate-400">Issued by {action.issuedBy}</p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="w-7 h-7 rounded-full flex items-center justify-center hover:bg-white/10 text-slate-400 transition"
            aria-label="Close"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="flex-1 overflow-y-auto custom-scrollbar space-y-3 pr-0.5">
          {/* Action Summary */}
          <div
            className={`rounded-2xl p-3 border space-y-1.5 ${
              themeMode === 'light'
                ? 'bg-slate-50 border-slate-200'
                : 'bg-[#1A1A30] border-[#282842]'
            }`}
          >
            <div className="flex items-center justify-between gap-2">
              <span className="text-xs font-bold">{action.actionType}</span>
              <DurationPill isPermanent={isPermanent} />
            </div>
            {action.affectedFeature && (
              <div className="text-[10px] text-slate-400">Scope: {action.affectedFeature}</div>
            )}
            {action.reason && (
              <div className="text-[11px] leading-relaxed">Reason: {action.reason}</div>
            )}
            <div className="pt-1.5 border-t border-white/10 text-[10px] space-y-0.5 text-slate-400">
              <div>Start Date: {new Date(action.startDateMs).toLocaleDateString()}</div>
              <div className={isPermanent ? 'text-rose-400 font-semibold' : ''}>
                {isPermanent
                  ? 'Expiry: No automatic expiry (permanent)'
                  : `Expiry Date: ${new Date(action.expiryDateMs!).toLocaleDateString()}`}
              </div>
            </div>
          </div>

          {/* Existing Appeal & Team Response */}
          {existingAppeal && (
            <div
              className={`rounded-2xl p-3 border space-y-1.5 ${
                themeMode === 'light'
                  ? 'bg-slate-50 border-slate-200'
                  : 'bg-[#18182E] border-[#2B2B48]'
              }`}
            >
              <div className="flex items-center justify-between">
                <AppealStatusPill status={existingAppeal.status} />
                <span className="text-[10px] text-slate-400">
                  {new Date(existingAppeal.submittedAtMs).toLocaleDateString()}
                </span>
              </div>
              <div className="text-[10px] font-bold text-slate-400 pt-0.5">Your Appeal</div>
              <p className="text-[11px] leading-relaxed">{existingAppeal.explanation}</p>
              {existingAppeal.teamResponse && (
                <div className="pt-2 mt-1 border-t border-white/10 space-y-1">
                  <div className="text-[10px] font-bold text-rose-400">
                    Wachy Team Response
                    {existingAppeal.respondedAtMs
                      ? ` • ${new Date(existingAppeal.respondedAtMs).toLocaleDateString()}`
                      : ''}
                  </div>
                  <p className="text-[11px] leading-relaxed">{existingAppeal.teamResponse}</p>
                </div>
              )}
            </div>
          )}

          {/* Confirmation */}
          {confirmationMessage && (
            <div className="rounded-xl p-2.5 border border-emerald-500/35 bg-emerald-500/12 flex items-start space-x-2 text-[11px]">
              <CheckCircle2 className="w-4 h-4 text-emerald-400 shrink-0 mt-0.5" />
              <span>{confirmationMessage}</span>
            </div>
          )}

          {/* Error */}
          {errorMessage && (
            <div className="rounded-xl p-2.5 border border-rose-500/35 bg-rose-500/12 flex items-start space-x-2 text-[11px] text-rose-400">
              <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
              <span>{errorMessage}</span>
            </div>
          )}

          {/* Appeal Form or Pending Lock */}
          {!action.appealEligible ? (
            <p className="text-[11px] text-slate-400">
              Appeals are not available for this moderation action.
            </p>
          ) : hasPending ? (
            <div className="rounded-xl p-3 bg-wachy-accent/10 border border-wachy-accent/25 flex items-start space-x-2 text-[11px]">
              <Hourglass className="w-4 h-4 text-wachy-accent-active shrink-0 mt-0.5" />
              <span>
                An active appeal is already pending review. Duplicate submissions are disabled until
                the Wachy Team responds.
              </span>
            </div>
          ) : (
            <div className="space-y-2">
              <label className="text-[11px] font-bold block">
                {existingAppeal?.status === 'rejected'
                  ? 'Submit a New Appeal'
                  : 'Explain Your Appeal'}
              </label>
              <textarea
                rows={4}
                value={explanation}
                maxLength={APPEAL_MAX_LENGTH}
                onChange={(e) => setExplanation(e.target.value)}
                placeholder={`Share at least ${APPEAL_MIN_LENGTH} characters of context for the Wachy Team...`}
                className={`w-full rounded-xl p-2.5 border text-xs resize-none focus:outline-none focus:ring-2 focus:ring-wachy-accent-active/50 ${
                  themeMode === 'light'
                    ? 'bg-white border-slate-300 text-slate-900 placeholder:text-slate-400'
                    : 'bg-[#10101E] border-[#2A2A44] text-white placeholder:text-slate-500'
                }`}
              />
              <div className="flex items-center justify-between text-[10px]">
                <span className={inlineError ? 'text-rose-400' : 'text-slate-400'}>
                  {inlineError || 'Reviewed strictly by the Wachy Team.'}
                </span>
                <span className="text-slate-400">
                  {explanation.length}/{APPEAL_MAX_LENGTH}
                </span>
              </div>
              <button
                type="button"
                disabled={!canSubmit}
                onClick={() => onSubmitAppeal(explanation)}
                className={`w-full h-10 rounded-xl text-xs font-bold flex items-center justify-center space-x-2 transition ${
                  canSubmit
                    ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent active:scale-95'
                    : 'bg-white/10 text-slate-500 cursor-not-allowed'
                }`}
              >
                {isSubmitting ? (
                  <>
                    <RefreshCw className="w-3.5 h-3.5 animate-spin" />
                    <span>Submitting...</span>
                  </>
                ) : (
                  <span>Submit Appeal</span>
                )}
              </button>
            </div>
          )}

          {/* Server-authoritative note */}
          <div className="flex items-start space-x-1.5 text-[10px] text-slate-400 leading-relaxed pt-1">
            <Info className="w-3.5 h-3.5 shrink-0 mt-0.5" />
            <span>
              Preview mode: Supabase backend is not connected yet. Appeals are saved locally and are
              never auto-approved; restriction changes are strictly server-authoritative.
            </span>
          </div>
        </div>
      </div>
    </div>
  );
};
