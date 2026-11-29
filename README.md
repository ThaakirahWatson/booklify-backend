# Booklify backend

Spring Boot API for Booklify (port 8081).

## Admin accounts

`POST /api/admins/create` requires a JWT from an existing admin
(`Authorization: Bearer <token>` from `POST /api/admins/login`). There is no
public admin sign-up.

To create the **first** admin, start the backend once with these environment
variables set:

```
BOOKLIFY_ADMIN_EMAIL=admin@example.com
BOOKLIFY_ADMIN_PASSWORD=<a strong password>
```

On startup, if the database has no admin yet, one is created with that email
and password (BCrypt-hashed, all permissions). If any admin already exists the
variables are ignored, so they can be removed after the first run. Log in with
them at `POST /api/admins/login`, then create further admins via
`POST /api/admins/create` with the admin token.

If admins were created through the old public endpoint, review the admin table
and delete any you don't recognise (`DELETE /api/admins/deleteAdmin/{id}`).
