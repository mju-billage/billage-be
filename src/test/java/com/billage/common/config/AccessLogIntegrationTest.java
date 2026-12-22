package com.billage.common.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.billage.auth.jwt.JwtTokenProvider;
import com.billage.support.IntegrationTest;
import com.billage.user.User;
import com.billage.user.UserRepository;

/** 접속 기록(3개월 보관) — 배포 환경에서 쓰는 형식 그대로 IP·사용자·경로가 남는지 실제 파일로 확인한다. */
@DirtiesContext
class AccessLogIntegrationTest extends IntegrationTest {

	@TempDir
	static Path logDir;

	@LocalServerPort
	int port;
	@Autowired
	JwtTokenProvider jwtTokenProvider;
	@Autowired
	UserRepository userRepository;

	@DynamicPropertySource
	static void accessLog(DynamicPropertyRegistry registry) {
		registry.add("server.tomcat.accesslog.enabled", () -> "true");
		registry.add("server.tomcat.accesslog.buffered", () -> "false");
		registry.add("BILLAGE_ACCESS_LOG_DIR", logDir::toString);
	}

	@Test
	void 로그인한_요청은_접속_IP_와_사용자_ID_가_남고_쿼리와_토큰은_남지_않는다() throws Exception {
		Long userId = userRepository.save(User.create("me@example.com", "encoded", "회원")).getId();
		String token = jwtTokenProvider.createAccessToken(userId);

		send("/api/v1/auth/me?keyword=secret", token);

		String line = awaitLine("/api/v1/auth/me");
		assertThat(line).contains("cfIp=203.0.113.7", "user=" + userId + " ", "\"GET /api/v1/auth/me\" 200")
				.doesNotContain("secret", token);
	}

	@Test
	void 로그인하지_않은_요청도_접속_IP_가_남는다() throws Exception {
		send("/api/v1/faqs", null);

		assertThat(awaitLine("/api/v1/faqs")).contains("cfIp=203.0.113.7", "user=- ");
	}

	private void send(String path, String token) throws Exception {
		HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
				.header("CF-Connecting-IP", "203.0.113.7");
		if (token != null) {
			request.header("Authorization", "Bearer " + token);
		}
		HttpClient.newHttpClient().send(request.build(), BodyHandlers.discarding());
	}

	/** 기록은 응답을 보낸 뒤에 쓰이므로 잠깐 기다린다. */
	private String awaitLine(String path) throws Exception {
		long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
		while (System.nanoTime() < deadline) {
			for (String line : readLines()) {
				if (line.contains(path)) {
					return line;
				}
			}
			Thread.sleep(50);
		}
		throw new AssertionError("접속 기록이 남지 않았다: " + path);
	}

	private List<String> readLines() throws IOException {
		try (var files = Files.list(logDir)) {
			Path file = files.filter(f -> f.getFileName().toString().matches("access\\.\\d{4}-\\d{2}-\\d{2}\\.log"))
					.findFirst().orElse(null);
			return file == null ? List.of() : Files.readAllLines(file);
		}
	}
}
