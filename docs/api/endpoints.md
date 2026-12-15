# TheVault Home API v1 and Render deployment

This document describes the implemented `/api/v1` routes and a current, free-tier Render deployment path for this Spring Boot service and PostgreSQL. It is based on the source inventory and official Render/Spring documentation reviewed on 2026-11-09. Free Render resources are suitable for demos and testing, not production: the free database expires after 30 days, and the web service has cold starts and an ephemeral filesystem.

## API conventions

- Base URL: `https://<service>.onrender.com` in Render, or the local server URL.
- JSON requests use `Content-Type: application/json`; uploads use `multipart/form-data`.
- JWT-protected routes require `Authorization: Bearer <access-token>`.
- Register, login, refresh, and logout are anonymous-permitted. Every other route requires an accepted JWT, even when no controller method has an explicit role annotation.
- Successful paginated responses are Spring Data `Page<T>` objects. Clients can supply Spring `page`, `size`, and `sort` query parameters. The defaults below are `@PageableDefault` values; the controllers do not define a custom maximum page size or sort whitelist.
- Common error objects are `GeneralErrorResponse { status, error, message, timestamp, path }` and validation `ValidationErrorResponse { status, error, message, fieldErrors, timestamp, path }`. Exact messages are service/framework dependent.

## Authentication

| Method and full path | Auth / role | Parameters and body | Validation | Success response | Implemented errors |
|---|---|---|---|---|---|
| `POST /api/v1/auth/register` | Anonymous; no role | JSON `{ username, password }` | `username` nonblank, 2–30 chars; `password` nonblank, 8–20 chars | **201 Created**, empty body; `Location: /api/v1/auth/login` | 400 validation; 409 duplicate username; 500 unexpected |
| `POST /api/v1/auth/login` | Anonymous; no role | JSON `{ username, password }` | Both fields nonblank | **200 OK**; `{ accessToken, refreshToken }` | 400 validation; 401 bad credentials; 500 unexpected |
| `POST /api/v1/auth/refresh` | Anonymous; no role | JSON `{ refreshToken }` | No effective field constraint | **200 OK**; `{ accessToken, refreshToken }` | 401 invalid refresh token; 404 user missing; 500 unexpected |
| `POST /api/v1/auth/logout` | Anonymous; no role | JSON `{ refreshToken }` | No effective field constraint | **204 No Content** | 500 service/runtime failure; the access token is not inspected |
| `GET /api/v1/auth/me` | JWT required; any role | None | — | **200 OK**; `{ id, username }` | 401 unauthenticated; 404 user missing |
| `GET /api/v1/auth/users` | JWT required; **ADMIN** | None | — | **200 OK**; `Page<UserDetailsResponse>` where each item is `{ id, username }` | 401 unauthenticated; 403 non-admin |

`GET /api/v1/auth/users` defaults to `size=20`, `sort=id` ascending.

## Homes and membership

| Method and full path | Auth / role | Parameters and body | Validation | Success response | Implemented errors |
|---|---|---|---|---|---|
| `POST /api/v1/homes` | JWT; authenticated user | JSON `{ name }` | Nonblank, 1–35 chars | **201 Created**; `{ id, name, ownerUsername, totalSizeInBytes, maxSizeInBytes }`; `Location: /api/v1/homes/{id}` | 400 validation; 404 owner missing |
| `GET /api/v1/homes/{homeId}` | JWT; owner/member | Path `homeId: Long` | — | **200 OK**; `HomeResponse` | 403 no access; 404 home missing |
| `GET /api/v1/homes/my` | JWT; authenticated user | None | — | **200 OK**; `Page<HomeResponse>` | 401 unauthenticated |
| `PATCH /api/v1/homes/{homeId}` | JWT; owner | Path `homeId: Long`; JSON `{ name }` | Nonblank, 1–35 chars | **200 OK**; `HomeResponse` | 400 validation; 403 non-owner; 404 home missing |
| `PATCH /api/v1/homes/{homeId}/storage` | JWT; **ADMIN** | Path `homeId: Long`; JSON `{ newStorage }` | `newStorage` required and >= 0 | **200 OK**; `HomeResponse` | 400 validation; 403 non-admin; 404 home missing |
| `DELETE /api/v1/homes/{homeId}` | JWT; owner | Path `homeId: Long` | — | **204 No Content** | 403 non-owner; 404 home missing; 500 file/runtime failure |
| `POST /api/v1/homes/{homeId}/members` | JWT; owner | Path `homeId: Long`; JSON `{ username }` | Username nonblank | **204 No Content** | 400 validation; 403 non-owner or owner-add; 404 home/user/member missing; 409 membership conflict |
| `DELETE /api/v1/homes/{homeId}/members` | JWT; owner | Path `homeId: Long`; JSON `{ username }` | Username nonblank | **204 No Content** | 400 validation; 403 non-owner or owner-kick; 404 home/user/member missing |
| `GET /api/v1/homes/{homeId}/members` | JWT; owner/member | Path `homeId: Long` | — | **200 OK**; `Page<UserDetailsResponse>` | 403 no access; 404 home missing |
| `PATCH /api/v1/homes/{homeId}/owner` | JWT; current owner | Path `homeId: Long`; JSON `{ username }` | Username nonblank | **204 No Content** | 400 validation; 403 non-owner; 404 home/user missing |

