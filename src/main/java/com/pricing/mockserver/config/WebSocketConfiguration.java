package com.pricing.mockServer.config;

import com.pricing.mockServer.transactionProcessor.TransactionWebSocketHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration(proxyBeanMethods = false)
@EnableWebSocket
public class WebSocketConfiguration implements WebSocketConfigurer {

	private final TransactionWebSocketHandler transactionWebSocketHandler;
	private final String dashboardOrigin;

	public WebSocketConfiguration(TransactionWebSocketHandler transactionWebSocketHandler,
			@Value("${dashboard.origin:http://localhost:5173}") String dashboardOrigin) {
		this.transactionWebSocketHandler = transactionWebSocketHandler;
		this.dashboardOrigin = dashboardOrigin;
	}

	@Override
	public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
		registry.addHandler(transactionWebSocketHandler, "/api/v1/mock/txn/batches")
				.setAllowedOrigins(dashboardOrigin)
				.setAllowedOriginPatterns("http://localhost:*", "http://127.0.0.1:*");
	}
}
