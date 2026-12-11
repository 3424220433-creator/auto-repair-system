package com.autorepair;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.TestPropertySource;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

@TestPropertySource(properties = "app.security.captcha-required=true")
class CaptchaIntegrationTest extends AbstractIntegrationTest {
    private static final Pattern SVG_TEXT_PATTERN = Pattern.compile("<text[^>]*>([A-Za-z0-9])</text>");

    @Test
    void loginEnforcesSingleUseCaptchaWhenEnabled() throws Exception {
        registerOwner("captcha_user", "OwnerPass123!");

        // Missing captcha is rejected
        api(HttpMethod.POST, "/api/auth/login", null,
                body("username", "captcha_user", "password", "OwnerPass123!"),
                HttpStatus.BAD_REQUEST);

        // Fetch captcha anonymously
        JsonNode first = api(HttpMethod.GET, "/api/auth/captcha", null, null, HttpStatus.OK);
        String firstId = first.at("/data/captchaId").asText();
        String firstImage = first.at("/data/imageBase64").asText();
        assertThat(firstId).isNotBlank();
        assertThat(firstImage).startsWith("data:image/svg+xml;base64,");
        assertThat(first.at("/data/expiresInSeconds").asLong()).isGreaterThan(0);
        String firstCode = extractCodeFromSvg(firstImage);

        // Wrong captcha fails and consumes that captchaId
        api(HttpMethod.POST, "/api/auth/login", null,
                body("username", "captcha_user", "password", "OwnerPass123!",
                        "captchaId", firstId, "captchaCode", "0000"),
                HttpStatus.BAD_REQUEST);
        api(HttpMethod.POST, "/api/auth/login", null,
                body("username", "captcha_user", "password", "OwnerPass123!",
                        "captchaId", firstId, "captchaCode", firstCode),
                HttpStatus.BAD_REQUEST);

        // Valid captcha (case-insensitive) succeeds once and cannot be reused
        JsonNode second = api(HttpMethod.GET, "/api/auth/captcha", null, null, HttpStatus.OK);
        String secondId = second.at("/data/captchaId").asText();
        String secondCode = extractCodeFromSvg(second.at("/data/imageBase64").asText());

        JsonNode loggedIn = api(HttpMethod.POST, "/api/auth/login", null,
                body("username", "captcha_user", "password", "OwnerPass123!",
                        "captchaId", secondId, "captchaCode", secondCode.toLowerCase()),
                HttpStatus.OK);
        assertThat(loggedIn.at("/data/token").asText()).isNotBlank();

        api(HttpMethod.POST, "/api/auth/login", null,
                body("username", "captcha_user", "password", "OwnerPass123!",
                        "captchaId", secondId, "captchaCode", secondCode),
                HttpStatus.BAD_REQUEST);
    }

    private String extractCodeFromSvg(String imageBase64) {
        String base64 = imageBase64.substring("data:image/svg+xml;base64,".length());
        String svg = new String(Base64.getDecoder().decode(base64), StandardCharsets.UTF_8);
        Matcher matcher = SVG_TEXT_PATTERN.matcher(svg);
        StringBuilder code = new StringBuilder();
        while (matcher.find()) {
            code.append(matcher.group(1));
        }
        assertThat(code).hasSize(4);
        return code.toString();
    }
}