`GET /api/v1/homes/my` defaults to `size=10`, `sort=id` ascending. `GET /api/v1/homes/{homeId}/members` defaults to `size=10`, `sort=id` ascending. The storage endpoint is guarded by `hasRole('ADMIN')`; service code does not add an owner check, so an authenticated admin can update the supplied home ID.

## Media

| Method and full path | Auth / role | Parameters and body | Validation | Success response | Implemented errors |
|---|---|---|---|---|---|
| `POST /api/v1/media/{homeId}` | JWT; owner/member upload access | Path `homeId: Long`; required multipart part `file: MultipartFile` | No DTO validation; multipart binding and configured upload limits still apply | **201 Created**; `{ id, mimeType, path, sizeInBytes, createdAt }` | 403 no access or quota; 404 home/user missing; 500 I/O/runtime |
| `DELETE /api/v1/media/{mediaId}` | JWT; owner/member access | Path `mediaId: Long` | — | **204 No Content** | 403 no access; 404 media/user missing; 500 file/runtime |
| `GET /api/v1/media/{homeId}` | JWT; owner/member view access | Path `homeId: Long` | — | **200 OK**; `Page<MediaResponse>` | 403 no access; 404 home/user missing |
| `GET /api/v1/media/{homeId}/images` | JWT; owner/member view access | Path `homeId: Long` | — | **200 OK**; `Page<MediaResponse>` filtered to MIME prefix `image/` | 403 no access; 404 home/user missing |
| `GET /api/v1/media/{homeId}/docs` | JWT; owner/member view access | Path `homeId: Long` | — | **200 OK**; `Page<MediaResponse>` filtered to MIME prefix `application/` | 403 no access; 404 home/user missing |

Media list routes default to `size=20`, `sort=id` descending. The upload route requires the request part name `file`; malformed multipart requests, missing parts, unsupported media types, and path conversion failures may be handled by Spring outside the custom error mappings.

## Albums

| Method and full path | Auth / role | Parameters and body | Validation | Success response | Implemented errors |
|---|---|---|---|---|---|
| `POST /api/v1/albums/{homeId}` | JWT; owner/member home access | Path `homeId: Long`; JSON `{ name }` | Nonblank, 1–50 chars | **201 Created**; `{ id, name, home: HomeResponse }`; `Location: /api/v1/albums/{id}` | 400 validation; 403 no access; 404 home/user missing |
| `GET /api/v1/albums/{albumId}` | JWT; owner/member album-home access | Path `albumId: Long` | — | **200 OK**; `AlbumResponse` | 403 no access; 404 album/user missing |
| `GET /api/v1/albums/{homeId}/home` | JWT; owner/member home access | Path `homeId: Long` | — | **200 OK**; `Page<AlbumResponse>` | 403 no access; 404 home/user missing |
| `GET /api/v1/albums/{albumId}/media` | JWT; owner/member album-home access | Path `albumId: Long` | — | **200 OK**; `Page<AlbumImageResponse>`; each item `{ id, media: MediaResponse }` | 403 no access; 404 album/user missing |
| `DELETE /api/v1/albums/{albumId}` | JWT; home owner | Path `albumId: Long` | — | **204 No Content** | 403 non-owner; 404 album/user missing |
| `POST /api/v1/albums/{albumId}/media/{mediaId}` | JWT; owner/member album-home access | Path `albumId`, `mediaId: Long` | — | **204 No Content** | 400 non-image or media from another home; 403 no access; 404 album/media/user missing |
| `DELETE /api/v1/albums/{albumId}/media/{mediaId}` | JWT; owner/member album-home access | Path `albumId`, `mediaId: Long` | — | **204 No Content** | 403 no access; 404 album/media/user missing |

