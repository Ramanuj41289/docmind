package com.ramanuj.docmind.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
@Configuration
@ConfigurationProperties(prefix = "app")
public class AppProperties {
	
	
	private RagProperties rag = new RagProperties();
	private CorsProperties cors = new CorsProperties();
	private EvalProperties eval = new EvalProperties();
	private HitlProperties hitl = new HitlProperties();
	private ChatProperties chat = new ChatProperties();
	private GuardrailProperties guardrails = new GuardrailProperties();
	private McpProperties mcp = new McpProperties();
	public static class RagProperties{
		private int chunkSize = 700;
		private int minChunkSizeChars = 350; 
		private int minChunkLengthToEmbed = 5;
		private int maxNumChunks = 10000;
		
		// Documents above this token count use the LONG chunking strategy (~10 pages of text)
		private int longDocumentThresholdTokens = 8000;
		
		// Chunk size (tokens) for LONG documents: smaller chunks = fewer tokens sent per question
		private int longChunkSize = 350;
		
		// Tokens repeated from the previous chunk (same page only) so ideas split at a boundary are not lost
		private int longChunkOverlap = 80;
		private int topK = 5;
		private Double similarityThreshold = 0.0;
	

	public RagProperties() {}

	public RagProperties(int chunkSize, int minChunkSizeChars, int minChunkLengthToEmbed, int maxNumChunks, int topK, Double similarityThreshold) {
		this.chunkSize = chunkSize;
		this.minChunkSizeChars = minChunkSizeChars;
		this.minChunkLengthToEmbed = minChunkLengthToEmbed;
		this.maxNumChunks = maxNumChunks;
		this.topK = topK;
		this.similarityThreshold = similarityThreshold;
	}

	public int getChunkSize() {
		return chunkSize;
	}

	public int getMinChunkSizeChars() {
		return minChunkSizeChars;
	}

	public int getMinChunkLengthToEmbed() {
		return minChunkLengthToEmbed;
	}

	public int getMaxNumChunks() {
		return maxNumChunks;
	}

	public int getTopK() {
		return topK;
	}

	public Double getSimilarityThreshold() {
		return similarityThreshold;
	}

	public void setChunkSize(int chunkSize) {
		this.chunkSize = chunkSize;
	}

	public void setMinChunkSizeChars(int minChunkSizeChars) {
		this.minChunkSizeChars = minChunkSizeChars;
	}

	public void setMinChunkLengthToEmbed(int minChunkLengthToEmbed) {
		this.minChunkLengthToEmbed = minChunkLengthToEmbed;
	}

	public void setMaxNumChunks(int maxNumChunks) {
		this.maxNumChunks = maxNumChunks;
	}

	public void setTopK(int topK) {
		this.topK = topK;
	}

	public void setSimilarityThreshold(Double similarityThreshold) {
		this.similarityThreshold = similarityThreshold;
	}
	
	public int getLongDocumentThresholdTokens() {
		return longDocumentThresholdTokens;
	}

	public void setLongDocumentThresholdTokens(int longDocumentThresholdTokens) {
		this.longDocumentThresholdTokens = longDocumentThresholdTokens;
	}

	public int getLongChunkSize() {
		return longChunkSize;
	}

	public void setLongChunkSize(int longChunkSize) {
		this.longChunkSize = longChunkSize;
	}

	public int getLongChunkOverlap() {
		return longChunkOverlap;
	}

	public void setLongChunkOverlap(int longChunkOverlap) {
		this.longChunkOverlap = longChunkOverlap;
	}
}
	public static class CorsProperties{
		private String allowedOrigin = "*";
		private String allowedMethods = "GET, POST, PUT, PATCH, DELETE, OPTIONS";
		private String allowedHeaders = "*";
	

	public CorsProperties() {}

	public CorsProperties(String allowedOrigin, String allowedMethods, String allowedHeaders) {
		this.allowedOrigin = allowedOrigin;
		this.allowedMethods = allowedMethods;
		this.allowedHeaders = allowedHeaders;
	}

	public String getAllowedOrigin() {
		return allowedOrigin;
	}

	public String getAllowedMethods() {
		return allowedMethods;
	}

	public String getAllowedHeaders() {
		return allowedHeaders;
	}

	public void setAllowedOrigin(String allowedOrigin) {
		this.allowedOrigin = allowedOrigin;
	}

	public void setAllowedMethods(String allowedMethods) {
		this.allowedMethods = allowedMethods;
	}

	public void setAllowedHeaders(String allowedHeaders) {
		this.allowedHeaders = allowedHeaders;
	}
}
	public static class EvalProperties {
		private boolean includeMetadata = true;
	

	public EvalProperties() {}

	public EvalProperties(boolean includeMetadata) {
		this.includeMetadata = includeMetadata;
	}

	public boolean isIncludeMetadata() {
		return includeMetadata;
	}

	public void setIncludeMetadata(boolean includeMetadata) {
		this.includeMetadata = includeMetadata;
	}
}
	public static class HitlProperties {
		private boolean requireAdminRoleUpdateApproval = false;
	

