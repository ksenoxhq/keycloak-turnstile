package com.ksenox.turnstile;

import com.fasterxml.jackson.databind.JsonNode;
import org.jboss.logging.Logger;
import org.keycloak.forms.login.LoginFormsProvider;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.services.Urls;
import org.keycloak.theme.Theme;
import org.keycloak.util.JsonSerialization;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public final class TurnstileSupport {

    private static final Logger log = Logger.getLogger(TurnstileSupport.class);

    public static final String SITE_KEY = "site.key";
    public static final String SECRET_KEY = "secret";
    public static final String RESPONSE_FIELD = "cf-turnstile-response";
    public static final String ERROR_MESSAGE = "Turnstile verification failed";

    private static final String VERIFY_URL =
        "https://challenges.cloudflare.com/turnstile/v0/siteverify";

    private static final HttpClient HTTP = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build();

    private TurnstileSupport() {
    }

    public static void addScript(
        KeycloakSession session,
        RealmModel realm,
        LoginFormsProvider form,
        String siteKey
    ) {
        if (siteKey == null || siteKey.isBlank()) {
            return;
        }

        String url = Urls.themeRoot(session.getContext().getUri().getBaseUri()).getPath()
            + "/login/"
            + loginThemeName(session)
            + "/js/turnstile.js?sitekey="
            + encode(siteKey);

        form.addScript(url);
    }

    private static String loginThemeName(KeycloakSession session) {
        try {
            Theme theme = session.theme().getTheme(Theme.Type.LOGIN);
            if (theme != null && theme.getName() != null) {
                return theme.getName();
            }
        } catch (IOException e) {
            log.warn("Turnstile: could not resolve login theme", e);
        }
        return "keycloak";
    }

    public static boolean verify(String secret, String token, String remoteIp) {
        if (token == null || token.isBlank()) {
            return false;
        }

        try {
            StringBuilder body = new StringBuilder();
            body.append("secret=").append(encode(secret));
            body.append("&response=").append(encode(token));
            if (remoteIp != null && !remoteIp.isBlank()) {
                body.append("&remoteip=").append(encode(remoteIp));
            }

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(VERIFY_URL))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();

            HttpResponse<String> response =
                HTTP.send(request, HttpResponse.BodyHandlers.ofString());

            JsonNode json = JsonSerialization.mapper.readTree(response.body());
            boolean ok = json.path("success").asBoolean(false);

            if (!ok) {
                log.debugf("Turnstile rejected token: %s", json.path("error-codes"));
            }

            return ok;
        } catch (IOException e) {
            log.warn("Turnstile: could not reach Cloudflare", e);
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
