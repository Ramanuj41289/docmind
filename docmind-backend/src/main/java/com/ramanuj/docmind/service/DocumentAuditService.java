package com.ramanuj.docmind.service;

import java.util.UUID;

import com.ramanuj.docmind.dto.StructuredAuditDto;
import com.ramanuj.docmind.entity.User;

/**
 * Runs structured compliance/risk audits against user-owned documents.
 */
public interface DocumentAuditService {

	StructuredAuditDto auditDocument(UUID documentId, String focus, User user);
}