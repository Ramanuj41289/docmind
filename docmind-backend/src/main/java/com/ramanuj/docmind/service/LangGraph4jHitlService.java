package com.ramanuj.docmind.service;

import static org.bsc.langgraph4j.GraphDefinition.END;
import static org.bsc.langgraph4j.GraphDefinition.START;
import static org.bsc.langgraph4j.action.AsyncEdgeAction.edge_async;
import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bsc.langgraph4j.CompileConfig;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.GraphInput;
import org.bsc.langgraph4j.NodeOutput;
import org.bsc.langgraph4j.RunnableConfig;
import org.bsc.langgraph4j.StateGraph;
import org.bsc.langgraph4j.checkpoint.MemorySaver;
import org.bsc.langgraph4j.state.AgentState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.ramanuj.docmind.dto.HitlDecisionRequestDto;
import com.ramanuj.docmind.dto.HitlWorkflowRequestDto;
import com.ramanuj.docmind.dto.HitlWorkflowStatusDto;
import com.ramanuj.docmind.dto.StructuredAuditDto;
import com.ramanuj.docmind.entity.HitlApprovalRequest;
import com.ramanuj.docmind.entity.User;
import com.ramanuj.docmind.exception.ResourceNotFoundException;
import com.ramanuj.docmind.repository.HitlApprovalRepository;

import jakarta.annotation.PostConstruct;
/**
 * {@link HitlWorkflowService} powered by LangGraph4j {@link StateGraph} with
 * {@code interruptBefore("human_review")} checkpoints and PostgreSQL audit
 * persistence.
 */
@Service
public class LangGraph4jHitlService implements HitlWorkflowService {
	private static final Logger logger = LoggerFactory.getLogger(LangGraph4jHitlService.class);
	private static final String STATUS_PENDING = "PENDING_APPROVAL";
	private static final String STATUS_COMPLETED = "COMPLETED";
	private static final String STATUS_REJECTED = "REJECTED";
	private final DocumentAuditService documentAuditService;
	private final HitlApprovalRepository hitlApprovalRepository;
	private final Map<String, User> activeUsers = new ConcurrentHashMap<>();
	private CompiledGraph<AgentState> compiledGraph;

	@PostConstruct
	void initGraph() throws Exception {
		StateGraph<AgentState> graph = new StateGraph<>(AgentState::new);
		graph.addNode("analyze_document", node_async(state -> {
			String threadId = readString(state, "threadId", "");
			UUID docId = UUID.fromString(readString(state, "documentId", ""));
			String focus = readString(state, "focus", "");
			StructuredAuditDto audit = documentAuditService.auditDocument(docId, focus, activeUsers.get(threadId));
			return Map.of("proposedSummary", audit.summary(), "riskLevel", audit.riskLevel(), "status", "ANALYZED");
		}));
		graph.addNode("prepare_action", node_async(_ -> Map.of("status", STATUS_PENDING)));
		graph.addNode("human_review", node_async(state -> {
			String decision = readString(state, "decision", "REJECTED");
			return Map.of("status", decision);
		}));
		graph.addNode("execute_action", node_async(state -> {
			logger.info("HITL action APPROVED and executed for threadId={}", readString(state, "threadId", ""));
			return Map.of("status", STATUS_COMPLETED);
		}));
		graph.addNode("reject_action", node_async(state -> {
			logger.info("HITL action REJECTED for threadId={}", readString(state, "threadId", ""));
			return Map.of("status", STATUS_REJECTED);
		}));
		graph.addEdge(START, "analyze_document");
		graph.addEdge("analyze_document", "prepare_action");
		graph.addEdge("prepare_action", "human_review");
		graph.addConditionalEdges("human_review",
				edge_async(state -> "APPROVED".equals(readString(state, "decision", "REJECTED")) ? "execute_action"
						: "reject_action"),
				Map.of("execute_action", "execute_action", "reject_action", "reject_action"));
		graph.addEdge("execute_action", END);
		graph.addEdge("reject_action", END);
		CompileConfig compileConfig = CompileConfig.builder().checkpointSaver(new MemorySaver())
				.interruptBefore("human_review").build();
		this.compiledGraph = graph.compile(compileConfig);
	}

