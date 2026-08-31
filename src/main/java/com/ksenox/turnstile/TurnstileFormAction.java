package com.ksenox.turnstile;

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

import jakarta.ws.rs.core.MultivaluedMap;
import java.util.ArrayList;
import java.util.List;

public class TurnstileFormAction implements FormAction {

    @Override
    public void buildPage(FormContext context, LoginFormsProvider form) {
        AuthenticatorConfigModel config = context.getAuthenticatorConfig();
        if (config == null) {
            return;
        }

        TurnstileSupport.addScript(
            context.getSession(),
            context.getRealm(),
            form,
            config.getConfig().get(TurnstileSupport.SITE_KEY)
        );
    }

    @Override
    public void validate(ValidationContext context) {
        AuthenticatorConfigModel config = context.getAuthenticatorConfig();
        if (config == null) {
            context.success();
            return;
        }

        String secret = config.getConfig().get(TurnstileSupport.SECRET_KEY);
        if (secret == null || secret.isBlank()) {
            context.success();
            return;
        }

        MultivaluedMap<String, String> params =
            context.getHttpRequest().getDecodedFormParameters();

        String token = params.getFirst(TurnstileSupport.RESPONSE_FIELD);
        String remoteIp = context.getConnection().getRemoteAddr();

        if (TurnstileSupport.verify(secret, token, remoteIp)) {
            context.success();
            return;
        }

        List<FormMessage> errors = new ArrayList<>();
        errors.add(new FormMessage(null, TurnstileSupport.ERROR_MESSAGE));

        params.remove(TurnstileSupport.RESPONSE_FIELD);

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
