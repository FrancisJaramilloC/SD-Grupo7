package com.bully.config;

import com.bully.controller.ElectionWebSocketHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final ElectionWebSocketHandler electionWebSocketHandler;

    public WebSocketConfig(ElectionWebSocketHandler electionWebSocketHandler) {
        this.electionWebSocketHandler = electionWebSocketHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(electionWebSocketHandler, "/ws/election")
                .setAllowedOrigins("*");
    }
}
