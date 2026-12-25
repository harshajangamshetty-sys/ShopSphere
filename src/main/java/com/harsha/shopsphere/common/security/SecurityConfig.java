package com.harsha.shopsphere.common.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity // switches on @PreAuthorize on controller and service methods
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtUserAuthenticationConverter jwtConverter,
                                                   RestAuthenticationEntryPoint entryPoint,
                                                   RestAccessDeniedHandler accessDeniedHandler)
            throws Exception {

        http
                .csrf(AbstractHttpConfigurer::disable)          // token in a header, no cookies
                .formLogin(AbstractHttpConfigurer::disable)     // no login page
                .httpBasic(AbstractHttpConfigurer::disable)     // no Basic auth
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // URL rules: checked top to bottom, FIRST MATCH WINS
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health",
                                "/api/products/**", "/api/categories/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/api/users/me").authenticated()
                        .requestMatchers("/api/users/**").hasRole("ADMIN")
                        .requestMatchers("/api/categories/**").hasRole("ADMIN")
                        .requestMatchers("/api/products/**").hasAnyRole("SELLER", "ADMIN")
                        .requestMatchers("/api/sellers/me/**").hasRole("SELLER")
                        .anyRequest().authenticated())

                // Turns on the built-in bearer-token filter, using our decoder bean
                // and our converter (which reloads the user).
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter))
                        .authenticationEntryPoint(entryPoint)      // bad or missing token -> 401 JSON
                        .accessDeniedHandler(accessDeniedHandler)) // wrong role -> 403 JSON

                // Same handlers for failures that don't involve a bearer token
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler));

        return http.build();
    }
}