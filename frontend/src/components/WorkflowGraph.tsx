import { useMemo } from 'react';
import { WORKFLOW_STAGES } from '../types';
import type { WorkflowStatus, WorkflowStage } from '../types';

interface Props {
  events: WorkflowStatus[];
  activeTransactionId: string | null;
}

export default function WorkflowGraph({ events, activeTransactionId }: Props) {
  const completedStages = useMemo(() => {
    if (!activeTransactionId) return new Set<WorkflowStage>();
    const txnEvents = events.filter((e) => e.transactionId === activeTransactionId);
    return new Set(txnEvents.map((e) => e.stage));
  }, [events, activeTransactionId]);

  const stageMessages = useMemo(() => {
    if (!activeTransactionId) return new Map<WorkflowStage, string>();
    const map = new Map<WorkflowStage, string>();
    events
      .filter((e) => e.transactionId === activeTransactionId)
      .forEach((e) => map.set(e.stage, e.message));
    return map;
  }, [events, activeTransactionId]);

  const getStageState = (stageKey: WorkflowStage): 'completed' | 'processing' | 'pending' => {
    if (completedStages.has(stageKey)) return 'completed';
    const stageIndex = WORKFLOW_STAGES.findIndex((s) => s.key === stageKey);
    const prevStage = stageIndex > 0 ? WORKFLOW_STAGES[stageIndex - 1].key : null;
    if (prevStage && completedStages.has(prevStage) && !completedStages.has(stageKey)) {
      return 'processing';
    }
    return 'pending';
  };

  return (
    <div className="bg-white rounded-lg border border-gray-200 p-6 shadow-sm">
      <h2 className="text-lg font-bold text-gray-800 mb-2">Pipeline Workflow</h2>
      {activeTransactionId ? (
        <p className="text-xs text-gray-500 mb-4 font-mono">{activeTransactionId}</p>
      ) : (
        <p className="text-sm text-gray-400 mb-4">Trigger a payment to see the workflow</p>
      )}

      <div className="flex flex-col gap-1">
        {WORKFLOW_STAGES.map((stage, idx) => {
          const state = activeTransactionId ? getStageState(stage.key) : 'pending';
          const message = stageMessages.get(stage.key);

          return (
            <div key={stage.key}>
              <div className="flex items-center gap-3">
                {/* Status indicator */}
                <div
                  className={`w-10 h-10 rounded-full flex items-center justify-center text-lg shrink-0 transition-all duration-500 ${
                    state === 'completed'
                      ? 'bg-green-100 ring-2 ring-green-500'
                      : state === 'processing'
                        ? 'bg-yellow-100 ring-2 ring-yellow-400 animate-pulse'
                        : 'bg-gray-100 ring-1 ring-gray-300'
                  }`}
                >
                  {stage.icon}
                </div>

                {/* Label & message */}
                <div className="flex-1 min-w-0">
                  <p
                    className={`text-sm font-semibold ${
                      state === 'completed'
                        ? 'text-green-700'
                        : state === 'processing'
                          ? 'text-yellow-700'
                          : 'text-gray-400'
                    }`}
                  >
                    {stage.label}
                  </p>
                  {message && (
                    <p className="text-xs text-gray-500 truncate">{message}</p>
                  )}
                </div>

                {/* Status badge */}
                <span
                  className={`text-xs font-medium px-2 py-0.5 rounded-full ${
                    state === 'completed'
                      ? 'bg-green-100 text-green-700'
                      : state === 'processing'
                        ? 'bg-yellow-100 text-yellow-700'
                        : 'bg-gray-100 text-gray-400'
                  }`}
                >
                  {state === 'completed' ? 'Done' : state === 'processing' ? 'Running' : 'Pending'}
                </span>
              </div>

              {/* Connector line */}
              {idx < WORKFLOW_STAGES.length - 1 && (
                <div className="ml-5 h-4 border-l-2 border-dashed border-gray-200" />
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
}
