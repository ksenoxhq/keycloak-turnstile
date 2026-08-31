# keycloak-turnstile

Cloudflare Turnstile bot protection for Keycloak — without forking a login theme.

Existing Turnstile plugins require you to copy Keycloak's built-in theme and patch
its FreeMarker templates, then carry those patches through every Keycloak upgrade.
This one injects the widget from a small script served as a theme resource, so the
stock theme stays untouched.

## Requirements

- Keycloak 26.x
- A Cloudflare Turnstile widget (site key + secret key)

## Install

Download `keycloak-turnstile.jar` from the releases page and drop it into
Keycloak's `providers` directory:

```
cp keycloak-turnstile.jar /opt/keycloak/providers/
/opt/keycloak/bin/kc.sh build
```

With Docker, copy the jar in during the image build and run `kc.sh build` in the
same stage.

## Configure

**1. Allow the Cloudflare frame.** Turnstile renders inside an iframe, and Keycloak
blocks third-party frames by default. In your realm, open Realm settings →
Security defenses → Headers and set Content-Security-Policy to:

```
frame-src 'self' https://challenges.cloudflare.com; frame-ancestors 'self'; object-src 'none';
```

**2. Add the step to a flow.** Authentication → Flows → duplicate `registration` →
on the registration form sub-flow, Add step → Cloudflare Turnstile → set it to
Required.

**3. Enter your keys.** Click the gear icon on the new step, fill in Site key and
Secret key, and give it an alias.

**4. Bind the flow.** Action → Bind flow → Registration flow.

## How it works

The provider implements Keycloak's `FormAction` SPI, the same one the built-in
reCAPTCHA uses.

On render, it adds a script tag pointing at a theme resource, passing the site key
as a query parameter. That script finds the form, inserts a container before the
submit button, and renders the widget explicitly through Turnstile's
`render=explicit` API.

On submit, the provider reads the `cf-turnstile-response` field and verifies it
against Cloudflare's `siteverify` endpoint, along with the visitor's IP. A failed
check returns the user to the form with an error and their input intact.

If the secret key is left empty the step passes everything through, so a
misconfiguration locks nobody out.

## Build

```
mvn clean package
```

The jar lands in `target/keycloak-turnstile.jar`.

## Licence

Apache 2.0
