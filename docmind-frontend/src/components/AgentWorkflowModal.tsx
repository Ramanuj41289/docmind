import { useCallback, useEffect, useState } from 'react';
import {
  Bot,
  CheckCircle2,
  FileSearch,
  Play,
  RefreshCw,
  ShieldAlert,
  X,
  XCircle
} from 'lucide-react';

import { docmindApi, getApiErrorMessage } from '../api/docmindApi';
import type {
  Document as AppDocument,
  HitlWorkflowStatus,
  StructuredAudit
} from '../types';

type ToastType = 'success' | 'error' | 'info';
type AgentTab = 'audit' | 'hitl';

interface AgentWorkflowModalProps {
  isOpen: boolean;
  onClose: () => void;
  documents: AppDocument[];
  selectedDoc: AppDocument | null;
  showToast: (message: string, type?: ToastType) => void;
}

const ACTION_TYPES = [
  'PUBLISH_AUDIT_REPORT',
  'ESCALATE_COMPLIANCE_REVIEW',
  'ARCHIVE_DOCUMENT'
];

const riskBadgeClass = (riskLevel: string): string => {
  switch (String(riskLevel).toUpperCase()) {
    case 'HIGH':
      return 'bg-red-500/15 text-red-300 border-red-500/40';
    case 'MEDIUM':
      return 'bg-amber-500/15 text-amber-300 border-amber-500/40';
    default:
      return 'bg-emerald-500/15 text-emerald-300 border-emerald-500/40';
  }
};

