export interface SimulatePaymentRequest {
  customerName: string;
  supplierName: string;
  amount: number;
  issuerName: string;
}

export interface SimulatePaymentResponse {
  transactionId: string;
  status: string;
}

export type WorkflowStage =
  | 'EMAIL_RECEIVED'
  | 'VCN_PARSED'
  | 'VCN_DECRYPTED'
  | 'AUTH_COMPLETED'
  | 'FAILED';

export interface WorkflowStatus {
  transactionId: string;
  stage: WorkflowStage;
  message: string;
  timestamp: string;
}

export interface Transaction {
  id: number;
  transactionId: string;
  maskedCardNumber: string;
  amount: number;
  supplier: string;
  issuer: string;
  status: string;
  createdAt: string;
  updatedAt: string;
}

export interface WorkflowDetail {
  transactionId: string;
  // Email
  emailFrom: string | null;
  emailSubject: string | null;
  emailBodyText: string | null;
  emailBodyHtml: string | null;
  emailReceivedAt: string | null;
  // Parsed
  parsedTransactionRef: string | null;
  parsedEncryptedCardNumber: string | null;
  parsedEncryptedExpiry: string | null;
  parsedEncryptedCvc: string | null;
  parsedSupplier: string | null;
  parsedAmount: string | null;
  // Decrypted (masked)
  decryptedCardNumber: string | null;
  decryptedCardNumberFull: string | null;
  decryptedExpiry: string | null;
  decryptedCvc: string | null;
  decryptedCvcFull: string | null;
  amountValid: boolean;
  supplierValid: boolean;
  notExpired: boolean;
  validationResult: string | null;
  // Auth
  authenticated: boolean | null;
}

export const WORKFLOW_STAGES: { key: WorkflowStage; label: string; icon: string }[] = [
  { key: 'EMAIL_RECEIVED', label: 'Email Received', icon: '📧' },
  { key: 'VCN_PARSED', label: 'VCN Extracted', icon: '🔍' },
  { key: 'VCN_DECRYPTED', label: 'Decrypted & Validated', icon: '🔓' },
  { key: 'AUTH_COMPLETED', label: 'Authorized', icon: '✅' },
];