	@Override
	public HitlWorkflowStatusDto startWorkflow(HitlWorkflowRequestDto request, User user) {
		String threadId = UUID.randomUUID().toString();
		RunnableConfig runConfig = RunnableConfig.builder().threadId(threadId).build();
		activeUsers.put(threadId, user);
		try {
			compiledGraph
					.stream(GraphInput.args(Map.<String, Object>of("threadId", threadId, "documentId",
							request.getDocumentId().toString(), "actionType", request.getActionType(), "focus",
							request.getFocus())), runConfig)
					.forEach(step -> logger.debug("Graph step node={}", step.node()));
		} finally {
			activeUsers.remove(threadId);
		}
		var snapshot = compiledGraph.getState(runConfig);
		String summary = readString(snapshot.state(), "proposedSummary", "");
		String riskLevel = readString(snapshot.state(), "riskLevel", "LOW");
		Instant now = Instant.now();
		HitlApprovalRequest saved = hitlApprovalRepository.save(HitlApprovalRequest.builder().threadId(threadId)
				.userId(user.getId()).documentId(request.getDocumentId()).actionType(request.getActionType())
				.proposedSummary(summary).riskLevel(riskLevel).status(STATUS_PENDING).createdAt(now).updatedAt(now)
				.build());
		return toDto(saved, snapshot.nextNodeId());
	}

	@Override
	public List<HitlWorkflowStatusDto> getPendingWorkflows(User user) {
		return hitlApprovalRepository.findByUserIdAndStatusOrderByCreatedAtDesc(user.getId(), STATUS_PENDING).stream()
				.filter(req -> {
					if (hasLiveCheckpoint(req.getThreadId()))
						return true;
					req.setStatus("EXPIRED");
					req.setUpdatedAt(Instant.now());
					hitlApprovalRepository.save(req);
					return false;
				}).map(req -> toDto(req, "human_review")).toList();
	}

	private boolean hasLiveCheckpoint(String threadId) {
		try {
			compiledGraph.getState(RunnableConfig.builder().threadId(threadId).build());
			return true;
		} catch (Exception ex) {
			return false;
		}
	}

	@Override
	public HitlWorkflowStatusDto decideWorkflow(String threadId, HitlDecisionRequestDto decision, User user) {
		HitlApprovalRequest record = hitlApprovalRepository.findByThreadIdAndUserId(threadId, user.getId())
				.orElseThrow(() -> new ResourceNotFoundException("Workflow thread not found: " + threadId));
		if (!STATUS_PENDING.equals(record.getStatus())) {
			throw new IllegalStateException("Workflow thread is already finalized: " + record.getStatus());
		}
		RunnableConfig runConfig = RunnableConfig.builder().threadId(threadId).build();
		String decisionValue = decision.isApproved() ? "APPROVED" : "REJECTED";
		NodeOutput<AgentState> lastOutput = null;
		try {
			RunnableConfig updatedConfig = compiledGraph.updateState(runConfig, Map.of("decision", decisionValue,
					"comment", decision.getComment() == null ? "" : decision.getComment()));
			for (NodeOutput<AgentState> step : compiledGraph.stream(GraphInput.resume(), updatedConfig)) {
				logger.debug("Resumed graph node={}", step.node());
				lastOutput = step;
			}
		} catch (Exception ex) {
			throw new IllegalStateException("Failed to resume LangGraph4j workflow: " + ex.getMessage(), ex);
		}
		String fallbackStatus = decision.isApproved() ? STATUS_COMPLETED : STATUS_REJECTED;
		String finalStatus = lastOutput != null ? readString(lastOutput.state(), "status", fallbackStatus)
				: fallbackStatus;
		record.setStatus(finalStatus);
		record.setReviewerComment(decision.getComment());
		record.setUpdatedAt(Instant.now());
		HitlApprovalRequest updated = hitlApprovalRepository.save(record);
		return toDto(updated, "END");
	}

	private String readString(AgentState state, String key, String defaultValue) {
		return state.<String>value(key).orElse(defaultValue);
	}

	private HitlWorkflowStatusDto toDto(HitlApprovalRequest entity, String nextNode) {
		return HitlWorkflowStatusDto.builder().threadId(entity.getThreadId()).documentId(entity.getDocumentId())
				.actionType(entity.getActionType()).proposedSummary(entity.getProposedSummary())
				.riskLevel(entity.getRiskLevel()).status(entity.getStatus()).nextNode(nextNode)
				.reviewerComment(entity.getReviewerComment()).updatedAt(entity.getUpdatedAt()).build();
	}


	public LangGraph4jHitlService(DocumentAuditService documentAuditService, HitlApprovalRepository hitlApprovalRepository) {
		this.documentAuditService = documentAuditService;
		this.hitlApprovalRepository = hitlApprovalRepository;
	}
}