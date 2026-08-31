package com.ksenox.turnstile;

import org.keycloak.Config;
import org.keycloak.authentication.FormAction;
import org.keycloak.authentication.FormActionFactory;
import org.keycloak.models.AuthenticationExecutionModel.Requirement;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;
import org.keycloak.provider.ProviderConfigProperty;

import java.util.List;

public class TurnstileFormActionFactory implements FormActionFactory {

    public static final String PROVIDER_ID = "ksenox-turnstile";

    public static final String SITE_KEY = "site.key";
    public static final String SECRET_KEY = "secret";

    private static final Requirement[] REQUIREMENT_CHOICES = {
        Requirement.REQUIRED,
        Requirement.DISABLED
    };

    @Override
    public String getId() {
        return PROVIDER_ID;
    }

    @Override
    public String getDisplayType() {
        return "Cloudflare Turnstile";
    }

    @Override
    public String getHelpText() {
        return "Protects the form with Cloudflare Turnstile. No theme fork required.";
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
        siteKey.setName(SITE_KEY);
        siteKey.setLabel("Site key");
        siteKey.setHelpText("Public site key from the Cloudflare Turnstile dashboard.");
        siteKey.setType(ProviderConfigProperty.STRING_TYPE);

        ProviderConfigProperty secret = new ProviderConfigProperty();
        secret.setName(SECRET_KEY);
        secret.setLabel("Secret key");
        secret.setHelpText("Secret key used for server-side token verification.");
        secret.setType(ProviderConfigProperty.PASSWORD);
        secret.setSecret(true);

        return List.of(siteKey, secret);
    }

    @Override
    public FormAction create(KeycloakSession session) {
        return new TurnstileFormAction();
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
