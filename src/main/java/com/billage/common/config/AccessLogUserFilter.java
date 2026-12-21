package com.billage.common.config;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 접속 기록에 남길 사용자 ID 를 요청 속성에 적어 둔다.
 * 톰캣이 접속 기록을 쓰는 시점에는 시큐리티 컨텍스트가 이미 비워져 있어 직접 읽을 수 없다.
 */
class AccessLogUserFilter extends OncePerRequestFilter {

	/** application.yml 의 server.tomcat.accesslog.pattern 이 같은 이름으로 읽는다. */
	static final String USER_ID_ATTRIBUTE = "billage.accessLogUserId";

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication instanceof JwtAuthenticationToken) {
			request.setAttribute(USER_ID_ATTRIBUTE, authentication.getName());
		}
		chain.doFilter(request, response);
	}
}
