import type { WorkflowDetail } from '../types';

interface Props {
  detail: WorkflowDetail | null;
}

export default function EmailPreview({ detail }: Props) {
  if (!detail || !detail.emailBodyText) {
    return (
      <div className="bg-white rounded-lg border border-gray-200 p-6 shadow-sm">
        <h2 className="text-lg font-bold text-gray-800 mb-2">Network VCN Email</h2>
        <p className="text-sm text-gray-400">Trigger a payment to see the Mastercard VCN email</p>
      </div>
    );
  }

  return (
    <div className="bg-white rounded-lg border border-gray-200 p-6 shadow-sm">
      <h2 className="text-lg font-bold text-gray-800 mb-3">Network VCN Email</h2>

      {/* Email header */}
      <div className="bg-gray-50 rounded-lg p-3 mb-3 space-y-1">
        <div className="flex gap-2 text-sm">
          <span className="font-medium text-gray-500 w-16">From:</span>
          <span className="text-gray-800">{detail.emailFrom}</span>
        </div>
        <div className="flex gap-2 text-sm">
          <span className="font-medium text-gray-500 w-16">Subject:</span>
          <span className="text-gray-800 font-medium">{detail.emailSubject}</span>
        </div>
        <div className="flex gap-2 text-sm">
          <span className="font-medium text-gray-500 w-16">Date:</span>
          <span className="text-gray-600">
            {detail.emailReceivedAt
              ? new Date(detail.emailReceivedAt).toLocaleString()
              : '---'}
          </span>
        </div>
      </div>

      {/* Email body (plain text) */}
      <div className="bg-gray-900 rounded-lg p-4 overflow-x-auto">
        <pre className="text-xs text-green-400 font-mono whitespace-pre-wrap leading-relaxed">
          {detail.emailBodyText}
        </pre>
      </div>
    </div>
  );
}
