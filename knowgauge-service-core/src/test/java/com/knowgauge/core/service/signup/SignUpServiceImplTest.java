package com.knowgauge.core.service.signup;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.knowgauge.core.exception.IdentityProviderException;
import com.knowgauge.core.exception.SignUpLimitReachedException;
import com.knowgauge.core.model.TenantInvitation;
import com.knowgauge.core.port.identity.IdentityProvider;
import com.knowgauge.core.port.repository.TenantInvitationRepository;
import com.knowgauge.core.service.invitation.InvitationProperties;

/** Creating an account (ADR018). */
class SignUpServiceImplTest {

	private final IdentityProvider identityProvider = mock(IdentityProvider.class);
	private final TenantInvitationRepository invitations = mock(TenantInvitationRepository.class);
	private final SignUpProperties properties = new SignUpProperties();

	@BeforeEach
	void setUp() {
		when(identityProvider.isEnabled()).thenReturn(true);
		when(invitations.findOldestPendingByEmail(anyString())).thenReturn(Optional.empty());
		when(invitations.findOldestPendingByEmail("ana@example.com")).thenReturn(Optional.of(new TenantInvitation()));
	}

	private SignUpServiceImpl service() {
		return new SignUpServiceImpl(identityProvider, invitations, properties, new InvitationProperties(), Runnable::run,
				Clock.systemUTC());
	}

	private void verifyEmails(int count) {
		verify(identityProvider, times(count)).createAndInvite(any(), any(), any(), any());
	}

	@Test
	void createsAnInvitedUserWhenInvitedOnly() {
		properties.setInvitedOnly(true);
		service().signUp(" Ana@Example.com ", " Ana  Marija ", "O'Neil-Petrović", "1.2.3.4");

		verify(identityProvider).createAndInvite("ana@example.com", "Ana Marija", "O'Neil-Petrović",
				"http://localhost:5173/sign-up/complete");
	}

	@Test
	void invitedOnlyIgnoresAnUninvitedEmailWithoutSayingSo() {
		properties.setInvitedOnly(true);
		assertThatCode(() -> service().signUp("eve@example.com", "Eve", "Adams", "1.2.3.4")).doesNotThrowAnyException();

		verifyEmails(0);
	}

	@Test
	void anyoneMaySignUpByDefault() {
		service().signUp("eve@example.com", "Eve", "Adams", "1.2.3.4");

		verify(identityProvider).createAndInvite(eq("eve@example.com"), any(), any(), any());
		verify(invitations, never()).findOldestPendingByEmail(any());
	}

	@Test
	void limitsEmailsPerRecipientSilentlyAndRequestsPerAddress() {
		properties.setMaxEmailsPerRecipientPerHour(2);
		properties.setMaxPerAddressPerHour(3);
		SignUpServiceImpl service = service();
		for (int i = 0; i < 3; i++) {
			service.signUp("ana@example.com", "Ana", "Petrovic", "1.2.3.4");
		}

		verifyEmails(2);
		assertThatThrownBy(() -> service.signUp("ana@example.com", "Ana", "Petrovic", "1.2.3.4"))
				.isInstanceOf(SignUpLimitReachedException.class);
		assertThatCode(() -> service.signUp("ana@example.com", "Ana", "Petrovic", "5.6.7.8")).doesNotThrowAnyException();
	}

	@Test
	void aFailingProviderIsNotVisibleToTheCaller() {
		when(identityProvider.createAndInvite(any(), any(), any(), any())).thenThrow(new IdentityProviderException("down"));

		assertThatCode(() -> service().signUp("ana@example.com", "Ana", "Petrovic", "1.2.3.4"))
				.doesNotThrowAnyException();
	}

	@Test
	void refusesInvalidNamesAndEmails() {
		SignUpServiceImpl service = service();

		assertThatThrownBy(() -> service.signUp("ana@example.com", "<b>Ana</b>", "Petrovic", "a"))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> service.signUp("ana@example.com", "Ana", "http://evil.example", "a"))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> service.signUp("not an email", "Ana", "Petrovic", "a"))
				.isInstanceOf(IllegalArgumentException.class);
		verifyEmails(0);
	}

	@Test
	void isOffWithoutAProvider() {
		when(identityProvider.isEnabled()).thenReturn(false);

		assertThatThrownBy(() -> service().signUp("ana@example.com", "Ana", "Petrovic", "a"))
				.isInstanceOf(IdentityProviderException.class);
	}
}
