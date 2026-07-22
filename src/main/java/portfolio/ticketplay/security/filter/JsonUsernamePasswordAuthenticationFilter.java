package portfolio.ticketplay.security.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.RememberMeServices;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import portfolio.ticketplay.dto.LoginDto;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;

public class JsonUsernamePasswordAuthenticationFilter extends UsernamePasswordAuthenticationFilter {

    private final AuthenticationManager authenticationManager;
    private final RememberMeServices rememberMeServices;
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();
    private final ObjectMapper mapper = new ObjectMapper();

    public JsonUsernamePasswordAuthenticationFilter(AuthenticationManager authenticationManager,
                                                    RememberMeServices rememberMeServices) {
        super(authenticationManager);
        this.authenticationManager = authenticationManager;
        this.rememberMeServices = rememberMeServices;
        setFilterProcessesUrl("/login"); // 중요 (formLogin이랑 동일하게 맞춤)
    }

    @Override
    public Authentication attemptAuthentication(HttpServletRequest request, HttpServletResponse response){

        if (request.getContentType() != null && request.getContentType().contains("application/json")) {
            try {
                LoginDto loginDto = mapper.readValue(request.getInputStream(), LoginDto.class);

                UsernamePasswordAuthenticationToken authRequest =
                        new UsernamePasswordAuthenticationToken(loginDto.getUserId(), loginDto.getPassword());

                // 🔥 rememberMe 체크 여부를 request 속성에 저장 (RememberMeServices에서 활용)
                if (loginDto.getRemember() != null && loginDto.getRemember()) {
                    request.setAttribute("remember-me", "on");
                }

                setDetails(request, authRequest);
                return authenticationManager.authenticate(authRequest);
            } catch (IOException e) {
                throw new AuthenticationServiceException("JSON 요청 파싱 실패", e);
            }
        }

        return super.attemptAuthentication(request, response);
    }

    @Override
    protected void successfulAuthentication(HttpServletRequest request,
                                            HttpServletResponse response,
                                            FilterChain chain,
                                            Authentication authResult) throws IOException, ServletException {

        // 🔥 RememberMeServices 호출 (이미 속성에 설정된 값에 따라 동작함)
        rememberMeServices.loginSuccess(request, response, authResult);

        // SecurityContext 생성 및 설정
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authResult);
        SecurityContextHolder.setContext(context);

        // 🔥 핵심: SecurityContextRepository를 통해 세션에 인증 정보 저장
        securityContextRepository.saveContext(context, request, response);

        // 응답 처리
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"result\":\"ok\"}");
    }

    @Override
    protected void unsuccessfulAuthentication(HttpServletRequest request, HttpServletResponse response, AuthenticationException failed) throws IOException, ServletException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"result\":\"fail\", \"message\":\"" + failed.getMessage() + "\"}");
    }

}
