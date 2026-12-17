package com.ramanuj.docmind.mcp;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.ramanuj.docmind.config.AppProperties;
/**
 * Default {@link McpToolPolicy} checking configured MCP allowed-tools list.
 */
@Service
public class McpToolPolicyService implements McpToolPolicy {

	private final AppProperties appProperties;

	@Override
	public boolean isToolAllowed(String toolName) {
		if (toolName == null || toolName.isBlank()) {
			return false;
		}
		String configured = appProperties != null && appProperties.getMcp() != null
				? appProperties.getMcp().getAllowedTools()
				: null;
		if (configured == null || configured.isBlank()) {
			return false;
		}
		Set<String> allowed = new HashSet<>();
		for (String part : configured.split(",")) {
			String trimmed = part.trim();
			if (!trimmed.isEmpty()) {
				allowed.add(trimmed.toLowerCase(Locale.ROOT));
			}
		}
		return allowed.contains(toolName.trim().toLowerCase(Locale.ROOT));
	}


	public McpToolPolicyService(AppProperties appProperties) {
		this.appProperties = appProperties;
	}
}