`GET /api/v1/albums/{homeId}/home` defaults to `size=20`, `sort=name` ascending. Album media listing defaults to `size=20`, `sort=id` ascending.

## Notes

| Method and full path | Auth / role | Parameters and body | Validation | Success response | Implemented errors |
|---|---|---|---|---|---|
| `POST /api/v1/notes/{homeId}` | JWT; owner/member home access | Path `homeId: Long`; JSON `{ title, content }` | `title` nonblank, max 50 chars; `content` unconstrained | **201 Created**; `{ id, title, content, createdAt, isPublic }`; `Location: /api/v1/notes/{id}` | 400 validation; 403 no access; 404 home/user missing |
| `GET /api/v1/notes/{noteId}` | JWT; writer/owner/member as applicable | Path `noteId: Long` | — | **200 OK**; `NoteResponse` | 403 access denied/private note; 404 note/user missing |
| `PATCH /api/v1/notes/{noteId}` | JWT; writer only | Path `noteId: Long`; JSON `{ title, content }` | `title` nonblank; `content` unconstrained | **200 OK**; `NoteResponse` | 400 validation; 403 non-writer; 404 note/user missing |
| `PATCH /api/v1/notes/{noteId}/visibility` | JWT; writer only | Path `noteId: Long`; JSON `{ isPublic }` | No effective validation annotation on `isPublic` | **200 OK**; `NoteResponse` | 403 non-writer; 404 note/user missing |
| `DELETE /api/v1/notes/{noteId}` | JWT; home owner/member | Path `noteId: Long` | — | **204 No Content** | 403 no home access; 404 note/user missing |
| `GET /api/v1/notes/home/{homeId}` | JWT; owner/member home access | Path `homeId: Long` | — | **200 OK**; `Page<NoteResponse>` of public home notes | 403 no access; 404 home/user missing |
| `GET /api/v1/notes` | JWT; current writer | None | — | **200 OK**; `Page<NoteResponse>` | 404 current user missing |

Notes list routes default to `size=20`, `sort=id` ascending. `GET /api/v1/notes/{noteId}` applies private-note visibility rules; being authenticated alone does not guarantee access.

## Response and routing caveats

`Page<T>` serialization is framework-generated rather than a project-specific DTO, so clients should tolerate standard Spring Data paging metadata. Literal routes such as `/homes/my`, `/media/{homeId}/images`, `/albums/{homeId}/home`, and `/notes/home/{homeId}` are distinct from the single-ID routes even though the variable mapping appears earlier in source. Use the exact paths above. The only explicit method-level role guards are the admin user list and admin storage update; most authorization is enforced in services through owner/member/writer checks. Global 400/401/403/404/409/500 handlers exist, but generic binding failures can have framework-generated details.

# Free Render deployment

## What the free plan means now

Render documents Free instances for testing, hobby projects, and previews, not production. The relevant current limits are:

- A Free web service spins down after 15 minutes without inbound traffic and normally takes about a minute to start on the next request. It consumes workspace Free instance hours only while running; the allowance is 750 hours per workspace per calendar month and resets monthly. Exhaustion suspends Free web services until the next month.
- Free web services have an ephemeral filesystem. Uploaded files, generated files, and local SQLite data can disappear on restart, redeploy, or spin-down. Persistent disks are unavailable on Free web services. Do not promise permanent free file storage; keep durable metadata in PostgreSQL and use external object storage for durable binary files.
- Free PostgreSQL is disposable demo infrastructure: each Free database expires 30 days after creation. Pricing currently lists the Free database at $0/month with 256 MB RAM, less than one CPU, and 100 connections. Initial storage is 1 GB or a multiple of 5 GB; exceeding the storage limit suspends the database. Re-check the dashboard and official pricing before deployment because plan details change.
- Keep the web service and database in the same Render region and use private/internal networking. Current listed regions are Oregon, Ohio, Virginia, Frankfurt, and Singapore; regions cannot be changed in place.
- Free services can also be affected by workspace outbound-bandwidth and build-pipeline-minute limits. Monitor the Render Dashboard and do not assume unused allowances roll over.

