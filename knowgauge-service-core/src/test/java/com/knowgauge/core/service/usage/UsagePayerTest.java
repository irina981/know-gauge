package com.knowgauge.core.service.usage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.OptionalLong;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.model.Document;
import com.knowgauge.core.model.User;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.service.content.ContentScope;

/** Who pays for processing a document (ADR022): never a library. */
class UsagePayerTest {

	private static final long LIBRARY = 1L;
	private static final long TENANT = 7L;
	private static final long UPLOADER = 11L;

	private final ContentScope scope = mock(ContentScope.class);
	private final UserRepository users = mock(UserRepository.class);
	private final ExecutionContext context = mock(ExecutionContext.class);
	private final UsagePayer payer = new UsagePayer(scope, users, context);

	@BeforeEach
	void setUp() {
		when(scope.isLibrary(LIBRARY)).thenReturn(true);
	}

	@Test
	void aTenantPaysForItsOwnDocument() {
		asJobIn(TENANT);

		assertThat(payer.forDocument(document(TENANT, UPLOADER))).contains(TENANT);
	}

	@Test
	void theSignedInUsersTenantPaysForALibraryDocument() {
		when(context.tenantId()).thenReturn(TENANT);
		when(context.userId()).thenReturn(OptionalLong.of(3));

		assertThat(payer.forDocument(document(LIBRARY, UPLOADER))).contains(TENANT);
	}

	@Test
	void theUploadersTenantPaysWhenAJobProcessesALibraryDocument() {
		asJobIn(LIBRARY);
		when(users.findById(UPLOADER)).thenReturn(Optional.of(User.builder().id(UPLOADER).tenantId(8L).build()));

		assertThat(payer.forDocument(document(LIBRARY, UPLOADER))).contains(8L);
	}

	@Test
	void nobodyPaysForALibraryDocumentWithoutAUser() {
		asJobIn(LIBRARY);
		when(users.findById(ExecutionContext.SYSTEM_USER_ID))
				.thenReturn(Optional.of(User.builder().id(ExecutionContext.SYSTEM_USER_ID).build()));

		assertThat(payer.forDocument(document(LIBRARY, ExecutionContext.SYSTEM_USER_ID))).isEmpty();
		assertThat(payer.forDocument(document(LIBRARY, null))).isEmpty();
		// Deleted users are not found.
		assertThat(payer.forDocument(document(LIBRARY, UPLOADER))).isEmpty();
	}

	private void asJobIn(long tenantId) {
		when(context.tenantId()).thenReturn(tenantId);
		when(context.userId()).thenReturn(OptionalLong.of(ExecutionContext.SYSTEM_USER_ID));
	}

	private static Document document(Long tenantId, Long createdBy) {
		return Document.builder().id(5L).tenantId(tenantId).createdBy(createdBy).build();
	}
}
