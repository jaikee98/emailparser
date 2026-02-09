import axios from 'axios';
import type {
  SimulatePaymentRequest,
  SimulatePaymentResponse,
  Transaction,
  WorkflowDetail,
} from '../types';

const api = axios.create({
  baseURL: '/api',
  headers: { 'Content-Type': 'application/json' },
});

export async function simulatePayment(request: SimulatePaymentRequest): Promise<SimulatePaymentResponse> {
  const { data } = await api.post<SimulatePaymentResponse>('/payments/simulate', request);
  return data;
}

export async function getTransactions(): Promise<Transaction[]> {
  const { data } = await api.get<Transaction[]>('/transactions');
  return data;
}

export async function getWorkflowDetail(transactionId: string): Promise<WorkflowDetail> {
  const { data } = await api.get<WorkflowDetail>(`/workflow/${transactionId}`);
  return data;
}
