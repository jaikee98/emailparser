import { useQuery } from '@tanstack/react-query';
import { getTransactions } from '../services/api';

export default function TransactionLog() {
  const { data: transactions = [], isLoading } = useQuery({
    queryKey: ['transactions'],
    queryFn: getTransactions,
    refetchInterval: 2000,
  });

  return (
    <div className="bg-white rounded-lg border border-gray-200 p-6 shadow-sm">
      <h2 className="text-lg font-bold text-gray-800 mb-4">Transaction Log</h2>

      {isLoading ? (
        <p className="text-sm text-gray-400">Loading...</p>
      ) : transactions.length === 0 ? (
        <p className="text-sm text-gray-400">No transactions yet. Trigger a payment to get started.</p>
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-gray-200">
                <th className="text-left py-2 px-3 text-gray-600 font-medium">Transaction ID</th>
                <th className="text-left py-2 px-3 text-gray-600 font-medium">VCN</th>
                <th className="text-left py-2 px-3 text-gray-600 font-medium">Supplier</th>
                <th className="text-right py-2 px-3 text-gray-600 font-medium">Amount</th>
                <th className="text-left py-2 px-3 text-gray-600 font-medium">Status</th>
                <th className="text-left py-2 px-3 text-gray-600 font-medium">Time</th>
              </tr>
            </thead>
            <tbody>
              {transactions.map((txn) => (
                <tr key={txn.id} className="border-b border-gray-100 hover:bg-gray-50">
                  <td className="py-2 px-3 font-mono text-xs text-indigo-600">{txn.transactionId}</td>
                  <td className="py-2 px-3 font-mono text-xs text-gray-500">{txn.maskedCardNumber || '---'}</td>
                  <td className="py-2 px-3 text-gray-700">{txn.supplier}</td>
                  <td className="py-2 px-3 text-right text-gray-700">
                    ${txn.amount?.toLocaleString() ?? '---'}
                  </td>
                  <td className="py-2 px-3">
                    <span
                      className={`text-xs font-medium px-2 py-0.5 rounded-full ${
                        txn.status === 'RECONCILED'
                          ? 'bg-green-100 text-green-700'
                          : txn.status === 'AUTHORIZED'
                            ? 'bg-blue-100 text-blue-700'
                            : 'bg-red-100 text-red-700'
                      }`}
                    >
                      {txn.status}
                    </span>
                  </td>
                  <td className="py-2 px-3 text-xs text-gray-400">
                    {txn.createdAt ? new Date(txn.createdAt).toLocaleTimeString() : '---'}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
