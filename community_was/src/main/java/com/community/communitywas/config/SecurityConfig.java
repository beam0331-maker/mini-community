package com.community.communitywas.config;

import com.community.communitywas.common.web.ContentTypeFilter;
import com.community.communitywas.security.CustomAccessDeniedHandler;
import com.community.communitywas.security.CustomAuthenticationEntryPoint;
import com.community.communitywas.security.jwt.JwtAuthenticationFilter;
import com.community.communitywas.security.ratelimit.RateLimitFilter;
import jakarta.servlet.Filter;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * 개발 가이드 v9.0 0장#1 - Stateless(세션 미사용) + JWT 인증.
 * 9.3 - 상태 변경 요청은 ContentTypeFilter로 먼저 걸러내고, 9.2 Rate Limiting, 그다음 JWT 인증 순으로 필터를 통과시킨다.
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final AppProperties appProperties;
    private final ContentTypeFilter contentTypeFilter;
    private final RateLimitFilter rateLimitFilter;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final CustomAuthenticationEntryPoint authenticationEntryPoint;
    private final CustomAccessDeniedHandler accessDeniedHandler;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/auth/signup", "/api/auth/login", "/api/auth/refresh").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/posts", "/api/posts/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health/**", "/actuator/info").permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(rateLimitFilter, JwtAuthenticationFilter.class)
                .addFilterBefore(contentTypeFilter, RateLimitFilter.class);

        return http.build();
    }

    /**
     * ContentTypeFilter/RateLimitFilter/JwtAuthenticationFilter는 @Component이자 OncePerRequestFilter이므로
     * Spring Boot가 기본적으로 이들을 서블릿 컨테이너의 전역 필터로도 자동 등록한다. 위 filterChain()에서
     * addFilterBefore로 Security 체인에 이미 넣었으므로, 전역 자동 등록은 꺼서 요청마다 두 번 실행되는 것을
     * 막는다(특히 RateLimitFilter가 두 번 실행되면 허용 요청 수가 절반으로 줄어드는 버그가 생긴다).
     */
    @Bean
    public FilterRegistrationBean<Filter> disableContentTypeFilterGlobalRegistration(ContentTypeFilter filter) {
        return disabledRegistration(filter);
    }

    @Bean
    public FilterRegistrationBean<Filter> disableRateLimitFilterGlobalRegistration(RateLimitFilter filter) {
        return disabledRegistration(filter);
    }

    @Bean
    public FilterRegistrationBean<Filter> disableJwtAuthenticationFilterGlobalRegistration(JwtAuthenticationFilter filter) {
        return disabledRegistration(filter);
    }

    private FilterRegistrationBean<Filter> disabledRegistration(Filter filter) {
        FilterRegistrationBean<Filter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(appProperties.cors().allowedOrigins());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Content-Type", "Idempotency-Key"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
