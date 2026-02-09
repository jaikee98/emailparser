import { useQuery } from '@tanstack/react-query';
import { getReceivables, getCreditLines } from '../services/api';

export default function ReceivablesPanel() {
  const { data: receivables = [] } = useQuery({
    queryKey: ['receivables'],
    queryFn: getReceivables,
    refetchInterval: 2000,
  });

  const { data: creditLines = [] } = useQuery({
    queryKey: ['creditLines'],
    queryFn: getCreditLines,
    refetchInterval: 2000,
  });

  return (
    <div className="bg-white rounded-lg border border-gray-200 p-6 shadow-sm">
      <h2 className="text-lg font-bold text-gray-800 mb-4">System of Record</h2>

      {/* Credit Lines */}
      {creditLines.length > 0 && (
        <div className="mb-4">
          <h3 className="text-sm font-semibold text-gray-600 mb-2">Credit Lines</h3>
          {creditLines.map((cl) => (
            <div key={cl.id} className="flex items-center justify-between p-3 bg-gray-50 rounded-lg mb-1">
              <span className="text-sm font-medium text-gray-700">{cl.customerName}</span>
              <div className="text-right">
                <p className="text-sm font-semibold text-gray-800">
                  ${cl.availableCredit?.toLocaleString() ?? 0}
                  <span className="text-gray-400 font-normal"> / ${cl.totalCredit?.toLocaleString() ?? 0}</span>
                </p>
                <div className="w-32 h-1.5 bg-gray-200 rounded-full mt-1">
                  <div
                    className="h-1.5 bg-indigo-500 rounded-full transition-all duration-500"
                    style={{
                      width: `${cl.totalCredit ? (cl.availableCredit / cl.totalCredit) * 100 : 0}%`,
                    }}
                  />
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Receivables */}
      <h3 className="text-sm font-semibold text-gray-600 mb-2">Open Receivables</h3>
      {receivables.length === 0 ? (
        <p className="text-sm text-gray-400">No receivables.</p>
      ) : (
        <div className="space-y-1">
          {receivables.map((r) => (
            <div
              key={r.id}
              className={`flex items-center justify-between p-3 rounded-lg ${
                r.status === 'CLOSED' ? 'bg-green-50' : 'bg-gray-50'
              }`}
            >
              <div>
                <p className="text-sm font-medium text-gray-700">{r.invoiceId}</p>
                <p className="text-xs text-gray-500">
                  {r.customerName} &rarr; {r.supplierName}
                </p>
              </div>
              <div className="text-right">
                <p className="text-sm font-semibold text-gray-700">${r.amountDue?.toLocaleString()}</p>
                <span
                  className={`text-xs font-medium px-2 py-0.5 rounded-full ${
                    r.status === 'CLOSED'
                      ? 'bg-green-100 text-green-700'
                      : 'bg-yellow-100 text-yellow-700'
                  }`}
                >
                  {r.status}
                </span>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
