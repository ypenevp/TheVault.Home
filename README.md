# TheVault.Home

## API documentation

The [Markdown API reference](docs/api/API_Endpoints.md) is available offline.

After starting the Spring Boot server, open `/swagger-ui.html` on its configured port. The OpenAPI specification is available at `/v3/api-docs` (JSON) and `/v3/api-docs.yaml` (YAML).

To try a protected endpoint, run `POST /api/v1/auth/login` in Swagger UI, copy the `accessToken` from the response, and paste it into **Authorize**. Then use **Try it out** on the endpoint you want to call.
