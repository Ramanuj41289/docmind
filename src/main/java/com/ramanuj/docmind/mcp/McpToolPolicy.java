package com.ramanuj.docmind.mcp;

/**
 * Authorizes MCP tool invocations against configured allowlist policies.
 */
public interface McpToolPolicy {

	boolean isToolAllowed(String toolName);
}
