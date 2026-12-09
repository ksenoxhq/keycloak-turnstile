package com.ksenox.turnstile;

import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.AuthenticationFlowError;
import org.keycloak.authentication.authenticators.browser.UsernamePasswordForm;
import org.keycloak.forms.login.LoginFormsProvider;
import org.keycloak.models.AuthenticatorConfigModel;

public class TurnstileAuthenticator extends UsernamePasswordForm {

    @Override
    protected Response challenge(
        AuthenticationFlowContext context,
        MultivaluedMap<String, String> formData
    ) {
        LoginFormsProvider forms = context.form();

        if (!formData.isEmpty()) {
            forms.setFormData(formData);
        }

        addScript(context, forms);

        return createLoginForm(forms);
    }

    @Override
    protected Response challenge(AuthenticationFlowContext context, String error, String field) {
        // context.form() returns the same provider on every call within a request,
        // so the form that the parent builds renders this script.
        addScript(context, context.form());

        return super.challenge(context, error, field);
    }

    @Override
    public void action(AuthenticationFlowContext context) {
        String secret = secret(context);

        if (secret == null || secret.isBlank()) {
            super.action(context);
            return;
        }

        MultivaluedMap<String, String> formData =
            context.getHttpRequest().getDecodedFormParameters();

        String token = formData.getFirst(TurnstileSupport.RESPONSE_FIELD);
        String remoteIp = context.getConnection().getRemoteAddr();

        if (TurnstileSupport.verify(secret, token, remoteIp)) {
            super.action(context);
            return;
        }

        formData.remove(TurnstileSupport.RESPONSE_FIELD);

        LoginFormsProvider forms = context.form()
            .setFormData(formData)
            .setError(TurnstileSupport.ERROR_MESSAGE);

        addScript(context, forms);

        context.failureChallenge(
            AuthenticationFlowError.INVALID_CREDENTIALS,
            createLoginForm(forms)
        );
    }

    private void addScript(AuthenticationFlowContext context, LoginFormsProvider forms) {
        TurnstileSupport.addScript(
            context.getSession(),
            context.getRealm(),
            forms,
            siteKey(context)
        );
    }

    private String siteKey(AuthenticationFlowContext context) {
        AuthenticatorConfigModel config = context.getAuthenticatorConfig();
        return config == null ? null : config.getConfig().get(TurnstileSupport.SITE_KEY);
    }

    private String secret(AuthenticationFlowContext context) {
        AuthenticatorConfigModel config = context.getAuthenticatorConfig();
        return config == null ? null : config.getConfig().get(TurnstileSupport.SECRET_KEY);
    }
}