Official references: [Deploy for Free](https://render.com/docs/free), [Pricing](https://render.com/pricing), [Regions](https://render.com/docs/regions), and [Create and Connect to Render Postgres](https://render.com/docs/postgresql-creating-connecting).

## Recommended architecture

Create one Render **PostgreSQL** database and one Docker-based **Web Service** in the same region. The repository already contains `server/Dockerfile`, which uses Eclipse Temurin 25, the Gradle wrapper, `bootJar`, and a Temurin 25 JRE runtime. Docker is preferable here because Render does not list Java among its native runtimes and the Dockerfile pins the Java/build boundary.

The current application configuration is important: `application.properties` currently uses `server.port=${SPRING_PORT}`, while the Dockerfile documents `EXPOSE 7070`. Render supplies a `PORT` environment variable for web services. The robust project configuration is to change the application property to `server.port=${PORT:7070}` (and retain `EXPOSE 7070` as the local/default documentation), then deploy. If you do not change the repository, explicitly set `SPRING_PORT` to the port configured for the Render service and verify it with a real health request; do not assume `EXPOSE 7070` alone makes Spring listen on Render's injected port. The service must bind on `0.0.0.0`, not only loopback.

## Pre-deployment checklist

- [ ] Push the current repository and confirm `server/Dockerfile` builds locally.
- [ ] Decide whether to update `server.port` to `${PORT:7070}`; this is recommended for Render.
- [ ] Add a fast unauthenticated health route. The repository currently has no Actuator dependency or health endpoint; add Actuator and expose only health, or add an equivalent public `/health` endpoint before configuring Render health checks.
- [ ] Confirm the chosen health route is permitted by Spring Security and returns 2xx after PostgreSQL/Flyway are ready.
- [ ] Create Free PostgreSQL and record its creation date; plan export/recreation before the 30-day expiry.
- [ ] Create the Web Service in the same region, choose Docker, and use the repository's `server/Dockerfile` with `server` as its Docker build context if Render asks for a root directory.
- [ ] Keep uploads out of the web-service filesystem or accept that Free restarts/redeploys delete them.
- [ ] Prepare secrets and database values without committing them.

## Step-by-step Render setup

### 1. Create PostgreSQL

In Render, choose **New → PostgreSQL**, select the Free plan and the same region you will use for the web service, and choose the smallest suitable storage. Record the expiry date. In the database **Connect** panel, copy the internal connection details, username, password, host, port, and database name. Use the internal URL for a same-region service; the external URL is for connections from outside Render and is unnecessary for this deployment.

### 2. Create the Docker Web Service

Choose **New → Web Service**, connect the Git repository, select the same region, and choose **Docker**. Set the Dockerfile path to `server/Dockerfile` and the Docker build context/root directory to `server` if the dashboard requests it. The Dockerfile runs `./gradlew --no-daemon bootJar`, copies the resulting jar into the Java 25 runtime image, runs as a non-root `spring` user, and starts `app.jar`. Do not add a conflicting Java start command for Docker mode. Render's Docker documentation covers building from a repository Dockerfile: [Docker on Render](https://render.com/docs/docker).

### 3. Configure environment variables

Add these in the Render Web Service environment settings, not Git. Use Render's internal Postgres values and adapt the URL to the JDBC format expected by Spring:

| Variable | Value |
|---|---|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://<internal-host>:<port>/<database>`; use the internal Render connection information |
| `SPRING_DATASOURCE_USERNAME` | PostgreSQL username from the Connect panel |
| `SPRING_DATASOURCE_PASSWORD` | PostgreSQL password from the Connect panel |
| `JWT_SECRET_KEY` | A strong, unique secret; never use the example/template value |
| `FILES_STORAGE_PATH` | A writable path such as `/app/files`, with the explicit understanding that Free storage is ephemeral |
| `MAX_FILE_SIZE` | The intended Spring multipart limit, for example `10MB` |
| `MAX_REQUEST_SIZE` | The intended Spring multipart request limit, for example `20MB` |
| `PORT` | Normally injected by Render; do not hard-code it unless the service configuration requires it |
| `SPRING_PORT` | Only needed with the repository's current `${SPRING_PORT}` property; set it consistently with the Render service port if that property is not changed |

Render supports environment-variable groups and secret files, but the normal path here is ordinary service environment variables. Do not log or commit credentials, a Render URL, or `.env` files. Official reference: [Environment Variables](https://render.com/docs/configure-environment-variables).

### 4. Flyway and startup ordering

The repository enables Flyway at Spring startup with `classpath:db/migration`, sets `baseline-on-migrate=true`, `baseline-version=0`, and sets Hibernate `ddl-auto=validate`. On a new Render database, the application should run the versioned migrations before Hibernate validates the schema. Watch the first deploy logs for Flyway success and then Hibernate startup. Run migrations from one application instance only; do not add a competing schema-generation command. If the database already contains an unmanaged schema, review the baseline behavior before relying on it.

Render also supports a Blueprint `preDeployCommand`, but this project already performs Flyway through Spring Boot startup. Do not introduce a separate migration job unless the deployment design deliberately changes and prevents concurrent migrations.

### 5. Configure and verify health checks

Render health checks can use a configured HTTP path and treat 2xx/3xx as healthy; a TCP check only proves that a port accepts a connection. Add a quick public endpoint, preferably Spring Actuator with only `health` exposed, and configure the Render health-check path to `/actuator/health` (or the exact public `/health` route you implement). Permit it anonymously in security. Keep it fast; if it checks PostgreSQL, use a bounded/simple connectivity check. Do not use a protected route such as `/api/v1/auth/me` as the health path.

After deployment, call:

```bash
curl -i https://<service>.onrender.com/actuator/health
```

Expect HTTP 200 and an `UP` result after the database and migrations are ready. Then smoke-test registration/login and one authenticated read. A Free service may show a cold-start/loading delay after idle; that is expected. References: [Render Health Checks](https://render.com/docs/health-checks), [Spring Actuator health](https://docs.spring.io/spring-boot/reference/actuator/endpoints.html).

## Troubleshooting

| Symptom | Likely cause and remedy |
|---|---|
| Deploy builds but Render reports no open port | Spring is listening on `SPRING_PORT`/7070 while Render expects its injected `PORT`, or it is bound to loopback. Change to `server.port=${PORT:7070}` and bind on `0.0.0.0`; confirm the container port and health path. |
| Container exits during startup with datasource errors | The URL is external/wrong-region, not JDBC-formatted, or credentials are wrong. Use the same-region internal Render Postgres URL and verify all three `SPRING_DATASOURCE_*` variables. |
| Flyway fails or Hibernate reports missing tables | Read the migration error first; ensure the database is reachable, migrations are present in the image, and no competing schema-generation process is running. |
| Health check returns 401/403 | The endpoint is behind JWT security. Permit the exact health path anonymously and expose only health details needed for the probe. |
| Uploads disappear | This is expected on a Free web service after restart, redeploy, or spin-down. Move durable binaries to external object storage; PostgreSQL should hold metadata, not a promise of free local disk. |
| Service is slow on the first request | Free web services spin down after 15 minutes and cold-start. Retry after startup; do not treat the loading page as an API response contract. |
| Database stops working after weeks | Free PostgreSQL expires after 30 days. Export disposable demo data and recreate/migrate before expiry; upgrade if data must persist. |
| Service is suspended | Check Free instance hours, outbound bandwidth, build-pipeline usage, database storage, and workspace billing/spend settings in the Render Dashboard. |

## Cleanup and deletion

For a disposable deployment, export any data you need first. In Render, delete the Web Service and then delete the PostgreSQL database from their respective settings pages; verify the database is no longer needed because deletion removes the demo data. Remove unused environment groups and secret files, and check the workspace Dashboard for remaining services, build usage, bandwidth, and billing settings. Do not leave an expired or unused Free database expecting indefinite retention.

## Official references

- [Render Deploy for Free](https://render.com/docs/free)
- [Render Web Services](https://render.com/docs/web-services)
- [Render Docker Deploys](https://render.com/docs/docker)
- [Render PostgreSQL: Creating and Connecting](https://render.com/docs/postgresql-creating-connecting)
- [Render Environment Variables](https://render.com/docs/configure-environment-variables)
- [Render Health Checks](https://render.com/docs/health-checks)
- [Render Regions](https://render.com/docs/regions)
- [Render Blueprint Specification](https://render.com/docs/blueprint-spec)
- [Spring Boot Dockerfiles](https://docs.spring.io/spring-boot/reference/packaging/container-images/dockerfiles.html)
- [Spring Boot SQL databases](https://docs.spring.io/spring-boot/reference/data/sql.html)
- [Spring Boot database initialization and Flyway](https://docs.spring.io/spring-boot/how-to/data-initialization.html)
- [Spring Boot Actuator endpoints](https://docs.spring.io/spring-boot/reference/actuator/endpoints.html)

