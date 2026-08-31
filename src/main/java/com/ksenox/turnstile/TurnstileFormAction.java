package com.ksenox.turnstile;

import com.fasterxml.jackson.databind.JsonNode;
import org.jboss.logging.Logger;
import org.keycloak.authentication.FormAction;
import org.keycloak.authentication.FormContext;
import org.keycloak.authentication.ValidationContext;
import org.keycloak.events.Errors;
import org.keycloak.forms.login.LoginFormsProvider;
import org.keycloak.models.AuthenticatorConfigModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.models.utils.FormMessage;
import org.keycloak.util.JsonSerialization;

import jakarta.ws.rs.core.MultivaluedMap;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class TurnstileFormAction implements FormAction {

    private static final Logger log = Logger.getLogger(TurnstileFormAction.class);

    private static final String VERIFY_URL =
        "https://challenges.cloudflare.com/turnstile/v0/siteverify";

    private static final String RESPONSE_FIELD = "cf-turnstile-response";

    private static final String ERROR_MESSAGE = "Turnstile verification failed";

    private final HttpClient http = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build();

    @Override
    public void buildPage(FormContext context, LoginFormsProvider form) {
        AuthenticatorConfigModel config = context.getAuthenticatorConfig();
        if (config == null) {
            return;
        }

        String siteKey = config.getConfig().get(TurnstileFormActionFactory.SITE_KEY);
        if (siteKey == null || siteKey.isBlank()) {
            return;
        }

        String base = context.getSession().getContext().getUri().getBaseUri().toString();
        String theme = context.getRealm().getLoginTheme();
        if (theme == null || theme.isBlank()) {
            theme = "keycloak";
        }

        String url = base
            + "resources/"
            + org.keycloak.common.Version.RESOURCES_VERSION
            + "/login/"
            + theme
            + "/js/turnstile.js?sitekey="
            + URLEncoder.encode(siteKey, StandardCharsets.UTF_8);

        form.addScript(url);
    }

    @Override
    public void validate(ValidationContext context) {
        AuthenticatorConfigModel config = context.getAuthenticatorConfig();
        if (config == null) {
            context.success();
            return;
        }

        String secret = config.getConfig().get(TurnstileFormActionFactory.SECRET_KEY);
        if (secret == null || secret.isBlank()) {
            log.warn("Turnstile: secret is not set, step skipped");
            context.success();
            return;
        }

        MultivaluedMap<String, String> params = context.getHttpRequest().getDecodedFormParameters();
        String token = params.getFirst(RESPONSE_FIELD);

        if (token == null || token.isBlank()) {
            reject(context, params);
            return;
        }

        String remoteIp = context.getConnection().getRemoteAddr();

        if (verify(secret, token, remoteIp)) {
            context.success();
        } else {
            reject(context, params);
        }
    }

    private boolean verify(String secret, String token, String remoteIp) {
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
                http.send(request, HttpResponse.BodyHandlers.ofString());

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

    private void reject(ValidationContext context, MultivaluedMap<String, String> params) {
        List<FormMessage> errors = new ArrayList<>();
        errors.add(new FormMessage(null, ERROR_MESSAGE));

        params.remove(RESPONSE_FIELD);

        context.error(Errors.INVALID_REGISTRATION);
        context.validationError(params, errors);
        context.excludeOtherErrors();
    }

    @Override
    public void success(FormContext context) {
    }

    @Override
    public boolean requiresUser() {
        return false;
    }

    @Override
    public boolean configuredFor(KeycloakSession session, RealmModel realm, UserModel user) {
        return true;
    }

    @Override
    public void setRequiredActions(KeycloakSession session, RealmModel realm, UserModel user) {
    }

    @Override
    public void close() {
    }
}
