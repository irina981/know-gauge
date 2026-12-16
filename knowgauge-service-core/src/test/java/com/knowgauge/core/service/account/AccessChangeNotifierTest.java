package com.knowgauge.core.service.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.knowgauge.core.exception.MailDeliveryException;
import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.AccessChange;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.port.notification.AccessChangeMailer;
import com.knowgauge.core.port.notification.AccessChangeMailer.AccessChangeMail;

/** Who is emailed about a changed access, and whom the email names (KG-79). */
class AccessChangeNotifierTest {

	private static final String SUPPORT = "support@example.com";
	private static final Tenant ACME = Tenant.builder().id(7L).type(TenantType.ORGANIZATION).name("Acme").build();
	private static final Tenant PERSONAL = Tenant.builder().id(8L).type(TenantType.PERSONAL).name("Bob's").build();

	private final User ana = user(70L, 7L, "Ana", Role.TENANT_ADMIN);
	private final User bob = user(71L, 7L, "Bob", Role.TENANT_VIEWER);
	private final User appAdmin = user(90L, 9L, "Petra", Role.TENANT_ADMIN, Role.ADMIN);

	private final AccessChangeMailer mailer = mock(AccessChangeMailer.class);
	private final AccessChangeNotifier notifier = new AccessChangeNotifier(mailer, SUPPORT);

	private static User user(long id, long tenant, String name, Role... roles) {
		return User.builder().id(id).tenantId(tenant).displayName(name).email(name.toLowerCase() + "@example.com")
				.roles(Set.of(roles)).build();
	}

	@Test
	void anOrganizationsAdminIsNamedAsTheOneToAsk() {
		notifier.onAccessChanged(
				new AccessChangedEvent(AccessChange.ROLE_CHANGED, List.of(bob), ACME, Role.TENANT_VIEWER, ana));

		assertThat(sent()).containsExactly(new AccessChangeMail("bob@example.com", "Bob", AccessChange.ROLE_CHANGED,
				"Acme", TenantType.ORGANIZATION, Role.TENANT_VIEWER, "Ana", false, "ana@example.com"));
	}

	@Test
	void anApplicationAdminIsNotNamedAndSupportIsTheOneToAsk() {
		notifier.onAccessChanged(
				new AccessChangedEvent(AccessChange.DEACTIVATED, List.of(bob), PERSONAL, null, appAdmin));
		AccessChangeMail mail = sent().get(0);
		assertThat(mail.changedBy()).isNull();
		assertThat(mail.contactAddress()).isEqualTo(SUPPORT);
	}

	@Test
	void everyMemberHearsThatTheOrganizationIsDeletedTheAdminWhoDidItToo() {
		User withoutEmail = User.builder().id(72L).tenantId(7L).build();

		notifier.onAccessChanged(new AccessChangedEvent(AccessChange.TENANT_DELETED, List.of(ana, bob, withoutEmail),
				ACME, null, ana));

		List<AccessChangeMail> mails = sent();
		assertThat(mails).extracting(AccessChangeMail::to).containsExactly("ana@example.com", "bob@example.com");
		assertThat(mails).extracting(AccessChangeMail::ownChange).containsExactly(true, false);
		assertThat(mails).extracting(AccessChangeMail::contactAddress).containsExactly(SUPPORT, "ana@example.com");
	}

	@Test
	void nobodyIsToldThatTheyChangedTheirOwnRole() {
		notifier.onAccessChanged(
				new AccessChangedEvent(AccessChange.ROLE_CHANGED, List.of(ana), ACME, Role.TENANT_USER, ana));

		verify(mailer, never()).send(any());
	}

	@Test
	void aMailFailureIsOnlyLogged() {
		doThrow(new MailDeliveryException("Connection refused", null)).when(mailer).send(any());

		notifier.onAccessChanged(new AccessChangedEvent(AccessChange.REMOVED, List.of(bob), ACME, null, ana));

		verify(mailer).send(any());
	}

	@SuppressWarnings("unchecked")
	private List<AccessChangeMail> sent() {
		ArgumentCaptor<List<AccessChangeMail>> mails = ArgumentCaptor.forClass(List.class);
		verify(mailer).send(mails.capture());
		return mails.getValue();
	}
}