	public HitlProperties() {}

	public HitlProperties(boolean requireAdminRoleUpdateApproval) {
		this.requireAdminRoleUpdateApproval = requireAdminRoleUpdateApproval;
	}

	public boolean isRequireAdminRoleUpdateApproval() {
		return requireAdminRoleUpdateApproval;
	}

	public void setRequireAdminRoleUpdateApproval(boolean requireAdminRoleUpdateApproval) {
		this.requireAdminRoleUpdateApproval = requireAdminRoleUpdateApproval;
	}
}
	public static class ChatProperties {
		private int compactKeepRecentMessages = 10;
	

	public ChatProperties() {}

	public ChatProperties(int compactKeepRecentMessages) {
		this.compactKeepRecentMessages = compactKeepRecentMessages;
	}

	public int getCompactKeepRecentMessages() {
		return compactKeepRecentMessages;
	}

	public void setCompactKeepRecentMessages(int compactKeepRecentMessages) {
		this.compactKeepRecentMessages = compactKeepRecentMessages;
	}
}
	public static class GuardrailProperties {
		private boolean enabled = true;
		private boolean blockPromptInjection = true;
		private boolean redactPiiInInput = true;
		private boolean redactPiiInOutput = true;
		private double minSimilarityScore = 0.0;
		private boolean refuseWhenNoContextForDocScope = true;
		private int maxQuestionLength = 4000;
	

	public GuardrailProperties() {}

	public GuardrailProperties(boolean enabled, boolean blockPromptInjection, boolean redactPiiInInput, boolean redactPiiInOutput, double minSimilarityScore, boolean refuseWhenNoContextForDocScope, int maxQuestionLength) {
		this.enabled = enabled;
		this.blockPromptInjection = blockPromptInjection;
		this.redactPiiInInput = redactPiiInInput;
		this.redactPiiInOutput = redactPiiInOutput;
		this.minSimilarityScore = minSimilarityScore;
		this.refuseWhenNoContextForDocScope = refuseWhenNoContextForDocScope;
		this.maxQuestionLength = maxQuestionLength;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public boolean isBlockPromptInjection() {
		return blockPromptInjection;
	}

	public boolean isRedactPiiInInput() {
		return redactPiiInInput;
	}

	public boolean isRedactPiiInOutput() {
		return redactPiiInOutput;
	}

	public double getMinSimilarityScore() {
		return minSimilarityScore;
	}

	public boolean isRefuseWhenNoContextForDocScope() {
		return refuseWhenNoContextForDocScope;
	}

	public int getMaxQuestionLength() {
		return maxQuestionLength;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public void setBlockPromptInjection(boolean blockPromptInjection) {
		this.blockPromptInjection = blockPromptInjection;
	}

	public void setRedactPiiInInput(boolean redactPiiInInput) {
		this.redactPiiInInput = redactPiiInInput;
	}

	public void setRedactPiiInOutput(boolean redactPiiInOutput) {
		this.redactPiiInOutput = redactPiiInOutput;
	}

	public void setMinSimilarityScore(double minSimilarityScore) {
		this.minSimilarityScore = minSimilarityScore;
	}

	public void setRefuseWhenNoContextForDocScope(boolean refuseWhenNoContextForDocScope) {
		this.refuseWhenNoContextForDocScope = refuseWhenNoContextForDocScope;
	}

	public void setMaxQuestionLength(int maxQuestionLength) {
		this.maxQuestionLength = maxQuestionLength;
	}
}
	public static class McpProperties {
		private String allowedTools = "list_documents,search_documents,ask_docmind,compact_conversation";
	

	public McpProperties() {}

	public McpProperties(String allowedTools) {
		this.allowedTools = allowedTools;
	}

	public String getAllowedTools() {
		return allowedTools;
	}

	public void setAllowedTools(String allowedTools) {
		this.allowedTools = allowedTools;
	}
}



	public RagProperties getRag() {
		return rag;
	}

	public CorsProperties getCors() {
		return cors;
	}

	public EvalProperties getEval() {
		return eval;
	}

	public HitlProperties getHitl() {
		return hitl;
	}

	public ChatProperties getChat() {
		return chat;
	}

	public GuardrailProperties getGuardrails() {
		return guardrails;
	}

	public McpProperties getMcp() {
		return mcp;
	}

	public void setRag(RagProperties rag) {
		this.rag = rag;
	}

	public void setCors(CorsProperties cors) {
		this.cors = cors;
	}

	public void setEval(EvalProperties eval) {
		this.eval = eval;
	}

	public void setHitl(HitlProperties hitl) {
		this.hitl = hitl;
	}

	public void setChat(ChatProperties chat) {
		this.chat = chat;
	}

	public void setGuardrails(GuardrailProperties guardrails) {
		this.guardrails = guardrails;
	}

	public void setMcp(McpProperties mcp) {
		this.mcp = mcp;
	}
}