export default function AgentWorkflowModal({
  isOpen,
  onClose,
  documents,
  selectedDoc,
  showToast
}: AgentWorkflowModalProps) {
  const [activeTab, setActiveTab] = useState<AgentTab>('audit');
  const [documentId, setDocumentId] = useState<string>(
    selectedDoc?.id || documents[0]?.id || ''
  );
  const [focus, setFocus] = useState<string>(
    'Summarize key leadership impact, technical strengths, and any gaps'
  );
  const [actionType, setActionType] = useState<string>(ACTION_TYPES[0]);

  const [auditLoading, setAuditLoading] = useState<boolean>(false);
  const [auditResult, setAuditResult] = useState<StructuredAudit | null>(null);

  const [pendingLoading, setPendingLoading] = useState<boolean>(false);
  const [startingWorkflow, setStartingWorkflow] = useState<boolean>(false);
  const [decidingThreadId, setDecidingThreadId] = useState<string | null>(null);
  const [pendingWorkflows, setPendingWorkflows] = useState<HitlWorkflowStatus[]>(
    []
  );
  const [lastCompleted, setLastCompleted] = useState<HitlWorkflowStatus | null>(
    null
  );
  const [commentsByThread, setCommentsByThread] = useState<
    Record<string, string>
  >({});

  useEffect(() => {
    if (selectedDoc?.id) {
      setDocumentId(selectedDoc.id);
    } else if (!documentId && documents[0]?.id) {
      setDocumentId(documents[0].id);
    }
  }, [selectedDoc, documents, documentId]);

  const loadPendingWorkflows = useCallback(async (): Promise<void> => {
    setPendingLoading(true);
    try {
      const list = await docmindApi.getPendingHitlWorkflows();
      setPendingWorkflows(Array.isArray(list) ? list : []);
    } catch (error) {
      showToast(getApiErrorMessage(error), 'error');
    } finally {
      setPendingLoading(false);
    }
  }, [showToast]);

  useEffect(() => {
    if (isOpen && activeTab === 'hitl') {
      void loadPendingWorkflows();
    }
  }, [isOpen, activeTab, loadPendingWorkflows]);

  if (!isOpen) return null;

  const handleRunAudit = async (): Promise<void> => {
    if (!documentId) {
      showToast('Please select a document first.', 'info');
      return;
    }
    if (!focus.trim()) {
      showToast('Please enter an audit focus.', 'info');
      return;
    }

    setAuditLoading(true);
    try {
      const result = await docmindApi.auditDocument({
        documentId,
        focus: focus.trim()
      });
      setAuditResult(result);
      showToast('LangChain4j audit completed.', 'success');
    } catch (error) {
      showToast(getApiErrorMessage(error), 'error');
    } finally {
      setAuditLoading(false);
    }
  };

  const handleStartWorkflow = async (): Promise<void> => {
    if (!documentId) {
      showToast('Please select a document first.', 'info');
      return;
    }
    if (!focus.trim()) {
      showToast('Please enter a workflow instruction.', 'info');
      return;
    }

    setStartingWorkflow(true);
    try {
      const started = await docmindApi.startHitlWorkflow({
        documentId,
        actionType,
        focus: focus.trim()
      });
      setPendingWorkflows((prev) => [started, ...prev]);
      setLastCompleted(null);
      showToast(
        `Workflow paused at ${started.nextNode} awaiting approval.`,
        'info'
      );
    } catch (error) {
      showToast(getApiErrorMessage(error), 'error');
    } finally {
      setStartingWorkflow(false);
    }
  };

  const handleDecision = async (
    threadId: string,
    approved: boolean
  ): Promise<void> => {
    setDecidingThreadId(threadId);
    try {
      const result = await docmindApi.decideHitlWorkflow(threadId, {
        approved,
        comment: commentsByThread[threadId]?.trim() || undefined
      });
      setPendingWorkflows((prev) =>
        prev.filter((item) => item.threadId !== threadId)
      );
      setLastCompleted(result);
      showToast(
        approved
          ? 'Workflow approved and executed.'
          : 'Workflow rejected and halted.',
        approved ? 'success' : 'info'
      );
    } catch (error) {
      showToast(getApiErrorMessage(error), 'error');
    } finally {
      setDecidingThreadId(null);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 backdrop-blur-sm p-4">
      <div className="w-full max-w-3xl max-h-[88vh] flex flex-col rounded-2xl border border-slate-700/80 bg-[#0d1426] text-slate-100 shadow-2xl overflow-hidden">
        {/* Header */}
        <div className="flex items-center justify-between px-5 py-4 border-b border-slate-800">
          <div className="flex items-center gap-2.5">
            <div className="w-9 h-9 rounded-xl bg-purple-600/20 border border-purple-500/40 flex items-center justify-center text-purple-300">
              <Bot className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-base font-semibold text-white">
                Agentic Audit &amp; HITL Workflows
              </h2>
              <p className="text-xs text-slate-400">
                LangChain4j AiServices • LangGraph4j Human-in-the-Loop
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={onClose}
            className="p-1.5 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition"
            aria-label="Close modal"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Tabs */}
        <div className="flex gap-2 px-5 pt-3 border-b border-slate-800/80 bg-[#0a1020]">
          <button
            type="button"
            onClick={() => setActiveTab('audit')}
            className={`flex items-center gap-1.5 px-3.5 py-2 text-xs font-medium border-b-2 transition ${
              activeTab === 'audit'
                ? 'border-purple-400 text-purple-300'
                : 'border-transparent text-slate-400 hover:text-slate-200'
            }`}
          >
            <FileSearch className="w-3.5 h-3.5" />
            LangChain4j Audit
          </button>

          <button
            type="button"
            onClick={() => setActiveTab('hitl')}
            className={`flex items-center gap-1.5 px-3.5 py-2 text-xs font-medium border-b-2 transition ${
              activeTab === 'hitl'
                ? 'border-blue-400 text-blue-300'
                : 'border-transparent text-slate-400 hover:text-slate-200'
            }`}
          >
            <ShieldAlert className="w-3.5 h-3.5" />
            LangGraph4j HITL Queue
            {pendingWorkflows.length > 0 && (
              <span className="ml-1 px-1.5 py-0.5 text-[10px] rounded-full bg-amber-500/20 text-amber-300 border border-amber-500/40">
                {pendingWorkflows.length}
              </span>
            )}
          </button>
        </div>

        {/* Body */}
        <div className="flex-1 overflow-y-auto p-5 space-y-4">
          {/* Shared Document + Focus Inputs */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="block text-[11px] font-medium text-slate-400 mb-1">
                Target Document
              </label>
              <select
                value={documentId}
                onChange={(e) => setDocumentId(e.target.value)}
                className="w-full rounded-lg border border-slate-700 bg-[#111a2e] px-3 py-2 text-xs text-slate-100 focus:border-blue-500 focus:outline-none"
              >
                {documents.length === 0 && (
                  <option value="">No indexed documents available</option>
                )}
                {documents.map((doc) => (
                  <option key={doc.id} value={doc.id}>
                    {doc.filename || doc.fileName || doc.id}
                  </option>
                ))}
              </select>
            </div>

            {activeTab === 'hitl' && (
              <div>
                <label className="block text-[11px] font-medium text-slate-400 mb-1">
                  Proposed Action Type
                </label>
                <select
                  value={actionType}
                  onChange={(e) => setActionType(e.target.value)}
                  className="w-full rounded-lg border border-slate-700 bg-[#111a2e] px-3 py-2 text-xs text-slate-100 focus:border-blue-500 focus:outline-none"
                >
                  {ACTION_TYPES.map((type) => (
                    <option key={type} value={type}>
                      {type}
                    </option>
                  ))}
                </select>
              </div>
            )}
          </div>

          <div>
            <label className="block text-[11px] font-medium text-slate-400 mb-1">
              {activeTab === 'audit' ? 'Audit Focus' : 'Workflow Instruction'}
            </label>
            <textarea
              rows={2}
              value={focus}
              onChange={(e) => setFocus(e.target.value)}
              className="w-full rounded-lg border border-slate-700 bg-[#111a2e] px-3 py-2 text-xs text-slate-100 focus:border-blue-500 focus:outline-none"
              placeholder="Enter instructions for the agent..."
            />
          </div>

          {activeTab === 'audit' ? (
            <div className="space-y-4">
              <button
                type="button"
                onClick={() => {
                  void handleRunAudit();
                }}
                disabled={auditLoading || !documentId}
                className="inline-flex items-center gap-2 rounded-lg bg-purple-600 hover:bg-purple-500 disabled:opacity-50 px-4 py-2 text-xs font-semibold text-white transition"
              >
                <Play className="w-3.5 h-3.5" />
                {auditLoading ? 'Running LangChain4j Audit...' : 'Run Audit'}
              </button>

              {auditResult && (
                <div className="rounded-xl border border-slate-700/80 bg-[#111a2e] p-4 space-y-3">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-semibold text-white">
                      Structured Audit Report
                    </span>
                    <span
                      className={`text-[11px] font-semibold px-2.5 py-0.5 rounded-full border ${riskBadgeClass(
                        auditResult.riskLevel
                      )}`}
                    >
                      Risk: {auditResult.riskLevel}
                    </span>
                  </div>

                  <p className="text-xs text-slate-200 leading-relaxed">
                    {auditResult.summary}
                  </p>

                  {auditResult.keyFindings?.length > 0 && (
                    <div>
                      <h4 className="text-[11px] font-semibold text-slate-300 mb-1">
                        Key Findings
                      </h4>
                      <ul className="list-disc pl-4 space-y-1 text-xs text-slate-300">
                        {auditResult.keyFindings.map((item, idx) => (
                          <li key={idx}>{item}</li>
                        ))}
                      </ul>
                    </div>
                  )}

                  {auditResult.recommendedActions?.length > 0 && (
                    <div>
                      <h4 className="text-[11px] font-semibold text-slate-300 mb-1">
                        Recommended Actions
                      </h4>
                      <ul className="list-disc pl-4 space-y-1 text-xs text-slate-300">
                        {auditResult.recommendedActions.map((item, idx) => (
                          <li key={idx}>{item}</li>
                        ))}
                      </ul>
                    </div>
                  )}
                </div>
              )}
            </div>
          ) : (
            <div className="space-y-4">
              <div className="flex items-center justify-between gap-2">
                <button
                  type="button"
                  onClick={() => {
                    void handleStartWorkflow();
                  }}
                  disabled={startingWorkflow || !documentId}
                  className="inline-flex items-center gap-2 rounded-lg bg-blue-600 hover:bg-blue-500 disabled:opacity-50 px-4 py-2 text-xs font-semibold text-white transition"
                >
                  <Play className="w-3.5 h-3.5" />
                  {startingWorkflow
                    ? 'Starting LangGraph4j...'
                    : 'Start HITL Workflow'}
                </button>

                <button
                  type="button"
                  onClick={() => {
                    void loadPendingWorkflows();
                  }}
                  disabled={pendingLoading}
                  className="inline-flex items-center gap-1.5 rounded-lg border border-slate-700 bg-[#111a2e] hover:bg-slate-800 px-3 py-2 text-xs text-slate-200 transition"
                >
                  <RefreshCw
                    className={`w-3.5 h-3.5 ${pendingLoading ? 'animate-spin' : ''}`}
                  />
                  Refresh Queue
                </button>
              </div>

              {lastCompleted && (
                <div className="rounded-xl border border-emerald-500/40 bg-emerald-500/10 p-3 text-xs text-emerald-200">
                  <div className="font-semibold">
                    Last Decision: {lastCompleted.status} (nextNode:{' '}
                    {lastCompleted.nextNode})
                  </div>
                  {lastCompleted.reviewerComment && (
                    <div className="text-emerald-300/90 mt-0.5">
                      Comment: {lastCompleted.reviewerComment}
                    </div>
                  )}
                </div>
              )}

              <div className="space-y-3">
                <h3 className="text-xs font-semibold text-slate-300">
                  Paused at <code className="text-amber-300">human_review</code>{' '}
                  ({pendingWorkflows.length})
                </h3>

                {pendingWorkflows.length === 0 ? (
                  <div className="rounded-xl border border-slate-800 bg-[#111a2e]/60 p-4 text-xs text-slate-400 text-center">
                    No workflows currently awaiting approval. Start one above!
                  </div>
                ) : (
                  pendingWorkflows.map((wf) => (
                    <div
                      key={wf.threadId}
                      className="rounded-xl border border-slate-700/80 bg-[#111a2e] p-4 space-y-3"
                    >
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <div>
                          <span className="text-xs font-semibold text-white">
                            {wf.actionType}
                          </span>
                          <span className="ml-2 text-[10px] font-mono text-slate-400">
                            {wf.threadId}
                          </span>
                        </div>
                        <div className="flex items-center gap-2">
                          <span
                            className={`text-[10px] font-semibold px-2 py-0.5 rounded-full border ${riskBadgeClass(
                              wf.riskLevel
                            )}`}
                          >
                            {wf.riskLevel}
                          </span>
                          <span className="text-[10px] font-semibold px-2 py-0.5 rounded-full border border-amber-500/40 bg-amber-500/15 text-amber-300">
                            {wf.status}
                          </span>
                        </div>
                      </div>

                      <p className="text-xs text-slate-300 leading-relaxed">
                        {wf.proposedSummary}
                      </p>

                      <div className="flex flex-col sm:flex-row gap-2">
                        <input
                          type="text"
                          value={commentsByThread[wf.threadId] || ''}
                          onChange={(e) =>
                            setCommentsByThread((prev) => ({
                              ...prev,
                              [wf.threadId]: e.target.value
                            }))
                          }
                          placeholder="Optional reviewer comment..."
                          className="flex-1 rounded-lg border border-slate-700 bg-[#0d1426] px-3 py-1.5 text-xs text-slate-100 focus:border-blue-500 focus:outline-none"
                        />

                        <button
                          type="button"
                          disabled={decidingThreadId === wf.threadId}
                          onClick={() => {
                            void handleDecision(wf.threadId, true);
                          }}
                          className="inline-flex items-center justify-center gap-1.5 rounded-lg bg-emerald-600 hover:bg-emerald-500 disabled:opacity-50 px-3 py-1.5 text-xs font-semibold text-white transition"
                        >
                          <CheckCircle2 className="w-3.5 h-3.5" />
                          Approve
                        </button>

                        <button
                          type="button"
                          disabled={decidingThreadId === wf.threadId}
                          onClick={() => {
                            void handleDecision(wf.threadId, false);
                          }}
                          className="inline-flex items-center justify-center gap-1.5 rounded-lg bg-red-600/80 hover:bg-red-500 disabled:opacity-50 px-3 py-1.5 text-xs font-semibold text-white transition"
                        >
                          <XCircle className="w-3.5 h-3.5" />
                          Reject
                        </button>
                      </div>
                    </div>
                  ))
                )}
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
