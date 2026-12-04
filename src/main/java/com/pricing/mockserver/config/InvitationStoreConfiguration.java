package com.pricing.mockServer.config;

import com.pricing.invitation.InvitationAuthentication;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;

@Configuration(proxyBeanMethods = false)
class InvitationStoreConfiguration {

	@Bean(defaultCandidate = false)
	@ConfigurationProperties("invitation-store.datasource")
	DataSourceProperties invitationDataSourceProperties() {
		return new DataSourceProperties();
	}

	@Bean(defaultCandidate = false)
	HikariDataSource invitationDataSource(
			@Qualifier("invitationDataSourceProperties") DataSourceProperties properties) {
		HikariDataSource dataSource = properties.initializeDataSourceBuilder()
				.type(HikariDataSource.class).build();
		dataSource.setReadOnly(true);
		return dataSource;
	}

	@Bean
	InvitationAuthentication invitationAuthentication(
			@Qualifier("invitationDataSource") HikariDataSource dataSource) {
		return new InvitationAuthentication(JdbcClient.create(dataSource));
	}
}
