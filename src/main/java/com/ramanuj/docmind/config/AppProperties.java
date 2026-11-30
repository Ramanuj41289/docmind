package com.ramanuj.docmind.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Configuration
@ConfigurationProperties(prefix = "app")
@Getter
@Setter
public class AppProperties {
	
	
	private RagProperties rag = new RagProperties();
	private CorsProperties cors = new CorsProperties();
	private EvalProperties eval = new EvalProperties();
	private HitlProperties hitl = new HitlProperties();
	private ChatProperties chat = new ChatProperties();
	private GuardrailProperties guardrails = new GuardrailProperties();
	private McpProperties mcp = new McpProperties();
	
	@Getter
	@Setter
	@AllArgsConstructor
	@NoArgsConstructor
	public static class RagProperties{
		private int chunkSize = 700;
		private int minChunkSizeChars = 350; 
		private int minChunkLengthToEmbed = 5;
		private int maxNumChunks = 10000;
		//private int chunkOverlap = 100;
		private int topK = 5;
		private Double similarityThreshold = 0.0;
	}
	
	@Getter
	@Setter
	@AllArgsConstructor
	@NoArgsConstructor
	public static class CorsProperties{
		private String allowedOrigin = "*";
		private String allowedMethods = "GET, POST, PUT, PATCH, DELETE, OPTIONS";
		private String allowedHeaders = "*";
	}

	@Getter
	@Setter
	@AllArgsConstructor
	@NoArgsConstructor
	public static class EvalProperties {
		private boolean includeMetadata = true;
	}

	@Getter
	@Setter
	@AllArgsConstructor
	@NoArgsConstructor
	public static class HitlProperties {
		private boolean requireAdminRoleUpdateApproval = false;
	}
	
	@Getter
	@Setter
	@AllArgsConstructor
	@NoArgsConstructor
	public static class ChatProperties {
		private int compactKeepRecentMessages = 10;
	}

	@Getter
	@Setter
	@AllArgsConstructor
	@NoArgsConstructor
	public static class GuardrailProperties {
		private boolean enabled = true;
		private boolean blockPromptInjection = true;
		private boolean redactPiiInInput = true;
		private boolean redactPiiInOutput = true;
		private double minSimilarityScore = 0.0;
		private boolean refuseWhenNoContextForDocScope = true;
		private int maxQuestionLength = 4000;
	}

	@Getter
	@Setter
	@AllArgsConstructor
	@NoArgsConstructor
	public static class McpProperties {
		private String allowedTools = "list_documents,search_documents,ask_docmind,compact_conversation";
	}

}