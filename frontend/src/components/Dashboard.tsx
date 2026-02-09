import { useState, useEffect } from 'react';
import { useWorkflowSocket } from '../hooks/useWorkflowSocket';
import { getWorkflowDetail } from '../services/api';
import type { WorkflowDetail } from '../types';
import EntityCards from './EntityCards';
import PaymentTrigger from './PaymentTrigger';
import WorkflowGraph from './WorkflowGraph';
import TransactionLog from './TransactionLog';
import EmailPreview from './EmailPreview';
import VcnDetailPanel from './VcnDetailPanel';

export default function Dashboard() {
  const { connected, events, clearEvents } = useWorkflowSocket();
  const [activeTransactionId, setActiveTransactionId] = useState<string | null>(null);
  const [workflowDetail, setWorkflowDetail] = useState<WorkflowDetail | null>(null);

  const handlePrePayment = () => {
    clearEvents();
    setActiveTransactionId(null);
    setWorkflowDetail(null);
  };

  const handlePaymentTriggered = (transactionId: string) => {
    setActiveTransactionId(transactionId);
  };

  // Fetch workflow details after payment completes (poll briefly)
  useEffect(() => {
    if (!activeTransactionId) return;

    const fetchDetail = () => {
      getWorkflowDetail(activeTransactionId)
        .then(setWorkflowDetail)
        .catch(() => {});
    };

    // Fetch immediately and then poll a few times
    fetchDetail();
    const interval = setInterval(fetchDetail, 1000);
    const timeout = setTimeout(() => clearInterval(interval), 10000);

    return () => {
      clearInterval(interval);
      clearTimeout(timeout);
    };
  }, [activeTransactionId]);

  return (
    <div className="min-h-screen bg-gray-50">
      {/* Header */}
      <header className="bg-white border-b border-gray-200 shadow-sm">
        <div className="max-w-7xl mx-auto px-4 py-4 flex items-center justify-between">
          <div>
            <h1 className="text-xl font-bold text-gray-900">VCN Email Parser</h1>
            <p className="text-sm text-gray-500">
              Automated B2B Virtual Card Payment Processing
            </p>
          </div>
          <div className="flex items-center gap-2">
            <span
              className={`w-2 h-2 rounded-full ${connected ? 'bg-green-500' : 'bg-red-500'}`}
            />
            <span className="text-xs text-gray-500">
              {connected ? 'WebSocket Connected' : 'Disconnected'}
            </span>
          </div>
        </div>
      </header>

      <main className="max-w-7xl mx-auto px-4 py-6 space-y-6">
        {/* Entity overview */}
        <section>
          <h2 className="text-sm font-semibold text-gray-500 uppercase tracking-wide mb-3">
            B2B Ecosystem
          </h2>
          <EntityCards />
        </section>

        {/* Row 1: Trigger + Workflow + VCN Details */}
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <div className="space-y-6">
            <PaymentTrigger onPrePayment={handlePrePayment} onPaymentTriggered={handlePaymentTriggered} />
            <WorkflowGraph events={events} activeTransactionId={activeTransactionId} />
          </div>

          {/* Email Preview */}
          <div>
            <EmailPreview detail={workflowDetail} />
          </div>

          {/* VCN Processing Details */}
          <div>
            <VcnDetailPanel detail={workflowDetail} />
          </div>
        </div>

        {/* Transaction Log */}
        <TransactionLog />
      </main>
    </div>
  );
}
