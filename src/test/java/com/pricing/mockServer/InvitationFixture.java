package com.pricing.mockServer;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import com.pricing.invitation.InvitationAuthentication;
import jakarta.servlet.http.Cookie;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

public final class InvitationFixture {

	private static final String VALID_TOKEN = "A".repeat(43);
	public static final String EXPIRED_TOKEN = "B".repeat(43);

	static {
		var jdbc = new JdbcTemplate(new DriverManagerDataSource(
				"jdbc:h2:mem:mock-invitations;DB_CLOSE_DELAY=-1", "sa", ""));
		jdbc.execute("""
				create table invitations (
				    id uuid primary key,
				    token_hash varchar(64) not null unique,
				    expires_at timestamp with time zone not null
				)
				""");
		String insert = "insert into invitations (id, token_hash, expires_at) values (?, ?, ?)";
		OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
		jdbc.update(insert, UUID.randomUUID(), InvitationAuthentication.hashToken(VALID_TOKEN),
				now.plusDays(1));
		jdbc.update(insert, UUID.randomUUID(), InvitationAuthentication.hashToken(EXPIRED_TOKEN),
				now.minusDays(1));
	}

	public static Cookie invitationCookie() {
		return new Cookie(InvitationAuthentication.COOKIE_NAME, VALID_TOKEN);
	}

	private InvitationFixture() {}
}
