# Admin API route ownership (single-host ingress)

ExploreNEXT uses one public API host. Admin prefixes must map to exactly one service.

| Path prefix | Owner | Purpose |
|-------------|-------|---------|
| `/api/v1/admin/users` | auth-service | User suspend / subscription admin |
| `/api/v1/admin/partner-profiles` | auth-service | Legacy `PartnerProfile` approval on the user record |
| `/api/v1/admin/partners` | booking-service | Marketplace partner moderation (pending, approve, reject, suspend) |
| `/api/v1/admin/places`, `/categories` | place-service | Place catalog admin |
| `/api/v1/admin/ai` | trip-service | Planner analytics |
| `/api/v1/admin/finance`, hotels, … | booking-service | Marketplace + finance admin |
| `/api/v1/admin/moderation`, reports, posts | social-service | Social moderation |

## Resolution (Wave 4)

Previously both auth and booking exposed `/api/v1/admin/partners*`. Ingress now routes:

- `/api/v1/admin/partner-profiles` → auth-service
- `/api/v1/admin/partners` → booking-service

Web and mobile admin consoles already call booking-service for marketplace partners; no client path changes were required.

Prefer per-service admin base URLs (`NEXT_PUBLIC_AUTH_API_URL`, `NEXT_PUBLIC_BOOKING_API_URL`, …) when operating admin tools against multiple backends.
