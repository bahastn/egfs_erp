# Security

## Implemented foundation

- Spring Security form login and logout.
- Database-backed users with BCrypt password hashes.
- Roles and fine-grained permissions; `ACCOUNT_READ`, `ACCOUNT_WRITE` and `GROUP_WRITE` permissions assigned to `ADMIN`.
- Controller and service authorization for account and configuration management; default authentication for other pages.
- CSRF protection enabled, including logout and every group/account mutation POST.
- Group/account create, update and delete events are audited in the business transaction with actor, group/entity identifiers and change summaries.
- Session fixation protection, maximum one session per user and secure cookie configuration in production.
- Parameterized JPA queries and allow-listed sort fields.
- Authentication success/failure and logout audit events.
- Explicit bootstrap administrator configuration, disabled by default; no hardcoded production password.
- Thymeleaf output escaping and Bootstrap-based login/error pages.

## Configuration

The standardized project defaults are `jdbc:postgresql://localhost:5432/egfs_erp` and username `egfs_erp`; the database password is supplied through the `EGFS_DB_PASSWORD` environment variable and is never committed. Production injects credentials through `/etc/egfs-erp/egfs-erp.env` or a secret manager, with the JDBC host overridden through `EGFS_DB_URL` when needed. Never print database or administrator passwords in logs.

- `EGFS_DB_URL`, `EGFS_DB_USERNAME`, `EGFS_DB_PASSWORD`
- `EGFS_BOOTSTRAP_ADMIN_ENABLED=true` only for controlled initialization
- `EGFS_ADMIN_USERNAME`, `EGFS_ADMIN_PASSWORD`, `EGFS_ADMIN_DISPLAY_NAME`
- `EGFS_SERVER_FORWARD_HEADERS_STRATEGY=nginx` when behind Nginx

Bootstrap creates the administrator only when absent and does not reset an existing password. Disable bootstrap after initialization. Existing users must be provisioned through the future audited user-administration workflow.

## Legacy mapping boundary

The original system has `Users.DB`, `UsersPrivileges.DB`, `UsersDefaults.DB`, 335 command IDs and 336 permission-default rows. `Privilege0`–`Privilege3` meanings and the authentication algorithm are unresolved. AES/security unit names do not establish password behavior.

Therefore the modern role model is not claimed to reproduce legacy permissions. Migration requires a command-by-command matrix:

```text
original command ID → original privilege tuple → recovered gate behavior
  → EGFS permission → role assignments → migration decision
```

Default deny is required for commands whose legacy meaning is unknown. Administrative and maintenance functions require separate permissions rather than broad UI-only checks.

## Session and transport requirements

Production runs behind HTTPS Nginx. Cookies must be `Secure`, `HttpOnly` and `SameSite=Lax`; HTTP is redirected to HTTPS. Session timeout is configurable. Concurrent-session policy may need adjustment after POS/workstation workflows are observed.

Reverse-proxy headers are trusted only from the configured proxy. Direct access to embedded Tomcat is restricted to localhost or the private application network.

## Audit and authorization roadmap

- Audit every create/edit/delete/post/cancel/export/security-sensitive operation with actor, group, entity, timestamp, request/correlation ID and before/after summary.
- Enforce authorization in services as well as controllers, especially for posting, maintenance and exports.
- Protect report/download endpoints against IDOR by checking group and object access.
- Add login throttling, lockout/backoff and operational monitoring before production.
- Test CSRF, vertical/horizontal privilege escalation, session fixation, unauthorized object access and malicious search/sort input.
- Migrate legacy users only after credential reset/rehash policy is approved; never log original or new passwords.
