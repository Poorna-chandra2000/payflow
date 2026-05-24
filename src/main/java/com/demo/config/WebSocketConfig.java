package com.demo.config;

import com.demo.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.socket.server.support.DefaultHandshakeHandler;
import org.springframework.web.util.UriComponentsBuilder;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    // add this in RedisConfig.java instead to avoid circular dependency
//    // RedisTemplate bean for storing per-user notification history
//    @Bean
//    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
//            RedisTemplate<String, Object> template = new RedisTemplate<>();
//            template.setConnectionFactory(factory);
//
//            template.setKeySerializer(new StringRedisSerializer());
//            template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
//
//            return template;
//    }



    private final JwtUtil jwtUtil;

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // Simple in-memory broker; swap for RabbitMQ/Redis in production
//        registry.enableSimpleBroker("/topic", "/user");
        registry.enableSimpleBroker("/topic", "/queue");
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");  // enables per-user channels
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*")
                .addInterceptors(new JwtHandshakeInterceptor(jwtUtil))
                .setHandshakeHandler(new UserPrincipalHandshakeHandler())
                .withSockJS();
    }

    // ─── JWT Handshake Interceptor ────────────────────────────────────────────

    /**
     * Runs before WS connection is established.
     * Validates JWT from query param and injects username as session attribute.
     * Client connects like: ws://localhost:8080/ws?token=<JWT>
     */
    static class JwtHandshakeInterceptor implements HandshakeInterceptor {

        private final JwtUtil jwtUtil;

        JwtHandshakeInterceptor(JwtUtil jwtUtil) {
            this.jwtUtil = jwtUtil;
        }

        @Override
        public boolean beforeHandshake(ServerHttpRequest request,
                                       ServerHttpResponse response,
                                       WebSocketHandler wsHandler,
                                       Map<String, Object> attributes) {

            String query = request.getURI().getQuery();
            String token = UriComponentsBuilder.fromUriString("?" + (query != null ? query : ""))
                    .build()
                    .getQueryParams()
                    .getFirst("token");

            if (token != null && jwtUtil.isValid(token)) {
                String username = jwtUtil.extractUsername(token);
                List<String> roles = jwtUtil.extractRoles(token);
                attributes.put("username", username);
                attributes.put("roles", roles);
                log.info("WS handshake approved for user: {}", username);
                return true;
            }

            log.warn("WS handshake rejected - invalid or missing JWT");
            return false;
        }

        @Override
        public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Exception exception) {}
    }

    // ─── Custom Principal from session attributes ─────────────────────────────

    /**
     * Sets the Principal (identity) of the WS session from the username
     * stored by the interceptor above. Spring uses this for /user/** routing.
     */
    static class UserPrincipalHandshakeHandler extends DefaultHandshakeHandler {
        @Override
        protected Principal determineUser(ServerHttpRequest request,
                                          WebSocketHandler wsHandler,
                                          Map<String, Object> attributes) {
            String username = (String) attributes.get("username");
            if (username == null) return null;

            @SuppressWarnings("unchecked")
            List<String> roles = (List<String>) attributes.getOrDefault("roles", List.of());

            return new UsernamePasswordAuthenticationToken(
                    username, null,
                    roles.stream().map(SimpleGrantedAuthority::new).collect(Collectors.toList())
            );
        }
    }
}
