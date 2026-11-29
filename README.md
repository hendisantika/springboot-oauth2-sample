# springboot-oauth2-sample

[![Java CI with Maven](https://github.com/hendisantika/springboot-oauth2-sample/actions/workflows/maven.yml/badge.svg)](https://github.com/hendisantika/springboot-oauth2-sample/actions/workflows/maven.yml)
[![Dependabot](https://img.shields.io/badge/dependabot-enabled-025E8C?logo=dependabot)](.github/dependabot.yml)
![Java](https://img.shields.io/badge/Java-25-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F?logo=springboot)

Sample OAuth2 setup with **Spring Boot 4** consisting of two services:

| Module                                         | Port   | Description                                                                                                            |
|------------------------------------------------|--------|------------------------------------------------------------------------------------------------------------------------|
| [`authorization-server`](authorization-server) | `8081` | OAuth2 / OpenID Connect Authorization Server (Spring Authorization Server) issuing signed JWTs + admin dashboard. |
| [`resource-server`](resource-server)           | `8083` | OAuth2 Resource Server exposing the `/product` API, protected by JWT access tokens.                                    |

```text
┌────────────┐  1. client_credentials (curl_client:user)  ┌──────────────────────┐
│   Client   │ ─────────────────────────────────────────▶ │ authorization-server │
│ (curl/app) │ ◀───────────────────────────────────────── │        :8081         │
└────────────┘           2. JWT access token            └──────────┬───────────┘
      │                                                            │ 4. JWK Set (/oauth2/jwks)
      │ 3. GET /product  (Authorization: Bearer <JWT>)  ┌──────────▼───────────┐
      └───────────────────────────────────────────────▶ │   resource-server    │
                                                        │        :8083         │
                                                        └──────────────────────┘
```

## Tech stack

- Java 25 (Temurin / Corretto)
- Spring Boot 4.2 (Spring Framework 7, Spring Security 7)
- Spring Authorization Server (bundled with Spring Security 7) – JDBC registered clients, authorizations & consents
- Spring Security OAuth2 Resource Server – JWT validation with audience check
- Spring Data JPA + MySQL (H2 for tests)
- Thymeleaf + Bootstrap 5 (WebJars) for the admin dashboard
- Maven (wrapper included), GitHub Actions, Dependabot

## Features

**Authorization server**

- Grants: `client_credentials`, `authorization_code` (+ PKCE) and `refresh_token` (OAuth 2.1; legacy `password`
  and `implicit` grants are no longer supported).
- JWT access tokens signed with an RSA key, published at `/oauth2/jwks`.
- Custom claims: `authorities` (user roles, or client roles for `client_credentials`) and `aud` (client resource IDs).
- OpenID Connect discovery at `/.well-known/openid-configuration`.
- Users stored in the `credentials` / `authority` tables, clients in `oauth2_registered_client`.
- Admin dashboard (`/`) to manage clients (role `ROLE_OAUTH_ADMIN`) and revoke your own consents.

**Resource server**

- `GET` requires scope `read`; `POST`/`PUT`/`PATCH`/`DELETE` require scope `write`.
- Only accepts tokens with audience `product_api`.
- Endpoints `/product/{id}`, `/product/search/?name=` and `/product/products` additionally require `ROLE_PRODUCT_ADMIN`.

## Prerequisites

- JDK 25
- MySQL 8+ running on `localhost:3306` (database `oauth2` is created automatically)

Quick MySQL with Docker:

```bash
docker run --name oauth2-mysql -e MYSQL_ROOT_PASSWORD=root -p 3306:3306 -d mysql:9
```

The connection can be overridden with environment variables:

| Variable          | Default                                                                  |
|-------------------|--------------------------------------------------------------------------|
| `DB_URL`          | `jdbc:mysql://localhost:3306/oauth2?createDatabaseIfNotExist=true&...`   |
| `DB_USERNAME`     | `root`                                                                   |
| `DB_PASSWORD`     | `root`                                                                   |
| `AUTH_SERVER_URL` | `http://localhost:8081` (resource server only, used to fetch the JWK Set) |

> ⚠️ Both services re-create their tables (`schema.sql` / `data.sql`) on every start. The JWT signing key is generated
> on startup too, so tokens issued before a restart of the authorization server become invalid.

## Running

```bash
# terminal 1
cd authorization-server
./mvnw spring-boot:run

# terminal 2
cd resource-server
./mvnw spring-boot:run
```

### Seed data

All seeded users and the seeded client use the password **`user`**.

| Type   | Name             | Roles / settings                                                                     |
|--------|------------------|--------------------------------------------------------------------------------------|
| User   | `oauth_admin`    | `ROLE_OAUTH_ADMIN` – can manage clients in the dashboard                             |
| User   | `resource_admin` | `ROLE_RESOURCE_ADMIN`                                                                |
| User   | `product_admin`  | `ROLE_PRODUCT_ADMIN`                                                                 |
| Client | `curl_client`    | grant `client_credentials`, scopes `read,write`, role `ROLE_PRODUCT_ADMIN`, audience `product_api` |

## Usage

### 1. Get an access token

```bash
curl -s -u curl_client:user \
  -d grant_type=client_credentials \
  -d "scope=read write" \
  http://localhost:8081/oauth2/token
```

```json
{
  "access_token": "eyJraWQiOiJ...",
  "scope": "read write",
  "token_type": "Bearer",
  "expires_in": 7199
}
```

### 2. Call the resource server

```bash
TOKEN=$(curl -s -u curl_client:user -d grant_type=client_credentials -d "scope=read write" \
  http://localhost:8081/oauth2/token | jq -r .access_token)

curl -H "Authorization: Bearer $TOKEN" http://localhost:8083/product
curl -H "Authorization: Bearer $TOKEN" http://localhost:8083/product/2
curl -H "Authorization: Bearer $TOKEN" "http://localhost:8083/product/search/?name=product_1"
```

```json
[
  { "id": 1, "name": "product_1", "available": false, "version": 0 },
  { "id": 2, "name": "product_2", "available": true, "version": 0 }
]
```

Without a valid token the resource server answers `401 Unauthorized`; with a token that lacks the required scope or
role it answers `403 Forbidden`.

### 3. Admin dashboard

Open <http://localhost:8081>, sign in as `oauth_admin` / `user` and manage the registered clients (add, edit,
delete). Custom client settings:

- **Authorities** – roles put into the `authorities` claim for the `client_credentials` grant.
- **Resource IDs** – values put into the `aud` claim (the resource server expects `product_api`).

### Useful endpoints

| Endpoint                                          | Description                |
|---------------------------------------------------|----------------------------|
| `POST /oauth2/token`                              | Token endpoint             |
| `GET  /oauth2/authorize`                          | Authorization endpoint     |
| `GET  /oauth2/jwks`                               | Public signing keys        |
| `POST /oauth2/introspect` / `POST /oauth2/revoke` | Token introspection/revoke |
| `GET  /.well-known/openid-configuration`          | OIDC discovery             |

## Testing

Tests run against an in-memory H2 database, no MySQL required:

```bash
(cd authorization-server && ./mvnw verify)
(cd resource-server && ./mvnw verify)
```

## CI/CD & dependency updates

- **GitHub Actions** ([`maven.yml`](.github/workflows/maven.yml)) builds and tests each module in a matrix on JDK 25,
  uploads the Surefire reports and submits the Maven dependency graph on pushes to `master`.
- **Dependabot** ([`dependabot.yml`](.github/dependabot.yml)) checks Maven dependencies daily and GitHub Actions
  weekly. Updates are grouped (Spring Boot, Spring, database drivers, WebJars, Maven plugins, minor & patch) and use
  conventional commit messages (`chore(deps): …`, `ci(deps): …`).

## Author

**Hendi Santika**

- Email: hendisantika@gmail.com
- Telegram: [@hendisantika34](https://t.me/hendisantika34)
- Link: [s.id/hendisantika](https://s.id/hendisantika)
