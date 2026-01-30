package com.iprody.inquiry.config;

import com.iprody.inquiry.config.util.AuthoritiesConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@Profile("!test")
public class SecurityConfiguration {

    @Bean
    public SecurityFilterChain securityFilterChain(final HttpSecurity http)
            throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .oauth2ResourceServer(
                        resourceServer ->
                                resourceServer.jwt(
                                        jwtConfigurer -> jwtConfigurer
                                                .jwtAuthenticationConverter(
                                                        keyCloackConverter())
                                )
                )
                .authorizeHttpRequests(authorizeRequests ->
                        authorizeRequests
                                .requestMatchers(
                                        "/swagger-ui.html",
                                        "/swagger-ui/**",
                                        "/v3/api-docs/**",
                                        "/api-docs/**",
                                       "/swagger-resources/**",
                                        "/actuator/health"
                                ).permitAll()
//                                .requestMatchers("/api/inquiry/**")
//                                .hasAnyRole("MANAGER", "TEACHER", "ADMIN")
                                .anyRequest()
                                .permitAll())
                           //     .authenticated())
                .sessionManagement(
                        session ->
                        session.sessionCreationPolicy(
                        SessionCreationPolicy.STATELESS))
                .build();
    }

    private Converter<Jwt, ? extends AbstractAuthenticationToken>
    keyCloackConverter() {
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(
                new AuthoritiesConverter()
        );
        return converter;
    }
}
