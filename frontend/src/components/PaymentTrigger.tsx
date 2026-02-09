import { useState } from 'react';
import { simulatePayment } from '../services/api';
import type { SimulatePaymentRequest } from '../types';

interface Props {
  onPrePayment: () => void;
  onPaymentTriggered: (transactionId: string) => void;
}

const PRESETS = [
  { customerName: 'TravelMania Inc.', supplierName: 'ABZ Airways', amount: 5000, issuerName: 'ABC Credit Union' },
  { customerName: 'TravelMania Inc.', supplierName: 'XYZ Hotels', amount: 2500, issuerName: 'ABC Credit Union' },
];

export default function PaymentTrigger({ onPrePayment, onPaymentTriggered }: Props) {
  const [loading, setLoading] = useState(false);
  const [selectedPreset, setSelectedPreset] = useState(0);
  const [lastTxnId, setLastTxnId] = useState<string | null>(null);

  const handleSimulate = async () => {
    setLoading(true);
    onPrePayment();
    try {
      const request: SimulatePaymentRequest = PRESETS[selectedPreset];
      const response = await simulatePayment(request);
      setLastTxnId(response.transactionId);
      onPaymentTriggered(response.transactionId);
    } catch (err) {
      console.error('Failed to simulate payment:', err);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="bg-white rounded-lg border border-gray-200 p-6 shadow-sm">
      <h2 className="text-lg font-bold text-gray-800 mb-4">Simulate B2B Payment</h2>

      <div className="space-y-3 mb-4">
        {PRESETS.map((preset, idx) => (
          <label
            key={idx}
            className={`flex items-center gap-3 p-3 rounded-lg border-2 cursor-pointer transition-colors ${
              selectedPreset === idx
                ? 'border-indigo-500 bg-indigo-50'
                : 'border-gray-200 hover:border-gray-300'
            }`}
          >
            <input
              type="radio"
              name="preset"
              checked={selectedPreset === idx}
              onChange={() => setSelectedPreset(idx)}
              className="text-indigo-600"
            />
            <div className="flex-1">
              <span className="font-medium text-sm text-gray-800">
                {preset.customerName} &rarr; {preset.supplierName}
              </span>
              <span className="ml-2 text-sm text-gray-500">
                ${preset.amount.toLocaleString()}
              </span>
            </div>
            <span className="text-xs text-gray-400">{preset.issuerName}</span>
          </label>
        ))}
      </div>

      <button
        onClick={handleSimulate}
        disabled={loading}
        className={`w-full py-3 px-4 rounded-lg font-semibold text-white transition-colors ${
          loading
            ? 'bg-gray-400 cursor-not-allowed'
            : 'bg-indigo-600 hover:bg-indigo-700 active:bg-indigo-800'
        }`}
      >
        {loading ? 'Processing...' : 'Trigger Payment'}
      </button>

      {lastTxnId && (
        <p className="mt-3 text-xs text-gray-500 text-center">
          Last Transaction: <span className="font-mono text-indigo-600">{lastTxnId}</span>
        </p>
      )}
    </div>
  );
}
