import {
    lazy,
    Suspense,
    useCallback,
    useEffect,
    useState
} from 'react';
import { isAxiosError } from 'axios';
import { useLocation, useNavigate } from 'react-router-dom';

import Navbar from './components/Navbar';
import Toast from './components/Toast';

import {
    docmindApi,
    getApiErrorMessage,
    setOnUnauthorizedCallback
} from './api/docmindApi';

import useAuthStore from './store/authStore';
import useDocumentStore from './store/documentStore';
import useChatStore from './store/chatStore';

import type {
    ChatMessage,
    ChatRequest,
    Conversation,
    Document as AppDocument,
    SearchMatch,
    SharedChatView,
    StreamMetadata,
    User
} from './types';

const Sidebar = lazy(() => import('./components/Sidebar'));
const ChatArea = lazy(() => import('./components/ChatArea'));
const UploadModal = lazy(() => import('./components/UploadModal'));
const SearchModal = lazy(() => import('./components/SearchModal'));
const DocumentChunkModal = lazy(() => import('./components/DocumentChunkModal'));
const AuthModal = lazy(() => import('./components/AuthModal'));
const AdminPanel = lazy(() => import('./components/AdminPanel'));
const AgentWorkflowModal = lazy(() => import('./components/AgentWorkflowModal'));

type ToastType = 'success' | 'error' | 'info';

const createUuid = (): string => {
    if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
        return crypto.randomUUID();
    }
    return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
        const r = (Math.random() * 16) | 0;
        const v = c === 'x' ? r : (r & 0x3) | 0x8;
        return v.toString(16);
    });
};

interface ToastState {
    message: string;
    type: ToastType;
}

