package com.familyleague.config;

import com.familyleague.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthFilter;
    private final UserDetailsService userDetailsService;

    private static final String[] PUBLIC_PATHS = {
            "/v1/auth/**",
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/actuator/health"
    };

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_PATHS).permitAll()
                        // ── Specific sub-paths first (before any /** wildcards) ──────────────
                        // Match predictions — USER role
                        .requestMatchers(HttpMethod.POST, "/v1/matches/*/predictions").hasRole("USER")
                        .requestMatchers(HttpMethod.PUT,  "/v1/matches/*/predictions").hasRole("USER")
                        .requestMatchers(HttpMethod.GET,  "/v1/matches/*/predictions/me").authenticated()
                        .requestMatchers(HttpMethod.GET,  "/v1/matches/*/predictions").authenticated()
                        // Match results — ADMIN write, authenticated read
                        .requestMatchers(HttpMethod.POST, "/v1/matches/*/results").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT,  "/v1/matches/*/results").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET,  "/v1/matches/*/results").authenticated()
                        // League predictions — USER role
                        .requestMatchers(HttpMethod.POST, "/v1/seasons/*/league-predictions").hasRole("USER")
                        .requestMatchers(HttpMethod.PUT,  "/v1/seasons/*/league-predictions").hasRole("USER")
                        .requestMatchers(HttpMethod.GET,  "/v1/seasons/*/league-predictions/me").authenticated()
                        .requestMatchers(HttpMethod.GET,  "/v1/seasons/*/league-predictions").authenticated()
                        // Leaderboard and scores — authenticated
                        .requestMatchers(HttpMethod.GET, "/v1/seasons/*/leaderboard").authenticated()
                        .requestMatchers(HttpMethod.GET, "/v1/seasons/*/scores/**").authenticated()
                        // ── Wildcard rules follow ──────────────────────────────────────────
                        // Users
                        .requestMatchers(HttpMethod.POST, "/v1/users").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/v1/users/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/v1/users").hasRole("ADMIN")
                        // Leagues
                        .requestMatchers(HttpMethod.GET, "/v1/leagues/**").authenticated()
                        .requestMatchers(HttpMethod.POST, "/v1/leagues/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/v1/leagues/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/v1/leagues/**").hasRole("ADMIN")
                        // Seasons
                        .requestMatchers(HttpMethod.GET, "/v1/seasons/**").authenticated()
                        .requestMatchers(HttpMethod.POST, "/v1/seasons/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/v1/seasons/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/v1/seasons/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/v1/seasons/**").hasRole("ADMIN")
                        // Teams
                        .requestMatchers(HttpMethod.GET, "/v1/teams/**").authenticated()
                        .requestMatchers(HttpMethod.POST, "/v1/teams/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/v1/teams/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/v1/teams/**").hasRole("ADMIN")
                        // Players
                        .requestMatchers(HttpMethod.GET, "/v1/players/**").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/v1/players/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/v1/players/**").hasRole("ADMIN")
                        // Matches
                        .requestMatchers(HttpMethod.GET, "/v1/matches/**").authenticated()
                        .requestMatchers(HttpMethod.POST, "/v1/matches/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/v1/matches/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/v1/matches/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/v1/matches/**").hasRole("ADMIN")
                        // Admin
                        .requestMatchers("/v1/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
