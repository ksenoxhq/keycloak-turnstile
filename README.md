# keycloak-turnstile

Cloudflare Turnstile bot protection for Keycloak — without forking a login theme.

Other Turnstile providers need a copy of Keycloak's built-in theme with patched
FreeMarker templates, and the patches must be carried through every Keycloak
upgrade. This provider injects the widget from a small script served as a theme
resource, so the stock theme stays untouched.

## Requirements

- Keycloak 26.x. The provider implements internal Keycloak SPIs, which can change
  between minor versions; a release is compiled against the version set as
  `keycloak.version` in `pom.xml`.
- A Cloudflare Turnstile widget (site key + secret key)

## Install

Download `keycloak-turnstile-<version>.jar` from the releases page and copy it into
Keycloak's `providers` directory:

```
cp keycloak-turnstile-<version>.jar /opt/keycloak/providers/
/opt/keycloak/bin/kc.sh build
```

With Docker, copy the jar in during the image build and run `kc.sh build` in the
same stage.

## Configure

The provider adds two steps for Keycloak's authentication flows:

- **Cloudflare Turnstile** protects the registration form.
- **Username Password Form with Cloudflare Turnstile** protects the login form. It
  replaces the built-in Username Password Form.

Each step is set up on its own, with the site key and the secret key of a Turnstile
widget.

### Allow the Cloudflare frame

Turnstile renders inside an iframe, and Keycloak blocks third-party frames by
default. In the realm, open Realm settings → Security defenses → Headers and set
Content-Security-Policy to:

```
frame-src 'self' https://challenges.cloudflare.com; frame-ancestors 'self'; object-src 'none';
```

### Registration form

**1. Add the step to a flow.** Authentication → Flows → duplicate `registration` →
on the registration form sub-flow, Add → Add execution → Cloudflare Turnstile → set
it to Required.

**2. Enter the keys.** Click the gear icon on the new step, fill in Site key and
Secret key, and give it an alias.

**3. Bind the flow.** Action → Bind flow → Registration flow.

### Login form

**1. Replace the step in a flow.** Authentication → Flows → duplicate `browser` →
on the forms sub-flow, delete Username Password Form, then Add → Add execution →
Username Password Form with Cloudflare Turnstile → set it to Required. Drag the
new step to the top of the sub-flow, where the deleted step was: a new step lands
at the end, after the second-factor steps.

**2. Enter the keys.** Click the gear icon on the new step, fill in Site key and
Secret key, and give it an alias.

**3. Bind the flow.** Action → Bind flow → Browser flow.

The login step does not offer passkey sign-in, which the built-in Username
Password Form shows when passkeys are enabled for the realm.

## How it works

The registration step implements Keycloak's `FormAction` SPI, the same one the
built-in reCAPTCHA uses. The login step extends Keycloak's built-in username and
password authenticator and checks the Turnstile token before the credentials.

On render, a step adds a script tag pointing at a theme resource, passing the site
key as a query parameter. That script finds the form, inserts a container before
the submit button, and renders the widget explicitly through Turnstile's
`render=explicit` API.

On submit, the step reads the `cf-turnstile-response` field and verifies it
against Cloudflare's `siteverify` endpoint, along with the visitor's IP. A failed
check returns the user to the form with an error and their input intact.

If the secret key is left empty the step passes everything through, so a
misconfiguration locks nobody out.

## Build

```
mvn clean package
```

The jar lands in `target/keycloak-turnstile-<version>.jar`.

## Licence

Apache 2.0
