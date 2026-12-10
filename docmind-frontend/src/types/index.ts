
export type UserRole = 'USER' | 'ADMIN';

export interface User {
  id?: number;
  username: string;
  email?: string;
  role?: UserRole | string;
}

export interface AuthResult {
  token: string;
  user: User;
  username: string;
}

// Document ID is a UUID string (matches backend UUID type)
export interface Document {
  id: string;
  filename?: string;
  fileName?: string;
  contentType?: string;
  fileType?: string;
  fileSize?: number;
  size?: number;
  status?: string;
  createdAt?: string;
  updatedAt?: string;
  [key: string]: unknown;
}

export type MessageRole = 'user' | 'assistant';

export interface Citation {
  fileName?: string;
  chunkIndex?: number;
  pageNumber?: number;
  [key: string]: unknown;
}

export interface StructuredAnswer {
  answer: string;
  confidence: number;
  keyPoints: string[];
  sourceFiles: string[];
}

export interface ChatMessage {
  id: string | number;
  role: MessageRole;
  content: string;
  citations?: Citation[];
  structuredAnswer?: StructuredAnswer;
  createdAt?: string;
  pending?: boolean;
  error?: boolean;
  responseTimeMs?: number;
  evalMetadata?: Record<string, unknown>;
}

export interface Conversation {
  id: string;
  title?: string;
  createdAt?: string;
  updatedAt?: string;
  activeDocumentId?: string | null;
  compactedSummary?: string | null;
  compactedUpToMessageId?: number | null;
}

export interface StoredChatMessage {
  id: number;
  messageType: string;
  content: string;
  createdAt: string;
  citations?: Citation[];
}

export interface CompactConversationResponse {
  conversationId: string;
  summary: string;
  compactedUpToMessageId?: number | null;
  summarizedMessageCount: number;
}

export interface ShareConversationResponse {
  shareToken: string;
  sharePath: string;
  createdAt?: string;
  expiresAt?: string | null;
  active: boolean;
}

export interface SharedChatView {
  shareToken: string;
  title?: string;
  activeDocumentId?: string | null;
  compactedSummary?: string | null;
  createdAt?: string;
  messages: StoredChatMessage[];
}

// documentId is a UUID string (matches backend UUID type)
export interface ChatRequest {
  question: string;
  documentId: string | null;
  topK?: number;
  minSimilarity?: number;
  conversationId: string | null;
}

export interface ChatResponse {
  answer: string;
  conversationId?: string;
  citations?: Citation[];
  responseTimeMs?: number;
  evalMetadata?: Record<string, unknown>;
}

export interface StreamMetadata {
  conversationId: string | null;
  requestId?: string | null;
}

// documentId is a UUID string (matches backend UUID type)
export interface SearchRequest {
  query: string;
  documentId?: string | null;
  topK?: number;
  similaritySearch?: number;
}

export interface SearchMatch {
  documentId: string; // UUID from backend
  fileName?: string;
  chunkIndex?: number;
  pageNumber?: number;
  snippet?: string;
  score?: number;
  [key: string]: unknown;
}

export interface SearchResponse {
  matches: SearchMatch[];
}

export interface AdminStatus {
  totalUsers: number;
  totalAdmins: number;
  regularUsers: number;
}

export interface StructuredAudit {
  summary: string;
  riskLevel: 'LOW' | 'MEDIUM' | 'HIGH' | string;
  keyFindings: string[];
  recommendedActions: string[];
}

export interface DocumentAuditRequest {
  documentId: string;
  focus: string;
}

export interface HitlWorkflowRequest {
  documentId: string;
  actionType: string;
  focus: string;
}

export interface HitlDecisionRequest {
  approved: boolean;
  comment?: string;
}

export interface HitlWorkflowStatus {
  threadId: string;
  documentId: string;
  actionType: string;
  proposedSummary: string;
  riskLevel: 'LOW' | 'MEDIUM' | 'HIGH' | string;
  status: string;
  nextNode: string;
  reviewerComment?: string | null;
  updatedAt?: string;
}

export interface ApiErrorResponse {
  success?: boolean;
  message?: string;
  detail?: string;
}
