package com.knowgauge.core.service.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.model.AuditEvent;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.AuditAction;
import com.knowgauge.core.model.enums.AuditObjectType;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.port.repository.AuditEventRepository;
import com.knowgauge.core.port.repository.TenantRepository;

class AuditAspectTest {

	static class Service {

		@Audited(AuditAction.UPDATE)
		public User makeViewer(User user) {
			user.setRoles(EnumSet.of(Role.TENANT_VIEWER));
			return user;
		}

		@Audited(AuditAction.DELETE)
		public boolean delete(List<User> users, boolean deleted) {
			return deleted;
		}

		@Audited(AuditAction.UPDATE)
		public void receivesOnlyAnId(Long userId) {
		}
	}

	private final AuditEventRepository repository = mock(AuditEventRepository.class);
	private final ExecutionContext context = mock(ExecutionContext.class);
	private Service service;

	@BeforeEach
	void setUp() {
		when(context.userId()).thenReturn(OptionalLong.of(5L));
		AspectJProxyFactory factory = new AspectJProxyFactory(new Service());
		factory.addAspect(new AuditAspect(new AuditEventWriter(repository, mock(TenantRepository.class), context)));
		service = factory.getProxy();
		TransactionSynchronizationManager.setActualTransactionActive(true);
	}

	@AfterEach
	void tearDown() {
		TransactionSynchronizationManager.setActualTransactionActive(false);
	}

	@Test
	void takesTheDetailsFromTheObjectAlsoWhenTheMethodChangesIt() {
		service.makeViewer(user(7));

		assertThat(written()).singleElement().satisfies(event -> {
			assertThat(event.getActorUserId()).isEqualTo(5);
			assertThat(event.getAction()).isEqualTo(AuditAction.UPDATE);
			assertThat(event.getObjectType()).isEqualTo(AuditObjectType.USER);
			assertThat(event.getObjectId()).isEqualTo(7);
			assertThat(event.getTenantId()).isEqualTo(70);
			assertThat(event.getDetails())
					.isEqualTo(Map.of("role", Map.of("from", "TENANT_USER", "to", "TENANT_VIEWER")));
		});
	}

	@Test
	void anUpdateThatChangesNothingWritesNothing() {
		User viewer = user(7);
		viewer.setRoles(EnumSet.of(Role.TENANT_VIEWER));

		service.makeViewer(viewer);

		verify(repository, never()).appendAll(any());
	}

	@Test
	void everyObjectOfACollectionGetsAnEventUnlessTheMethodReturnsFalse() {
		service.delete(List.of(user(7), user(8)), false);
		verify(repository, never()).appendAll(any());

		service.delete(List.of(user(7), user(8)), true);

		assertThat(written()).extracting(AuditEvent::getObjectId).containsExactly(7L, 8L);
		assertThat(written()).extracting(AuditEvent::getDetails).containsOnlyNulls();
	}

	@Test
	void refusesAMethodThatCannotBeAudited() {
		assertThatThrownBy(() -> service.receivesOnlyAnId(7L)).hasMessageContaining("received no AuditedObject");

		TransactionSynchronizationManager.setActualTransactionActive(false);
		assertThatThrownBy(() -> service.makeViewer(user(7))).hasMessageContaining("without a transaction");
	}

	private List<AuditEvent> written() {
		@SuppressWarnings("unchecked")
		ArgumentCaptor<List<AuditEvent>> events = ArgumentCaptor.forClass(List.class);
		verify(repository, atLeast(1)).appendAll(events.capture());
		return events.getAllValues().stream().flatMap(List::stream).toList();
	}

	private static User user(long id) {
		return User.builder().id(id).tenantId(id * 10).roles(EnumSet.of(Role.TENANT_USER)).build();
	}
}
