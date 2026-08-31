package com.ksenox.turnstile;

import org.keycloak.Config;
import org.keycloak.authentication.Authenticator;
import org.keycloak.authentication.AuthenticatorFactory;
import org.keycloak.models.AuthenticationExecutionModel.Requirement;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;
import org.keycloak.provider.ProviderConfigProperty;

import java.util.List;

public class TurnstileAuthenticatorFactory implements AuthenticatorFactory {

    public static final String PROVIDER_ID = "ksenox-turnstile-login";

    private static final TurnstileAuthenticator SINGLETON = new TurnstileAuthenticator();

    private static final Requirement[] REQUIREMENT_CHOICES = {
        Requirement.REQUIRED
    };

    @Override
    public String getId() {
        return PROVIDER_ID;
    }

    @Override
    public String getDisplayType() {
        return "Username Password Form with Cloudflare Turnstile";
    }

    @Override
    public String getHelpText() {
        return "Username and password form guarded by Cloudflare Turnstile. "
            + "Replaces the built-in username password form.";
    }

    @Override
    public String getReferenceCategory() {
        return "turnstile";
    }

    @Override
    public boolean isConfigurable() {
        return true;
    }

    @Override
    public Requirement[] getRequirementChoices() {
        return REQUIREMENT_CHOICES;
    }

    @Override
    public boolean isUserSetupAllowed() {
        return false;
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        ProviderConfigProperty siteKey = new ProviderConfigProperty();
        siteKey.setName(TurnstileSupport.SITE_KEY);
        siteKey.setLabel("Site key");
        siteKey.setHelpText("Public site key from the Cloudflare Turnstile dashboard.");
        siteKey.setType(ProviderConfigProperty.STRING_TYPE);

        ProviderConfigProperty secret = new ProviderConfigProperty();
        secret.setName(TurnstileSupport.SECRET_KEY);
        secret.setLabel("Secret key");
        secret.setHelpText("Secret key used for server-side token verification.");
        secret.setType(ProviderConfigProperty.PASSWORD);
        secret.setSecret(true);

        return List.of(siteKey, secret);
    }

    @Override
    public Authenticator create(KeycloakSession session) {
        return SINGLETON;
    }

    @Override
    public void init(Config.Scope config) {
    }

    @Override
    public void postInit(KeycloakSessionFactory factory) {
    }

    @Override
    public void close() {
    }
}
