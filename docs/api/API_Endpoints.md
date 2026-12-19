# TheVault.Home — API Endpoints

REST API reference for the TheVault.Home Spring Boot backend.

**OpenAPI documentation** · [Swagger UI](http://127.0.0.1:7070/swagger-ui.html) · [OpenAPI JSON](http://127.0.0.1:7070/v3/api-docs) · [OpenAPI YAML](http://127.0.0.1:7070/v3/api-docs.yaml)

## General Conventions

**Quick links** · [Auth](#auth-module) · [Homes](#homes-module) · [Media](#media-module) · [Albums](#albums-module) · [Notes](#notes-module)

### Host & Port

`http://127.0.0.1:7070`

Port configured by `SPRING_PORT` in `.env`.

### API Base Path

`/api/v1`

Append the full endpoint path to the host to form the request URL.

- JSON requests and responses use `application/json`. File uploads use `multipart/form-data`.
- Dates use `YYYY-MM-DD` and timestamps use ISO 8601.
- Required fields are those necessary for a successful request.
- Example IDs, usernames, tokens, file paths and other values illustrate the request and response structures.

### Roles

| Role | Permissions |
|---|---|
| `USER` | Registered users can create homes and access resources according to ownership, membership and note authorship. |
| `ADMIN` | Can list registered users and change the storage quota of any home. Resource-level access rules also apply to administrators where enforced. |

### Authentication

- Send `Authorization: Bearer <access-token>` for every operation marked **JWT Required? = Yes**.
- Registration, login, refresh and logout accept requests without an access token.
- Access tokens expire after one hour. Refresh token lifetime is configured through `REFRESH_EXPIRES_DAYS`.
- Home owner, home member and note author are resource-level permissions. `None` in the Required Role column indicates an operation without an additional role or resource-specific permission requirement.
- The server resolves the authenticated user's ID from the token. The common authorization header applies to all JWT-protected operations.

### Pagination

Paginated operations return a Spring Data `Page<T>` containing `content`, paging metadata and sort information. Page indexes start at zero. Each operation specifies its default page size and sorting.

### Error Responses

General errors use `GeneralErrorResponse`. Validation errors use `ValidationErrorResponse`, which includes the same fields and `fieldErrors`.

| Field | Type | Description |
|---|---|---|
| `status` | Integer | HTTP response status. |
| `error` | String | Error category. |
| `message` | String | Error message. |
| `timestamp` | Instant | Error timestamp in ISO 8601 format. |
| `path` | String | Request path. |
| `fieldErrors` | Object (String → String) | Validation messages by field, present in validation errors. |


---

## Auth Module

Manages registration, login, refresh tokens and user information.

**Base URL** `/api/v1/auth`

### Endpoints Overview

| Method | Full Endpoint URL | Description | Success Status |
|---|---|---|---|
| POST | `/api/v1/auth/register` | Register a user. | `201 Created` |
| POST | `/api/v1/auth/login` | Authenticate and issue access and refresh tokens. | `200 OK` |
| POST | `/api/v1/auth/refresh` | Rotate the refresh token and issue a new access token. | `200 OK` |
| POST | `/api/v1/auth/logout` | Revoke a refresh token. | `204 No Content` |
| GET | `/api/v1/auth/me` | Get the authenticated user's ID and username. | `200 OK` |
| GET | `/api/v1/auth/users` | List registered users. | `200 OK` |

### Endpoint Details

| Method | Full Endpoint URL | JWT Required? | Required Role | Paginated? |
|---|---|---|---|---|
| POST | `/api/v1/auth/register` | No | None | No |
| POST | `/api/v1/auth/login` | No | None | No |
| POST | `/api/v1/auth/refresh` | No | None | No |
| POST | `/api/v1/auth/logout` | No | None | No |
| GET | `/api/v1/auth/me` | Yes | None | No |
| GET | `/api/v1/auth/users` | Yes | `ADMIN` | Yes |

### Endpoint Parameters & Examples

#### POST `/api/v1/auth/register`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `username` | Body | String | Yes | Nonblank username, 2–30 characters; must be unique. |
| `password` | Body | String | Yes | Nonblank password, 8–20 characters. |

The new account has role `USER`. The response includes a `Location` header with `/api/v1/auth/login`.

**Request format**

```json
{"username": "alex", "password": "ExamplePass123"}
```

**Response format**

Empty

#### POST `/api/v1/auth/login`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `username` | Body | String | Yes | Nonblank username. |
| `password` | Body | String | Yes | Nonblank password. |

A successful login replaces the user's existing refresh token, if present.

**Request format**

```json
{"username": "alex", "password": "ExamplePass123"}
```

**Response format**

```json
{"accessToken": "<access-token>", "refreshToken": "11111111-1111-4111-8111-111111111111"}
```

#### POST `/api/v1/auth/refresh`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `refreshToken` | Body | String | Yes | Existing, unexpired refresh token; the service checks its validity. |

A refresh token is required for success. The request DTO has no field-level validation constraint.

**Request format**

```json
{"refreshToken": "11111111-1111-4111-8111-111111111111"}
```

**Response format**

```json
{"accessToken": "<new-access-token>", "refreshToken": "22222222-2222-4222-8222-222222222222"}
```

#### POST `/api/v1/auth/logout`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `refreshToken` | Body | String | Yes | Existing refresh token to revoke. |

The existing access token remains valid until its expiration. The request DTO has no field-level validation constraint.

**Request format**

```json
{"refreshToken": "22222222-2222-4222-8222-222222222222"}
```

**Response format**

Empty

#### GET `/api/v1/auth/me`

**Request format**

Empty

**Response format**

```json
{"id": 1, "username": "alex"}
```

#### GET `/api/v1/auth/users`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `page` | Query | Integer | No | Zero-based page index, defaults to `0`. |
| `size` | Query | Integer | No | Results per page, defaults to `20`. |
| `sort` | Query | String (repeatable) | No | Sort property and direction, defaults to `id,asc`. |

**Request format**

Empty

**Response format**

```json
{
  "content": [{"id": 1, "username": "alex"}],
  "empty": false,
  "first": true,
  "last": true,
  "number": 0,
  "numberOfElements": 1,
  "pageable": {
    "offset": 0,
    "pageNumber": 0,
    "pageSize": 20,
    "paged": true,
    "sort": {"empty": false, "sorted": true, "unsorted": false},
    "unpaged": false
  },
  "size": 20,
  "sort": {"empty": false, "sorted": true, "unsorted": false},
  "totalElements": 1,
  "totalPages": 1
}
```

---

## Homes Module

Manages shared homes, their memberships, ownership and storage quotas.

**Base URL** `/api/v1/homes`

### Endpoints Overview

| Method | Full Endpoint URL | Description | Success Status |
|---|---|---|---|
| POST | `/api/v1/homes` | Create a home owned by the authenticated user. | `201 Created` |
| GET | `/api/v1/homes/{homeId}` | Get a home's details and storage information. | `200 OK` |
| GET | `/api/v1/homes/my` | List homes owned or joined by the authenticated user. | `200 OK` |
| PATCH | `/api/v1/homes/{homeId}` | Rename a home. | `200 OK` |
| PATCH | `/api/v1/homes/{homeId}/storage` | Update a home's maximum storage quota. | `200 OK` |
| DELETE | `/api/v1/homes/{homeId}` | Delete a home and its associated resources. | `204 No Content` |
| POST | `/api/v1/homes/{homeId}/members` | Add an existing user to a home. | `204 No Content` |
| DELETE | `/api/v1/homes/{homeId}/members` | Remove a member from a home. | `204 No Content` |
| GET | `/api/v1/homes/{homeId}/members` | List the membership records of a home. | `200 OK` |
| PATCH | `/api/v1/homes/{homeId}/owner` | Transfer home ownership to an existing user. | `204 No Content` |

### Endpoint Details

| Method | Full Endpoint URL | JWT Required? | Required Role | Paginated? |
|---|---|---|---|---|
| POST | `/api/v1/homes` | Yes | None | No |
| GET | `/api/v1/homes/{homeId}` | Yes | Home owner or member | No |
| GET | `/api/v1/homes/my` | Yes | None | Yes |
| PATCH | `/api/v1/homes/{homeId}` | Yes | Home owner | No |
| PATCH | `/api/v1/homes/{homeId}/storage` | Yes | `ADMIN` | No |
| DELETE | `/api/v1/homes/{homeId}` | Yes | Home owner | No |
| POST | `/api/v1/homes/{homeId}/members` | Yes | Home owner | No |
| DELETE | `/api/v1/homes/{homeId}/members` | Yes | Home owner | No |
| GET | `/api/v1/homes/{homeId}/members` | Yes | Home owner or member | Yes |
| PATCH | `/api/v1/homes/{homeId}/owner` | Yes | Home owner | No |

### Endpoint Parameters & Examples

#### POST `/api/v1/homes`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `name` | Body | String | Yes | Nonblank home name, 1–35 characters; unique across homes. |

New homes start with zero used bytes and a quota of 5,000,000,000 bytes. The `Location` header points to the new home.

**Request format**

```json
{"name": "Family home"}
```

**Response format**

```json
{
  "id": 1,
  "name": "Family home",
  "ownerUsername": "alex",
  "totalSizeInBytes": 0,
  "maxSizeInBytes": 5000000000
}
```

#### GET `/api/v1/homes/{homeId}`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `homeId` | Path | Long | Yes | Home ID. |

**Request format**

Empty

**Response format**

```json
{
  "id": 1,
  "name": "Family home",
  "ownerUsername": "alex",
  "totalSizeInBytes": 0,
  "maxSizeInBytes": 5000000000
}
```

#### GET `/api/v1/homes/my`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `page` | Query | Integer | No | Zero-based page index, defaults to `0`. |
| `size` | Query | Integer | No | Results per page, defaults to `10`. |
| `sort` | Query | String (repeatable) | No | Sort property and direction, defaults to `id,asc`. |

**Request format**

Empty

**Response format**

```json
{
  "content": [
    {
      "id": 1,
      "name": "Family home",
      "ownerUsername": "alex",
      "totalSizeInBytes": 0,
      "maxSizeInBytes": 5000000000
    }
  ],
  "empty": false,
  "first": true,
  "last": true,
  "number": 0,
  "numberOfElements": 1,
  "pageable": {
    "offset": 0,
    "pageNumber": 0,
    "pageSize": 10,
    "paged": true,
    "sort": {"empty": false, "sorted": true, "unsorted": false},
    "unpaged": false
  },
  "size": 10,
  "sort": {"empty": false, "sorted": true, "unsorted": false},
  "totalElements": 1,
  "totalPages": 1
}
```

#### PATCH `/api/v1/homes/{homeId}`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `homeId` | Path | Long | Yes | Home ID. |
| `name` | Body | String | Yes | Nonblank home name, 1–35 characters; unique across homes. |

**Request format**

```json
{"name": "New family home"}
```

**Response format**

```json
{
  "id": 1,
  "name": "New family home",
  "ownerUsername": "alex",
  "totalSizeInBytes": 0,
  "maxSizeInBytes": 5000000000
}
```

#### PATCH `/api/v1/homes/{homeId}/storage`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `homeId` | Path | Long | Yes | Home ID. |
| `newStorage` | Body | Long | Yes | New quota in bytes, greater than or equal to zero. |

An administrator can update the quota of the specified home.

**Request format**

```json
{"newStorage": 10000000000}
```

**Response format**

```json
{
  "id": 1,
  "name": "Family home",
  "ownerUsername": "alex",
  "totalSizeInBytes": 0,
  "maxSizeInBytes": 10000000000
}
```

#### DELETE `/api/v1/homes/{homeId}`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `homeId` | Path | Long | Yes | Home ID. |

**Request format**

Empty

**Response format**

Empty

#### POST `/api/v1/homes/{homeId}/members`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `homeId` | Path | Long | Yes | Home ID. |
| `username` | Body | String | Yes | Existing username, nonblank. |

The target user must differ from the home owner and must be new to the membership list.

**Request format**

```json
{"username": "sam"}
```

**Response format**

Empty

#### DELETE `/api/v1/homes/{homeId}/members`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `homeId` | Path | Long | Yes | Home ID. |
| `username` | Body | String | Yes | Existing username, nonblank. |

The target user must have a membership record and must differ from the home owner.

**Request format**

```json
{"username": "sam"}
```

**Response format**

Empty

#### GET `/api/v1/homes/{homeId}/members`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `homeId` | Path | Long | Yes | Home ID. |
| `page` | Query | Integer | No | Zero-based page index, defaults to `0`. |
| `size` | Query | Integer | No | Results per page, defaults to `10`. |
| `sort` | Query | String (repeatable) | No | Sort property and direction, defaults to `id,asc`. |

**Request format**

Empty

**Response format**

```json
{
  "content": [{"id": 2, "username": "sam"}],
  "empty": false,
  "first": true,
  "last": true,
  "number": 0,
  "numberOfElements": 1,
  "pageable": {
    "offset": 0,
    "pageNumber": 0,
    "pageSize": 10,
    "paged": true,
    "sort": {"empty": false, "sorted": true, "unsorted": false},
    "unpaged": false
  },
  "size": 10,
  "sort": {"empty": false, "sorted": true, "unsorted": false},
  "totalElements": 1,
  "totalPages": 1
}
```

#### PATCH `/api/v1/homes/{homeId}/owner`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `homeId` | Path | Long | Yes | Home ID. |
| `username` | Body | String | Yes | Nonblank username of the new owner. |

The new owner must differ from the current owner. An existing membership of the incoming owner is removed, if present. The previous owner receives a membership record.

**Request format**

```json
{"username": "sam"}
```

**Response format**

Empty

---

## Media Module

Handles file uploads, deletion and paginated lists of file metadata. Image and document lists are filtered by MIME type.

**Base URL** `/api/v1/media`

### Endpoints Overview

| Method | Full Endpoint URL | Description | Success Status |
|---|---|---|---|
| POST | `/api/v1/media/{id}` | Upload a file to a home and update its used storage. | `201 Created` |
| DELETE | `/api/v1/media/{id}` | Delete a file and reduce the home's used storage. | `204 No Content` |
| GET | `/api/v1/media/{id}` | List all files in a home. | `200 OK` |
| GET | `/api/v1/media/{homeId}/images` | List files whose MIME type starts with `image/`. | `200 OK` |
| GET | `/api/v1/media/{homeId}/docs` | List files whose MIME type starts with `application/`. | `200 OK` |

### Endpoint Details

| Method | Full Endpoint URL | JWT Required? | Required Role | Paginated? |
|---|---|---|---|---|
| POST | `/api/v1/media/{id}` | Yes | Home owner or member | No |
| DELETE | `/api/v1/media/{id}` | Yes | Home owner or member | No |
| GET | `/api/v1/media/{id}` | Yes | Home owner or member | Yes |
| GET | `/api/v1/media/{homeId}/images` | Yes | Home owner or member | Yes |
| GET | `/api/v1/media/{homeId}/docs` | Yes | Home owner or member | Yes |

### Endpoint Parameters & Examples

#### POST `/api/v1/media/{id}`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `id` | Path | Long | Yes | Home ID. |
| `file` | Body | Binary (MultipartFile) | Yes | File in the multipart field named `file`. |

Uploads are subject to the home's available quota, `MAX_FILE_SIZE` and `MAX_REQUEST_SIZE`. The current local configuration sets these multipart limits to 50 MB and 80 MB respectively. The `path` returned is the stored file's filesystem path.

**Request format**

`multipart/form-data` with a binary file part named `file`.

```text
file = photo.jpg (binary file contents)
```

**Response format**

```json
{
  "id": 3,
  "mimeType": "image/jpeg",
  "path": "/data/uploads/1797580800000_photo.jpg",
  "sizeInBytes": 204800,
  "createdAt": "2026-12-18"
}
```

#### DELETE `/api/v1/media/{id}`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `id` | Path | Long | Yes | Media ID. |

Deleting a file also removes its associations with any albums. Physical file deletion follows a successful database transaction. Failed file deletions are retried.

**Request format**

Empty

**Response format**

Empty

#### GET `/api/v1/media/{id}`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `id` | Path | Long | Yes | Home ID. |
| `page` | Query | Integer | No | Zero-based page index, defaults to `0`. |
| `size` | Query | Integer | No | Results per page, defaults to `20`. |
| `sort` | Query | String (repeatable) | No | Sort property and direction, defaults to `id,desc`. |

**Request format**

Empty

**Response format**

```json
{
  "content": [
    {
      "id": 3,
      "mimeType": "image/jpeg",
      "path": "/data/uploads/1797580800000_photo.jpg",
      "sizeInBytes": 204800,
      "createdAt": "2026-12-18"
    }
  ],
  "empty": false,
  "first": true,
  "last": true,
  "number": 0,
  "numberOfElements": 1,
  "pageable": {
    "offset": 0,
    "pageNumber": 0,
    "pageSize": 20,
    "paged": true,
    "sort": {"empty": false, "sorted": true, "unsorted": false},
    "unpaged": false
  },
  "size": 20,
  "sort": {"empty": false, "sorted": true, "unsorted": false},
  "totalElements": 1,
  "totalPages": 1
}
```

#### GET `/api/v1/media/{homeId}/images`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `homeId` | Path | Long | Yes | Home ID. |
| `page` | Query | Integer | No | Zero-based page index, defaults to `0`. |
| `size` | Query | Integer | No | Results per page, defaults to `20`. |
| `sort` | Query | String (repeatable) | No | Sort property and direction, defaults to `id,desc`. |

**Request format**

Empty

**Response format**

```json
{
  "content": [
    {
      "id": 3,
      "mimeType": "image/jpeg",
      "path": "/data/uploads/1797580800000_photo.jpg",
      "sizeInBytes": 204800,
      "createdAt": "2026-12-18"
    }
  ],
  "empty": false,
  "first": true,
  "last": true,
  "number": 0,
  "numberOfElements": 1,
  "pageable": {
    "offset": 0,
    "pageNumber": 0,
    "pageSize": 20,
    "paged": true,
    "sort": {"empty": false, "sorted": true, "unsorted": false},
    "unpaged": false
  },
  "size": 20,
  "sort": {"empty": false, "sorted": true, "unsorted": false},
  "totalElements": 1,
  "totalPages": 1
}
```

#### GET `/api/v1/media/{homeId}/docs`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `homeId` | Path | Long | Yes | Home ID. |
| `page` | Query | Integer | No | Zero-based page index, defaults to `0`. |
| `size` | Query | Integer | No | Results per page, defaults to `20`. |
| `sort` | Query | String (repeatable) | No | Sort property and direction, defaults to `id,desc`. |

**Request format**

Empty

**Response format**

```json
{
  "content": [
    {
      "id": 4,
      "mimeType": "application/pdf",
      "path": "/data/uploads/1797580801000_invoice.pdf",
      "sizeInBytes": 40960,
      "createdAt": "2026-12-18"
    }
  ],
  "empty": false,
  "first": true,
  "last": true,
  "number": 0,
  "numberOfElements": 1,
  "pageable": {
    "offset": 0,
    "pageNumber": 0,
    "pageSize": 20,
    "paged": true,
    "sort": {"empty": false, "sorted": true, "unsorted": false},
    "unpaged": false
  },
  "size": 20,
  "sort": {"empty": false, "sorted": true, "unsorted": false},
  "totalElements": 1,
  "totalPages": 1
}
```

---

## Albums Module

Manages albums belonging to homes and their associations with existing uploaded images.

**Base URL** `/api/v1/albums`

### Endpoints Overview

| Method | Full Endpoint URL | Description | Success Status |
|---|---|---|---|
| POST | `/api/v1/albums/{id}` | Create an album in a home. | `201 Created` |
| GET | `/api/v1/albums/{id}` | Get an album and its home details. | `200 OK` |
| GET | `/api/v1/albums/{homeId}/home` | List albums in a home. | `200 OK` |
| GET | `/api/v1/albums/{albumId}/media` | List image associations in an album. | `200 OK` |
| DELETE | `/api/v1/albums/{id}` | Delete an album and its image associations. | `204 No Content` |
| POST | `/api/v1/albums/{albumId}/media/{mediaId}` | Associate an existing image with an album. | `204 No Content` |
| DELETE | `/api/v1/albums/{albumId}/media/{mediaId}` | Remove an image association from an album. | `204 No Content` |

### Endpoint Details

| Method | Full Endpoint URL | JWT Required? | Required Role | Paginated? |
|---|---|---|---|---|
| POST | `/api/v1/albums/{id}` | Yes | Home owner or member | No |
| GET | `/api/v1/albums/{id}` | Yes | Home owner or member | No |
| GET | `/api/v1/albums/{homeId}/home` | Yes | Home owner or member | Yes |
| GET | `/api/v1/albums/{albumId}/media` | Yes | Home owner or member | Yes |
| DELETE | `/api/v1/albums/{id}` | Yes | Home owner | No |
| POST | `/api/v1/albums/{albumId}/media/{mediaId}` | Yes | Home owner or member | No |
| DELETE | `/api/v1/albums/{albumId}/media/{mediaId}` | Yes | Home owner or member | No |

### Endpoint Parameters & Examples

#### POST `/api/v1/albums/{id}`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `id` | Path | Long | Yes | Home ID. |
| `name` | Body | String | Yes | Nonblank album name, 1–50 characters; unique within the home. |

**Request format**

```json
{"name": "Family photos"}
```

**Response format**

```json
{
  "id": 7,
  "name": "Family photos",
  "home": {
    "id": 1,
    "name": "Family home",
    "ownerUsername": "alex",
    "totalSizeInBytes": 204800,
    "maxSizeInBytes": 5000000000
  }
}
```

#### GET `/api/v1/albums/{id}`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `id` | Path | Long | Yes | Album ID. |

**Request format**

Empty

**Response format**

```json
{
  "id": 7,
  "name": "Family photos",
  "home": {
    "id": 1,
    "name": "Family home",
    "ownerUsername": "alex",
    "totalSizeInBytes": 204800,
    "maxSizeInBytes": 5000000000
  }
}
```

#### GET `/api/v1/albums/{homeId}/home`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `homeId` | Path | Long | Yes | Home ID. |
| `page` | Query | Integer | No | Zero-based page index, defaults to `0`. |
| `size` | Query | Integer | No | Results per page, defaults to `20`. |
| `sort` | Query | String (repeatable) | No | Sort property and direction, defaults to `name,asc`. |

**Request format**

Empty

**Response format**

```json
{
  "content": [
    {
      "id": 7,
      "name": "Family photos",
      "home": {
        "id": 1,
        "name": "Family home",
        "ownerUsername": "alex",
        "totalSizeInBytes": 204800,
        "maxSizeInBytes": 5000000000
      }
    }
  ],
  "empty": false,
  "first": true,
  "last": true,
  "number": 0,
  "numberOfElements": 1,
  "pageable": {
    "offset": 0,
    "pageNumber": 0,
    "pageSize": 20,
    "paged": true,
    "sort": {"empty": false, "sorted": true, "unsorted": false},
    "unpaged": false
  },
  "size": 20,
  "sort": {"empty": false, "sorted": true, "unsorted": false},
  "totalElements": 1,
  "totalPages": 1
}
```

#### GET `/api/v1/albums/{albumId}/media`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `albumId` | Path | Long | Yes | Album ID. |
| `page` | Query | Integer | No | Zero-based page index, defaults to `0`. |
| `size` | Query | Integer | No | Results per page, defaults to `20`. |
| `sort` | Query | String (repeatable) | No | Sort property and direction, defaults to `id,asc`. |

**Request format**

Empty

**Response format**

```json
{
  "content": [
    {
      "id": 15,
      "media": {
        "id": 3,
        "mimeType": "image/jpeg",
        "path": "/data/uploads/1797580800000_photo.jpg",
        "sizeInBytes": 204800,
        "createdAt": "2026-12-18"
      }
    }
  ],
  "empty": false,
  "first": true,
  "last": true,
  "number": 0,
  "numberOfElements": 1,
  "pageable": {
    "offset": 0,
    "pageNumber": 0,
    "pageSize": 20,
    "paged": true,
    "sort": {"empty": false, "sorted": true, "unsorted": false},
    "unpaged": false
  },
  "size": 20,
  "sort": {"empty": false, "sorted": true, "unsorted": false},
  "totalElements": 1,
  "totalPages": 1
}
```

#### DELETE `/api/v1/albums/{id}`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `id` | Path | Long | Yes | Album ID. |

**Request format**

Empty

**Response format**

Empty

#### POST `/api/v1/albums/{albumId}/media/{mediaId}`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `albumId` | Path | Long | Yes | Album ID. |
| `mediaId` | Path | Long | Yes | Existing media ID. |

The media must have an `image/` MIME type and belong to the same home as the album. An image can appear only once in each album.

**Request format**

Empty

**Response format**

Empty

#### DELETE `/api/v1/albums/{albumId}/media/{mediaId}`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `albumId` | Path | Long | Yes | Album ID. |
| `mediaId` | Path | Long | Yes | Existing media ID. |

**Request format**

Empty

**Response format**

Empty

---

## Notes Module

Manages notes associated with homes, author-controlled editing and private or shared visibility.

**Base URL** `/api/v1/notes`

### Endpoints Overview

| Method | Full Endpoint URL | Description | Success Status |
|---|---|---|---|
| POST | `/api/v1/notes/{id}` | Create a private note in a home. | `201 Created` |
| GET | `/api/v1/notes/{id}` | Get a note according to its visibility and the caller's access. | `200 OK` |
| PATCH | `/api/v1/notes/{id}` | Edit a note's title and content. | `200 OK` |
| PATCH | `/api/v1/notes/{noteId}/visibility` | Change whether a note is visible to the home. | `200 OK` |
| DELETE | `/api/v1/notes/{id}` | Delete a note from a home. | `204 No Content` |
| GET | `/api/v1/notes/home/{homeId}` | List public notes in a home. | `200 OK` |
| GET | `/api/v1/notes` | List all notes authored by the authenticated user. | `200 OK` |

### Endpoint Details

| Method | Full Endpoint URL | JWT Required? | Required Role | Paginated? |
|---|---|---|---|---|
| POST | `/api/v1/notes/{id}` | Yes | Home owner or member | No |
| GET | `/api/v1/notes/{id}` | Yes | Note author, or home owner/member for a public note | No |
| PATCH | `/api/v1/notes/{id}` | Yes | Note author | No |
| PATCH | `/api/v1/notes/{noteId}/visibility` | Yes | Note author | No |
| DELETE | `/api/v1/notes/{id}` | Yes | Home owner or member | No |
| GET | `/api/v1/notes/home/{homeId}` | Yes | Home owner or member | Yes |
| GET | `/api/v1/notes` | Yes | None | Yes |

### Endpoint Parameters & Examples

#### POST `/api/v1/notes/{id}`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `id` | Path | Long | Yes | Home ID. |
| `title` | Body | String | Yes | Nonblank title, at most 50 characters. |
| `content` | Body | String | No | Note content, may be null. |

The authenticated user becomes the author. A new note starts with `isPublic: false`.

**Request format**

```json
{"title": "Shopping", "content": "Milk"}
```

**Response format**

```json
{"id": 9, "title": "Shopping", "content": "Milk", "createdAt": "2026-12-18", "isPublic": false}
```

#### GET `/api/v1/notes/{id}`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `id` | Path | Long | Yes | Note ID. |

**Request format**

Empty

**Response format**

```json
{"id": 9, "title": "Shopping", "content": "Milk", "createdAt": "2026-12-18", "isPublic": false}
```

#### PATCH `/api/v1/notes/{id}`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `id` | Path | Long | Yes | Note ID. |
| `title` | Body | String | Yes | Nonblank title; the edit DTO has no maximum-length validation. |
| `content` | Body | String | No | Updated content. Omitted or null retains the existing content. |

**Request format**

```json
{"title": "Grocery list", "content": "Milk and bread"}
```

**Response format**

```json
{
  "id": 9,
  "title": "Grocery list",
  "content": "Milk and bread",
  "createdAt": "2026-12-18",
  "isPublic": false
}
```

#### PATCH `/api/v1/notes/{noteId}/visibility`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `noteId` | Path | Long | Yes | Note ID. |
| `isPublic` | Body | Boolean | Yes | `true` shares the note with its home, `false` makes it private. |

The Boolean field is required and validated before the note is updated.

**Request format**

```json
{"isPublic": true}
```

**Response format**

```json
{"id": 9, "title": "Shopping", "content": "Milk", "createdAt": "2026-12-18", "isPublic": true}
```

#### DELETE `/api/v1/notes/{id}`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `id` | Path | Long | Yes | Note ID. |

The service permits the home owner and members to delete notes regardless of authorship or visibility.

**Request format**

Empty

**Response format**

Empty

#### GET `/api/v1/notes/home/{homeId}`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `homeId` | Path | Long | Yes | Home ID. |
| `page` | Query | Integer | No | Zero-based page index, defaults to `0`. |
| `size` | Query | Integer | No | Results per page, defaults to `20`. |
| `sort` | Query | String (repeatable) | No | Sort property and direction, defaults to `id,asc`. |

**Request format**

Empty

**Response format**

```json
{
  "content": [{"id": 9, "title": "Shopping", "content": "Milk", "createdAt": "2026-12-18", "isPublic": true}],
  "empty": false,
  "first": true,
  "last": true,
  "number": 0,
  "numberOfElements": 1,
  "pageable": {
    "offset": 0,
    "pageNumber": 0,
    "pageSize": 20,
    "paged": true,
    "sort": {"empty": false, "sorted": true, "unsorted": false},
    "unpaged": false
  },
  "size": 20,
  "sort": {"empty": false, "sorted": true, "unsorted": false},
  "totalElements": 1,
  "totalPages": 1
}
```

#### GET `/api/v1/notes`

| Parameter | Location | Type | Required | Description |
|---|---|---|---|---|
| `page` | Query | Integer | No | Zero-based page index, defaults to `0`. |
| `size` | Query | Integer | No | Results per page, defaults to `20`. |
| `sort` | Query | String (repeatable) | No | Sort property and direction, defaults to `id,asc`. |

**Request format**

Empty

**Response format**

```json
{
  "content": [{"id": 9, "title": "Shopping", "content": "Milk", "createdAt": "2026-12-18", "isPublic": false}],
  "empty": false,
  "first": true,
  "last": true,
  "number": 0,
  "numberOfElements": 1,
  "pageable": {
    "offset": 0,
    "pageNumber": 0,
    "pageSize": 20,
    "paged": true,
    "sort": {"empty": false, "sorted": true, "unsorted": false},
    "unpaged": false
  },
  "size": 20,
  "sort": {"empty": false, "sorted": true, "unsorted": false},
  "totalElements": 1,
  "totalPages": 1
}
```
