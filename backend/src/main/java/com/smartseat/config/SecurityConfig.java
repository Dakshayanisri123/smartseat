package com.smartseat.config;

import com.smartseat.security.JwtAuthenticationFilter;
import com.smartseat.security.RestAccessDeniedHandler;
import com.smartseat.security.RestAuthenticationEntryPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(Customizer.withDefaults())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(authenticationEntryPoint)
                .accessDeniedHandler(accessDeniedHandler)
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers(
                    "/api/auth/**",
                    "/v3/api-docs/**",
                    "/swagger-ui/**",
                    "/swagger-ui.html",
                    "/error"
                ).permitAll()
                // Student-accessible seat & dashboard endpoints
                .requestMatchers(HttpMethod.GET, "/api/students/*/seat").hasAnyRole("STUDENT", "TEACHER")
                .requestMatchers("/api/student/**").hasAnyRole("STUDENT", "TEACHER")
                // Teacher-only management endpoints
                .requestMatchers("/api/students/**").hasRole("TEACHER")
                .requestMatchers("/api/teacher/**").hasRole("TEACHER")
                .requestMatchers(HttpMethod.POST, "/api/rooms/**").hasRole("TEACHER")
                .requestMatchers(HttpMethod.PUT, "/api/rooms/**").hasRole("TEACHER")
                .requestMatchers(HttpMethod.PATCH, "/api/rooms/**").hasRole("TEACHER")
                .requestMatchers(HttpMethod.DELETE, "/api/rooms/**").hasRole("TEACHER")
                .requestMatchers(HttpMethod.POST, "/api/exams/**").hasRole("TEACHER")
                .requestMatchers(HttpMethod.PUT, "/api/exams/**").hasRole("TEACHER")
                .requestMatchers(HttpMethod.DELETE, "/api/exams/**").hasRole("TEACHER")
                .requestMatchers(HttpMethod.POST, "/api/allocations/**").hasRole("TEACHER")
                .requestMatchers(HttpMethod.DELETE, "/api/allocations/**").hasRole("TEACHER")
                // Read-only rooms/exams/published allocations & AI chat for authenticated users
                .requestMatchers(HttpMethod.GET, "/api/rooms/**").hasAnyRole("STUDENT", "TEACHER")
                .requestMatchers(HttpMethod.GET, "/api/exams/**").hasAnyRole("STUDENT", "TEACHER")
                .requestMatchers(HttpMethod.GET, "/api/allocations/**").hasAnyRole("STUDENT", "TEACHER")
                .requestMatchers(HttpMethod.POST, "/api/ai/chat").hasAnyRole("STUDENT", "TEACHER")
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:5173", "http://127.0.0.1:5173"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "Origin", "X-Requested-With"));
        config.setExposedHeaders(List.of("Authorization"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }
}