export default function App() {
    const navigate = useNavigate();
    const location = useLocation();

    // Authentication store.
    const user = useAuthStore((state) => state.user);
    const isAuthenticated = useAuthStore((state) => state.isAuthenticated);
    const loginUser = useAuthStore((state) => state.setUser);
    const logoutUser = useAuthStore((state) => state.logout);
    const handleUnauthorized = useAuthStore(
        (state) => state.handleUnauthorized
    );

    // Document store.
    const documents = useDocumentStore((state) => state.documents);
    const selectedDoc = useDocumentStore((state) => state.selectedDoc);
    const fetchDocuments = useDocumentStore(
        (state) => state.fetchDocuments
    );
    const selectDocument = useDocumentStore(
        (state) => state.selectDocument
    );
    const deleteDocument = useDocumentStore(
        (state) => state.deleteDocument
    );
    const clearDocuments = useDocumentStore(
        (state) => state.clearDocuments
    );

    // Chat store.
    const messages = useChatStore((state) => state.messages);
    const conversations = useChatStore((state) => state.conversations);
    const conversationId = useChatStore(
        (state) => state.conversationId
    );
    const isLoading = useChatStore((state) => state.isLoading);

    const fetchConversations = useChatStore(
        (state) => state.fetchConversations
    );
    const loadConversation = useChatStore(
        (state) => state.loadConversation
    );
    const compactConversation = useChatStore(
        (state) => state.compactConversation
    );
    const updateConversationContext = useChatStore(
        (state) => state.updateConversationContext
    );
    const removeConversation = useChatStore(
        (state) => state.deleteConversation
    );
    const addMessages = useChatStore((state) => state.addMessages);
    const updateMessage = useChatStore(
        (state) => state.updateMessage
    );
    const appendToken = useChatStore(
        (state) => state.appendToken
    );
    const startNewConversation = useChatStore(
        (state) => state.startNewConversation
    );
    const setConversationId = useChatStore(
        (state) => state.setConversationId
    );
    const setIsLoading = useChatStore(
        (state) => state.setIsLoading
    );
    const clearChat = useChatStore((state) => state.clearChat);

    const currentUser = user?.username || null;
    const isAdmin = String(user?.role || '').toUpperCase() === 'ADMIN';

    // Local UI state.
    const [filterText, setFilterText] = useState<string>('');
    const [streamTokens, setStreamTokens] = useState<boolean>(true);
    const [structuredMode, setStructuredMode] = useState<boolean>(false);
    const [darkMode, setDarkMode] = useState<boolean>(true);
    const [backendConnected, setBackendConnected] = useState<boolean>(false);

    const [uploadModalOpen, setUploadModalOpen] = useState<boolean>(false);
    const [uploadInitialFiles, setUploadInitialFiles] = useState<File[]>([]);
    const [searchModalOpen, setSearchModalOpen] = useState<boolean>(false);
    const [chunkModalDoc, setChunkModalDoc] = useState<AppDocument | null>(null);

    const [authModalOpen, setAuthModalOpen] = useState<boolean>(false);
    const [adminPanelOpen, setAdminPanelOpen] = useState<boolean>(false);
    const [agentModalOpen, setAgentModalOpen] = useState<boolean>(false);
    const [isCompacting, setIsCompacting] = useState<boolean>(false);
    const [isSharing, setIsSharing] = useState<boolean>(false);
    const [sharedView, setSharedView] = useState<SharedChatView | null>(null);

    const [toast, setToast] = useState<ToastState | null>(null);

    // Toast notification handler.
    const showToast = useCallback(
        (message: string, type: ToastType = 'success'): void => {
            setToast({ message, type });

            window.setTimeout(() => {
                setToast((previous) =>
                    previous?.message === message ? null : previous
                );
            }, 3500);
        },
        []
    );

    // Protect admin route.
    useEffect(() => {
        if (location.pathname === '/admin' && !isAdmin) {
            setAdminPanelOpen(false);
            showToast(
                'You do not have permission to access the admin panel.',
                'error'
            );
            navigate('/', { replace: true });
            return;
        }

        setAdminPanelOpen(location.pathname === '/admin' && isAdmin);
    }, [location.pathname, isAdmin, navigate, showToast]);

    // Refresh documents.
    const refreshDocuments = useCallback(async (): Promise<void> => {
        if (!docmindApi.getAuthToken()) {
            clearDocuments();
            return;
        }

        try {
            await fetchDocuments();
            setBackendConnected(true);
        } catch (error: unknown) {
            clearDocuments();

            setBackendConnected(
                isAxiosError(error) && error.response
                    ? true
                    : await docmindApi.checkHealth()
            );

            showToast(getApiErrorMessage(error), 'error');
        }
    }, [fetchDocuments, clearDocuments, showToast]);

    // Refresh conversation history.
    const refreshConversations = useCallback(async (): Promise<void> => {
        if (!docmindApi.getAuthToken()) {
            clearChat();
            return;
        }

        try {
            await fetchConversations();
        } catch (error: unknown) {
            showToast(getApiErrorMessage(error), 'error');
        }
    }, [fetchConversations, clearChat, showToast]);

    // Backend health, authentication and keyboard shortcuts.
    useEffect(() => {
        let active = true;

        setOnUnauthorizedCallback(() => {
            handleUnauthorized();
            clearDocuments();
            clearChat();
            if (new URLSearchParams(window.location.search).has('share')) {
                return;
            }
            setAuthModalOpen(true);
            showToast(
                'Your session has expired. Please sign in again.',
                'error'
            );
        });

        void (async () => {
            const alive = await docmindApi.checkHealth();

            if (!active) return;

            setBackendConnected(alive);

            if (docmindApi.getAuthToken()) {
                await Promise.all([
                    refreshDocuments(),
                    refreshConversations()
                ]);
            }
        })();

        const onKeyDown = (event: globalThis.KeyboardEvent): void => {
            if (
                (event.metaKey || event.ctrlKey) &&
                event.key.toLowerCase() === 'k'
            ) {
                event.preventDefault();

                if (!docmindApi.getAuthToken()) {
                    setAuthModalOpen(true);
                    return;
                }

                setSearchModalOpen(true);
            }
        };

        window.addEventListener('keydown', onKeyDown);

        return () => {
            active = false;
            window.removeEventListener('keydown', onKeyDown);
            setOnUnauthorizedCallback(null);
        };
    }, [
        refreshDocuments,
        refreshConversations,
        showToast,
        handleUnauthorized,
        clearDocuments,
        clearChat
    ]);

    // Load shared read-only conversation when ?share=<token> is in the URL.
    useEffect(() => {
        const params = new URLSearchParams(location.search);
        const shareToken = params.get('share');
        if (!shareToken) {
            setSharedView(null);
            return;
        }

        let active = true;
        void (async () => {
            try {
                const view = await docmindApi.getSharedConversation(shareToken);
                if (active) {
                    setSharedView(view);
                }
            } catch (error: unknown) {
                if (active) {
                    setSharedView(null);
                    showToast(getApiErrorMessage(error), 'error');
                }
            }
        })();

        return () => {
            active = false;
        };
    }, [location.search, showToast]);

    // Login handler.
    const handleLoginSuccess = async (authenticatedUser: User): Promise<void> => {
        loginUser(docmindApi.getCurrentUser() || authenticatedUser);
        setAuthModalOpen(false);

        await Promise.all([
            refreshDocuments(),
            refreshConversations()
        ]);

        showToast(
            `Welcome to DocMind, ${authenticatedUser?.username ||
            docmindApi.getCurrentUsername() || 'back'
            }!`,
            'success'
        );
    };

    // Logout handler.
    const handleLogout = (): void => {
        logoutUser();
        clearDocuments();
        clearChat();
        setAuthModalOpen(true);

        if (location.pathname === '/admin') {
            navigate('/');
        }

        showToast('You have signed out.', 'info');
    };

    // Open upload modal.
    const handleOpenUpload = (files: File[] = []): void => {
        if (!docmindApi.getAuthToken()) {
            setAuthModalOpen(true);
            showToast('Sign in before uploading documents.', 'info');
            return;
        }

        setUploadInitialFiles(files);
        setUploadModalOpen(true);
    };

    // Delete document.
    const handleDeleteDoc = async (id: string, name: string): Promise<void> => {
        try {
            await deleteDocument(id);

            if (selectedDoc?.id === id) {
                startNewConversation();
            }

            showToast(`Deleted ${name}.`, 'success');
        } catch (error: unknown) {
            showToast(getApiErrorMessage(error), 'error');
        }
    };

    // Select document (switches context in-place if inside an active conversation).
    const handleSelectDocument = async (document: AppDocument | null): Promise<void> => {
        selectDocument(document);
        if (conversationId && messages.length > 0) {
            try {
                await updateConversationContext(conversationId, document?.id || null);
                showToast(
                    document
                        ? `Switched context to ${document.filename || document.fileName}.`
                        : 'Switched context to all uploaded documents.',
                    'info'
                );
            } catch (error: unknown) {
                showToast(getApiErrorMessage(error), 'error');
            }
        }
    };

    // Send chat message.
    const handleSendMessage = async (
        text: string,
        documentIdOverride?: string | null
    ): Promise<void> => {
        if (!text.trim() || isLoading) return;

        if (!docmindApi.getAuthToken()) {
            setAuthModalOpen(true);
            showToast(
                'Sign in to start a document conversation.',
                'info'
            );
            return;
        }

        const userMessage: ChatMessage = {
            id: createUuid(),
            role: 'user',
            content: text.trim()
        };

        const assistantId = createUuid();

        const assistantMessage: ChatMessage = {
            id: assistantId,
            role: 'assistant',
            content: '',
            citations: [],
            pending: true
        };

        addMessages([userMessage, assistantMessage]);
        setIsLoading(true);

        const activeConversationId = conversationId || createUuid();
        setConversationId(activeConversationId);

        const request: ChatRequest = {
            question: text.trim(),
            documentId:
                documentIdOverride !== undefined
                    ? documentIdOverride
                    : selectedDoc?.id || null,
            conversationId: activeConversationId
        };

        try {
            if (structuredMode) {
                const structured = await docmindApi.askStructuredQuestion(request);

                updateMessage(assistantId, {
                    content: structured.answer || '',
                    structuredAnswer: structured,
                    pending: false
                });
            } else if (streamTokens) {
                const result = await docmindApi.streamQuestion(
                    request,
                    (token: string) => {
                        appendToken(assistantId, token);
                    },
                    (metadata: StreamMetadata) => {
                        if (metadata.conversationId) {
                            setConversationId(metadata.conversationId);
                        }

                        updateMessage(assistantId, { pending: false });
                    }
                );

                if (result?.conversationId) {
                    setConversationId(result.conversationId);
                }
            } else {
                const response = await docmindApi.askQuestion(request);

                setConversationId(
                    response.conversationId || activeConversationId
                );

                updateMessage(assistantId, {
                    content: response.answer || '',
                    citations: response.citations || [],
                    responseTimeMs: response.responseTimeMs,
                    evalMetadata: response.evalMetadata,
                    pending: false
                });
            }
        } catch (error: unknown) {
            updateMessage(assistantId, {
                content: getApiErrorMessage(error),
                pending: false,
                error: true
            });
            showToast(getApiErrorMessage(error), 'error');
        } finally {
            setIsLoading(false);
            await refreshConversations();
        }
    };

    // Start new conversation.
    const handleNewConversation = (): void => {
        startNewConversation();
        showToast('Started a new conversation.', 'info');
    };

    // Load existing conversation.
    const handleSelectConversation = async (
        conversation: Conversation
    ): Promise<void> => {
        if (isLoading) return;

        try {
            if (sharedView) {
                setSharedView(null);
                navigate('/');
            }
            await loadConversation(conversation.id);
            const matchedDoc = conversation.activeDocumentId
                ? documents.find((doc) => doc.id === conversation.activeDocumentId) || null
                : null;
            selectDocument(matchedDoc);
        } catch (error: unknown) {
            showToast(getApiErrorMessage(error), 'error');
        }
    };

    const handleCompactChat = async (): Promise<void> => {
        if (!conversationId || isCompacting || isLoading) return;
        setIsCompacting(true);
        try {
            const result = await compactConversation(conversationId);
            if (result.summarizedMessageCount > 0) {
                showToast(
                    `Compacted ${result.summarizedMessageCount} older message(s) into a summary.`,
                    'success'
                );
            } else {
                showToast(
                    'Conversation is already compact (10 or fewer recent messages).',
                    'info'
                );
            }
        } catch (error: unknown) {
            showToast(getApiErrorMessage(error), 'error');
        } finally {
            setIsCompacting(false);
        }
    };

    const handleShareChat = async (): Promise<void> => {
        if (!conversationId || isSharing || isLoading) return;
        setIsSharing(true);
        try {
            const share = await docmindApi.shareConversation(conversationId);
            const shareUrl = `${window.location.origin}${share.sharePath}`;
            if (navigator.clipboard?.writeText) {
                await navigator.clipboard.writeText(shareUrl);
                showToast('Share link copied to clipboard.', 'success');
            } else {
                showToast(`Share link ready: ${shareUrl}`, 'success');
            }
        } catch (error: unknown) {
            showToast(getApiErrorMessage(error), 'error');
        } finally {
            setIsSharing(false);
        }
    };

    const handleExitSharedView = (): void => {
        setSharedView(null);
        navigate('/');
    };

    // Delete conversation.
    const handleDeleteConversation = async (
        conversation: Conversation
    ): Promise<void> => {
        if (
            !window.confirm(
                `Delete "${conversation.title || 'this conversation'}"? This cannot be undone.`
            )
        ) {
            return;
        }

        try {
            await removeConversation(conversation.id);
            showToast('Conversation deleted.', 'success');
        } catch (error: unknown) {
            showToast(getApiErrorMessage(error), 'error');
        }
    };

    const handleClearChat = handleNewConversation;

    // Export conversation.
    const handleExportChat = (): void => {
        if (!messages.length) return;

        const markdown = [
            '# DocMind conversation',
            `Scope: ${selectedDoc?.filename ||
            selectedDoc?.fileName || 'All documents'
            }`,
            `Exported: ${new Date().toLocaleString()}`,
            '',
            ...messages.map(
                (message) =>
                    `## ${message.role === 'user' ? 'You' : 'DocMind'}\n\n${message.content}\n${(message.citations || [])
                        .map(
                            (citation) =>
                                `- ${citation.fileName || 'Document'} · chunk ${citation.chunkIndex ?? 'n/a'} · page ${citation.pageNumber ?? 'n/a'}`
                        )
                        .join('\n')}`
            )
        ].join('\n\n');

        const url = URL.createObjectURL(
            new Blob([markdown], {
                type: 'text/markdown;charset=utf-8'
            })
        );

        const anchor = document.createElement('a');
        anchor.href = url;
        anchor.download = `docmind-chat-${Date.now()}.md`;
        anchor.click();
        URL.revokeObjectURL(url);
    };

    // Start a conversation from a search result.
    const handleChatWithChunk = (chunk: SearchMatch): void => {
        const doc = documents.find(
            (item) => item.id === chunk.documentId
        );

        if (doc) {
            selectDocument(doc);
        }

        setSearchModalOpen(false);

        void handleSendMessage(
            `Explain this passage from ${chunk.fileName || 'the document'} (chunk ${chunk.chunkIndex ?? 'unknown'}):\n\n${chunk.snippet || ''}`,
            chunk.documentId || null
        );
    };

    // Chat with a document.
    const handleChatWithDoc = (doc: AppDocument): void => {
        handleSelectDocument(doc);
        setChunkModalDoc(null);
    };

    // Admin navigation.
    const handleOpenAdmin = (): void => {
        if (!isAdmin) {
            showToast(
                'You do not have permission to access the admin panel.',
                'error'
            );
            return;
        }

        navigate('/admin');
    };

    const handleCloseAdmin = (): void => {
        navigate('/');
    };

    return (
        <div
            className={`${darkMode ? 'dark' : ''} min-h-screen flex flex-col bg-[#080d19] text-slate-100`}
        >
            <Navbar
                selectedDoc={selectedDoc}
                documentCount={documents.length}
                onOpenSearch={() => {
                    if (!docmindApi.getAuthToken()) {
                        setAuthModalOpen(true);
                        return;
                    }
                    setSearchModalOpen(true);
                }}
                darkMode={darkMode}
                setDarkMode={setDarkMode}
                backendConnected={backendConnected}
                currentUser={currentUser}
                onOpenAuth={() => setAuthModalOpen(true)}
                onLogout={handleLogout}
                onOpenAdmin={handleOpenAdmin}
                onOpenAgent={() => setAgentModalOpen(true)}
                isAdmin={isAdmin}
            />

            <Suspense
                fallback={
                    <div className="flex flex-1 min-h-[50vh] items-center justify-center text-sm text-slate-400">
                        Loading DocMind...
                    </div>
                }
            >
                <div className="flex flex-1 min-h-0 overflow-hidden">
                    <Sidebar
                        documents={documents}
                        selectedDoc={selectedDoc}
                        onSelectDoc={handleSelectDocument}
                        onOpenUpload={handleOpenUpload}
                        onInspectDoc={setChunkModalDoc}
                        onDeleteDoc={handleDeleteDoc}
                        filterText={filterText}
                        setFilterText={setFilterText}
                        conversations={conversations}
                        activeConversationId={conversationId}
                        onNewConversation={handleNewConversation}
                        onSelectConversation={handleSelectConversation}
                        onDeleteConversation={handleDeleteConversation}
                        isAuthenticated={isAuthenticated}
                    />

                    <ChatArea
                        messages={
                            sharedView
                                ? sharedView.messages.map((m) => ({
                                      id: m.id,
                                      role:
                                          String(m.messageType).toUpperCase() === 'USER'
                                              ? 'user'
                                              : 'assistant',
                                      content: m.content || '',
                                      citations: Array.isArray(m.citations) ? m.citations : [],
                                      createdAt: m.createdAt
                                  }))
                                : messages
                        }
                        onSendMessage={(message: string) => {
                            void handleSendMessage(message);
                        }}
                        selectedDoc={selectedDoc}
                        conversationId={conversationId}
                        compactedSummary={
                            sharedView
                                ? sharedView.compactedSummary || null
                                : conversations.find((c) => c.id === conversationId)
                                      ?.compactedSummary || null
                        }
                        onCompactChat={() => {
                            void handleCompactChat();
                        }}
                        onShareChat={() => {
                            void handleShareChat();
                        }}
                        isCompacting={isCompacting}
                        isSharing={isSharing}
                        readOnly={Boolean(sharedView)}
                        sharedTitle={sharedView?.title || null}
                        onExitSharedView={handleExitSharedView}
                        streamTokens={streamTokens}
                        setStreamTokens={(enabled: boolean) => {
                            setStreamTokens(enabled);
                            if (enabled) setStructuredMode(false);
                        }}
                        structuredMode={structuredMode}
                        setStructuredMode={(enabled: boolean) => {
                            setStructuredMode(enabled);
                            if (enabled) setStreamTokens(false);
                        }}
                        onClearChat={handleClearChat}
                        onExportChat={handleExportChat}
                        isLoading={isLoading}
                    />
                </div>

                {uploadModalOpen && (
                    <UploadModal
                        isOpen={uploadModalOpen}
                        onClose={() => setUploadModalOpen(false)}
                        initialFiles={uploadInitialFiles}
                        onUploadSuccess={refreshDocuments}
                        showToast={showToast}
                    />
                )}

                {searchModalOpen && (
                    <SearchModal
                        isOpen={searchModalOpen}
                        onClose={() => setSearchModalOpen(false)}
                        documents={documents}
                        onChatWithChunk={handleChatWithChunk}
                        showToast={showToast}
                    />
                )}

                {chunkModalDoc && (
                    <DocumentChunkModal
                        isOpen={Boolean(chunkModalDoc)}
                        onClose={() => setChunkModalDoc(null)}
                        document={chunkModalDoc}
                        onDeleteDocument={handleDeleteDoc}
                        onChatWithDoc={handleChatWithDoc}
                        showToast={showToast}
                    />
                )}

                {authModalOpen && (
                    <AuthModal
                        isOpen={authModalOpen}
                        onClose={() => setAuthModalOpen(false)}
                        onLoginSuccess={handleLoginSuccess}
                        showToast={showToast}
                    />
                )}

                {adminPanelOpen && isAdmin && (
                    <AdminPanel
                        isOpen={adminPanelOpen && isAdmin}
                        onClose={handleCloseAdmin}
                        showToast={showToast}
                    />
                )}

                {agentModalOpen && (
                    <AgentWorkflowModal
                        isOpen={agentModalOpen}
                        onClose={() => setAgentModalOpen(false)}
                        documents={documents}
                        selectedDoc={selectedDoc}
                        showToast={showToast}
                    />
                )}
            </Suspense>

            <Toast
                toast={toast}
                onClose={() => setToast(null)}
            />
        </div>
    );
}
