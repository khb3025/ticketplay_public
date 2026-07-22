package portfolio.ticketplay.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import portfolio.ticketplay.security.filter.JwtAuthenticationFilter;
import portfolio.ticketplay.security.jwt.CustomUserDetailsService;
import portfolio.ticketplay.security.jwt.JwtProvider;

@Configuration
@EnableWebSecurity
public class WebConfig {

    // ─────────────────────────────────────────────────────────────────────
    // [현재 활성] JWT + Redis 기반 Stateless 인증
    // - AccessToken: Authorization: Bearer {token} 헤더
    // - RefreshToken: httpOnly 쿠키 (refreshToken, deviceId)
    // - 세션/CSRF 완전 비활성화
    // ─────────────────────────────────────────────────────────────────────
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtAuthenticationFilter jwtAuthenticationFilter) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/webjars/**", "/css/**", "/js/**", "/images/**").permitAll()
                        .requestMatchers("/user/login.do", "/user/signup.do").permitAll()
                        // 브라우저용 - 인증 없이 허용
                        .requestMatchers("/auth/login", "/auth/refresh").permitAll()
                        // B2B/Postman용 - 인증 없이 허용
                        .requestMatchers("/api/auth/login", "/api/auth/refresh", "/api/work/main", "/api/user/myreservation").permitAll()
                        .requestMatchers(HttpMethod.GET,"/api/work/**" ).permitAll()
                        // 그 외 /api/** 는 JWT 인증 필요
                        .requestMatchers("/user/**", "/work/detail.do").authenticated()
                        .requestMatchers("/api/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/**").permitAll()
                        .anyRequest().authenticated()
                )
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, e) -> {
                            if (request.getRequestURI().startsWith("/api/")) {
                                // AUTH_ERROR attribute로 구체적인 원인 메시지 반환
                                String authError = (String) request.getAttribute("AUTH_ERROR");
                                String message = switch (authError != null ? authError : "") {
                                    case "ACCESS_TOKEN_EXPIRED"  -> "AccessToken이 만료되었습니다. /api/auth/refresh로 재발급하세요.";
                                    case "REFRESH_TOKEN_EXPIRED" -> "RefreshToken이 만료되었습니다. 재로그인이 필요합니다.";
                                    case "ACCESS_TOKEN_MISSING"  -> "로그인이 필요합니다.";
                                    default                      -> "인증이 필요합니다.";
                                };
                                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                                response.setContentType("application/json;charset=UTF-8");
                                response.getWriter().write(
                                        "{\"status\":\"fail\",\"message\":\"" + message + "\"}"
                                );
                            } else {
                                // 일반 페이지 요청 → 로그인 페이지 리다이렉트
                                response.sendRedirect("/user/login.do");
                            }
                        })
                )
                // JWT 필터를 UsernamePasswordAuthenticationFilter 앞에 배치
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter(JwtProvider jwtProvider,
                                                           CustomUserDetailsService userDetailsService) {
        return new JwtAuthenticationFilter(jwtProvider, userDetailsService);
    }

    // ─────────────────────────────────────────────────────────────────────
    // [주석처리됨] 세션(CSRF) 기반 로그인 방식
    // ─────────────────────────────────────────────────────────────────────
    /*
    @Value("${security.remember-me.key}")
    private String rememberMeKey;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   AuthenticationManager authenticationManager,
                                                   RememberMeServices rememberMeServices) throws Exception {

        JsonUsernamePasswordAuthenticationFilter jsonFilter =
                new JsonUsernamePasswordAuthenticationFilter(authenticationManager, rememberMeServices);
        jsonFilter.setFilterProcessesUrl("/login");
        jsonFilter.setUsernameParameter("userId");
        jsonFilter.setPasswordParameter("password");

        http
                .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/webjars/**", "/css/**", "/js/**", "/images/**").permitAll()
                        .requestMatchers("/user/**").permitAll()
                        .requestMatchers("/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/user/signup.do").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/**").permitAll()
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/user/login.do")
                        .loginProcessingUrl("/login")
                        .usernameParameter("userId")
                        .passwordParameter("password")
                        .successHandler((request, response, authentication) -> {
                            response.setStatus(HttpServletResponse.SC_OK);
                            response.setContentType("application/json;charset=UTF-8");
                            response.getWriter().write("{\"result\":\"ok\"}");
                            response.getWriter().flush();
                        })
                )
                .addFilterBefore(jsonFilter, UsernamePasswordAuthenticationFilter.class)
                .rememberMe(remember -> remember
                        .rememberMeServices(rememberMeServices)
                        .tokenValiditySeconds(60 * 60 * 24 * 7)
                        .key(rememberMeKey)
                )
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                );

        return http.build();
    }

    @Bean
    public RememberMeServices rememberMeServices(UserDetailsService userDetailsService) {
        TokenBasedRememberMeServices services =
                new TokenBasedRememberMeServices(rememberMeKey, userDetailsService) {
                    @Override
                    protected boolean rememberMeRequested(HttpServletRequest request, String parameter) {
                        if (super.rememberMeRequested(request, parameter)) {
                            return true;
                        }
                        Object rememberAttribute = request.getAttribute(parameter);
                        if (rememberAttribute != null) {
                            return "on".equals(rememberAttribute.toString()) || Boolean.TRUE.equals(rememberAttribute);
                        }
                        return false;
                    }
                };
        services.setParameter("remember-me");
        return services;
    }
    */

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

}
