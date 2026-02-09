import { useState } from 'react';
import type { WorkflowDetail } from '../types';

interface Props {
  detail: WorkflowDetail | null;
}

export default function VcnDetailPanel({ detail }: Props) {
  const [showCardNumber, setShowCardNumber] = useState(false);
  const [showCvc, setShowCvc] = useState(false);

  if (!detail) {
    return (
      <div className="bg-white rounded-lg border border-gray-200 p-6 shadow-sm">
        <h2 className="text-lg font-bold text-gray-800 mb-2">VCN Processing Details</h2>
        <p className="text-sm text-gray-400">Trigger a payment to see VCN details</p>
      </div>
    );
  }

  return (
    <div className="bg-white rounded-lg border border-gray-200 p-6 shadow-sm space-y-4">
      <h2 className="text-lg font-bold text-gray-800">VCN Processing Details</h2>

      {/* Parsed (Encrypted) Data */}
      {detail.parsedEncryptedCardNumber && (
        <div>
          <h3 className="text-sm font-semibold text-orange-600 mb-2">
            Extracted (Encrypted)
          </h3>
          <div className="bg-orange-50 border border-orange-200 rounded-lg p-3 space-y-2">
            <Field label="Transaction Ref" value={detail.parsedTransactionRef} />
            <Field label="Card Number" value={detail.parsedEncryptedCardNumber} mono truncate />
            <Field label="Expiry" value={detail.parsedEncryptedExpiry} mono />
            <Field label="CVC" value={detail.parsedEncryptedCvc} mono />
            <Field label="Supplier" value={detail.parsedSupplier} />
            <Field label="Amount" value={detail.parsedAmount ? `$${Number(detail.parsedAmount).toLocaleString()}` : null} />
          </div>
        </div>
      )}

      {/* Decrypted & Validated Data */}
      {detail.decryptedCardNumber && (
        <div>
          <h3 className="text-sm font-semibold text-green-600 mb-2">
            Decrypted & Validated
          </h3>
          <div className="bg-green-50 border border-green-200 rounded-lg p-3 space-y-2">
            <RevealField
              label="Card Number"
              masked={detail.decryptedCardNumber}
              full={detail.decryptedCardNumberFull}
              revealed={showCardNumber}
              onToggle={() => setShowCardNumber((v) => !v)}
            />
            <Field label="Expiry" value={detail.decryptedExpiry} />
            <RevealField
              label="CVC"
              masked={detail.decryptedCvc}
              full={detail.decryptedCvcFull}
              revealed={showCvc}
              onToggle={() => setShowCvc((v) => !v)}
            />

            <div className="border-t border-green-200 pt-2 mt-2 space-y-1">
              <ValidationRow label="Amount Valid" passed={detail.amountValid} />
              <ValidationRow label="Supplier Valid" passed={detail.supplierValid} />
              <ValidationRow label="Not Expired" passed={detail.notExpired} />
            </div>

            <div className="flex items-center gap-2 pt-1">
              <span className="text-xs font-medium text-gray-600">Result:</span>
              <span
                className={`text-xs font-bold px-2 py-0.5 rounded-full ${
                  detail.validationResult === 'VALID'
                    ? 'bg-green-100 text-green-700'
                    : 'bg-red-100 text-red-700'
                }`}
              >
                {detail.validationResult}
              </span>
            </div>
          </div>
        </div>
      )}

      {/* Auth */}
      {detail.authenticated !== null && (
        <div>
          <h3 className="text-sm font-semibold text-blue-600 mb-2">
            Authentication
          </h3>
          <div className={`rounded-lg p-3 border ${detail.authenticated ? 'bg-blue-50 border-blue-200' : 'bg-red-50 border-red-200'}`}>
            <div className="flex items-center gap-2">
              <span className={`text-lg ${detail.authenticated ? '' : ''}`}>
                {detail.authenticated ? '\u2705' : '\u274C'}
              </span>
              <span className="text-sm font-medium">
                {detail.authenticated ? 'Credential verification passed' : 'Authentication failed'}
              </span>
            </div>
          </div>
        </div>
      )}

    </div>
  );
}

function Field({ label, value, mono, truncate }: {
  label: string;
  value: string | null | undefined;
  mono?: boolean;
  truncate?: boolean;
}) {
  return (
    <div className="flex gap-2 text-sm">
      <span className="font-medium text-gray-500 w-28 shrink-0">{label}:</span>
      <span
        className={`text-gray-800 ${mono ? 'font-mono text-xs' : ''} ${truncate ? 'truncate' : 'break-all'}`}
      >
        {value || '---'}
      </span>
    </div>
  );
}

function RevealField({ label, masked, full, revealed, onToggle }: {
  label: string;
  masked: string | null | undefined;
  full: string | null | undefined;
  revealed: boolean;
  onToggle: () => void;
}) {
  const displayValue = revealed && full ? full : masked;
  return (
    <div className="flex gap-2 text-sm items-center">
      <span className="font-medium text-gray-500 w-28 shrink-0">{label}:</span>
      <span className="text-gray-800 font-mono text-xs">
        {displayValue || '---'}
      </span>
      {full && (
        <button
          onClick={onToggle}
          className="ml-1 text-gray-400 hover:text-green-600 transition-colors"
          title={revealed ? 'Hide' : 'Reveal'}
        >
          {revealed ? (
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 20 20" fill="currentColor" className="w-4 h-4">
              <path fillRule="evenodd" d="M3.28 2.22a.75.75 0 00-1.06 1.06l14.5 14.5a.75.75 0 101.06-1.06l-1.745-1.745a10.029 10.029 0 003.3-4.38 1.651 1.651 0 000-1.185A10.004 10.004 0 009.999 3a9.956 9.956 0 00-4.744 1.194L3.28 2.22zM7.752 6.69l1.092 1.092a2.5 2.5 0 013.374 3.373l1.092 1.092a4 4 0 00-5.558-5.558z" clipRule="evenodd" />
              <path d="M10.748 13.93l2.523 2.523A9.987 9.987 0 0110 17c-4.478 0-8.268-2.943-9.543-7a9.97 9.97 0 012.04-3.73l1.838 1.837A4 4 0 0010.748 13.93z" />
            </svg>
          ) : (
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 20 20" fill="currentColor" className="w-4 h-4">
              <path d="M10 12.5a2.5 2.5 0 100-5 2.5 2.5 0 000 5z" />
              <path fillRule="evenodd" d="M.664 10.59a1.651 1.651 0 010-1.186A10.004 10.004 0 0110 3c4.257 0 7.893 2.66 9.336 6.41.147.381.146.804 0 1.186A10.004 10.004 0 0110 17c-4.257 0-7.893-2.66-9.336-6.41zM14 10a4 4 0 11-8 0 4 4 0 018 0z" clipRule="evenodd" />
            </svg>
          )}
        </button>
      )}
    </div>
  );
}

function ValidationRow({ label, passed }: { label: string; passed: boolean }) {
  return (
    <div className="flex items-center gap-2 text-sm">
      <span className={`w-4 h-4 rounded-full flex items-center justify-center text-xs ${
        passed ? 'bg-green-200 text-green-700' : 'bg-red-200 text-red-700'
      }`}>
        {passed ? '\u2713' : '\u2717'}
      </span>
      <span className="text-gray-700">{label}</span>
    </div>
  );
}
