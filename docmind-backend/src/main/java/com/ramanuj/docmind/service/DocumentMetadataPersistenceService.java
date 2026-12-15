
package com.ramanuj.docmind.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.ramanuj.docmind.entity.DocumentMetadata;
import com.ramanuj.docmind.entity.DocumentStatus;
import com.ramanuj.docmind.repository.DocumentMetadataRepository;
import com.ramanuj.docmind.repository.UserRepository;
@Service
public class DocumentMetadataPersistenceService {
	private final DocumentMetadataRepository documentMetadataRepository;
	private final UserRepository userRepository;

	@Transactional
	public UUID create(String fileName, String contentType, long fileSize, Long userId) {

		DocumentMetadata metadata = DocumentMetadata.builder().filename(fileName).contentType(contentType)
				.fileSize(fileSize).status(DocumentStatus.UPLOADING).createdAt(Instant.now())
				.updatedAt(Instant.now()).user(userRepository.getReferenceById(userId)).build();
		return documentMetadataRepository.save(metadata).getId();
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void markFailed(UUID documentId, String errorMessage) {
		documentMetadataRepository.findById(documentId).ifPresent(metadata -> {
			metadata.setStatus(DocumentStatus.FAILED);
			metadata.setErrorMessage(errorMessage);
			metadata.setUpdatedAt(Instant.now());
			documentMetadataRepository.save(metadata);
		});
	}


	public DocumentMetadataPersistenceService(DocumentMetadataRepository documentMetadataRepository, UserRepository userRepository) {
		this.documentMetadataRepository = documentMetadataRepository;
		this.userRepository = userRepository;
	}
}
