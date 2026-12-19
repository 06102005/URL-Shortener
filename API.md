# API quick reference
All private endpoints require `Authorization: Bearer <token>`.

## Register
`POST /api/auth/register` JSON: `{ "name":"Ada", "email":"ada@example.com", "password":"strongpass123" }`

## Login
`POST /api/auth/login` JSON: `{ "email":"ada@example.com", "password":"strongpass123" }`

## Create URL
`POST /api/urls` JSON: `{ "originalUrl":"https://example.org/path", "alias":"optional-alias", "expiresAt":null }`

## List / update / delete
`GET /api/urls`, `GET /api/urls/{id}`, `PUT /api/urls/{id}` JSON `{ "originalUrl":"https://example.org/new", "expiresAt":null }`, `DELETE /api/urls/{id}`.

## Other
`PATCH /api/urls/{id}/status` JSON `{ "active":false }`; `GET /api/urls/check-alias?alias=hello`; `GET /api/urls/{id}/analytics`; `GET /api/dashboard/summary`; `GET /api/urls/{id}/qr` (PNG); public redirect `GET /{shortCode}`.


### Reactivate an expired link

`PATCH /api/urls/{id}/reactivate`

Requires the owner's Bearer JWT. This endpoint updates the expiration and reactivates the existing short link without changing its short code or deleting its click history.

Request body (set a future ISO-8601 timestamp):

```json
{
  "expiresAt": "2027-01-31T18:30:00Z"
}
```

To reactivate the link without an automatic expiry:

```json
{
  "expiresAt": null
}
```

The API returns `400 Bad Request` if a supplied expiry is not in the future, and `404 Not Found` if the link does not belong to the authenticated user.
