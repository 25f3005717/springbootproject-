# Volunteer Shift Hub (Spring Boot - Lab 02)

A directory of **organizer profiles** and the **volunteer shifts** they list.
Base package: `edu.sst.volunteershifthub`, entry point `VolunteerShiftHubApplication`.

## Setup

Requirements: JDK 17+ (tested target: 17, runs on newer JDKs) and Maven 3.6.3+.

```bash
mvn spring-boot:run          # start on http://localhost:8080
mvn test                     # run the integration tests (in-memory H2)
```

### Database
- Relational database: **H2 in file mode** (`./data/volunteershifthub`), so records **survive a restart**.
  The `data/` folder is created on first start and is git-ignored.
- Tables are created automatically (`spring.jpa.hibernate.ddl-auto=update`).
- H2 console: http://localhost:8080/h2-console - JDBC URL `jdbc:h2:file:./data/volunteershifthub`, user `sa`, empty password.
- Switching to MySQL: see the commented block at the bottom of `src/main/resources/application.properties`
  (add `mysql-connector-j` to `pom.xml` instead of `h2`).

## Data model

| Entity | Fields |
|---|---|
| `OrganizerProfile` | `id` (generated), `organizationName`, `email` (contact email, unique, stored lower-case), `mission`, `causes` (list of tags) |
| `VolunteerShift` | `id` (generated), `title`, `description` (assignment + meeting details), `tags`, `owner` (`@ManyToOne` -> `OrganizerProfile`, required) |

One profile owns many shifts. Tags are stored in element-collection tables (`organizer_profile_causes`, `volunteer_shift_tags`).

## Endpoints

| Controller | HTTP | Path | Method | Success |
|---|---|---|---|---|
| `OrganizerProfileController` | POST | `/api/profiles` | `create` | 201 |
| | GET | `/api/profiles` | `findAll` | 200 |
| | GET | `/api/profiles/{id}` | `findById` | 200 |
| | PUT | `/api/profiles/{id}` | `replace` | 200 |
| | PATCH | `/api/profiles/{id}` | `patch` | 200 |
| | GET | `/api/profiles/search?tag=` | `searchByTag` | 200 |
| `VolunteerShiftController` | POST | `/api/listings` | `create` | 201 |
| | GET | `/api/listings` | `findAll` | 200 |
| | GET | `/api/listings/{id}` | `findById` | 200 |
| | PUT | `/api/listings/{id}` | `replace` | 200 |
| | PATCH | `/api/listings/{id}` | `patch` | 200 |
| | GET | `/api/listings/search?tag=` | `searchByTag` | 200 |
| | GET | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | 200 |

Errors: **400** invalid input (validation, bad JSON, non-numeric id, blank `tag`), **404** missing record or owner,
**409** contact email already used. Searches/lists with no matches return `[]`.

### Examples (the lab's sample)

```bash
# 1. profile
curl -X POST localhost:8080/api/profiles -H 'Content-Type: application/json' -d '{
  "organizationName":"River Cleanup Collective","contactEmail":"river-team@example.test",
  "mission":"Organizes riverside cleanups","causes":["environment"]}'

# 2. listing under that profile (use the id returned above)
curl -X POST localhost:8080/api/listings -H 'Content-Type: application/json' -d '{
  "title":"Riverside sorting shift","description":"Saturday 09:00 at the east entrance",
  "tags":["cleanup"],"ownerId":1}'

# 3. find by tag (case-insensitive, whole tag)
curl 'localhost:8080/api/profiles/search?tag=Environment'
curl 'localhost:8080/api/listings/search?tag=CLEANUP'

# 4. retrieve the listing through its owner
curl localhost:8080/api/listings/by-owner/1

# PATCH: only the supplied field changes
curl -X PATCH localhost:8080/api/profiles/1 -H 'Content-Type: application/json' -d '{"mission":"New mission"}'
```

Sample response (`VolunteerShiftResponse`):
```json
{"id":1,"title":"Riverside sorting shift","description":"Saturday 09:00 at the east entrance","tags":["cleanup"],"ownerId":1}
```

## DTO decisions

For each resource there are four DTOs (Java records) in `edu.sst.volunteershifthub.dto`:

| DTO | Purpose |
|---|---|
| `...CreateRequest` | All editable fields, all required (`@NotBlank`/`@NotNull`). No `id`. |
| `...ReplaceRequest` | PUT = full editable state, same required fields as create. The id comes from the path and is preserved. |
| `...PatchRequest` | Every field optional; only supplied fields change. |
| `...Response` | `id` + stored fields. Shift response exposes `ownerId`, never the entity. |

- Entities never leave the service layer. The service maps DTO <-> entity.
- A shift's `ownerId` is editable via PUT/PATCH (moving a shift to another organizer); the new owner must exist (404 otherwise).
- **Explicit `null` in PATCH** is treated exactly like an absent field: the stored value is left **unchanged**.
  (Optional fields are `null` after binding either way.) A blank string (`""`) in PATCH is rejected with 400.
  To clear tags/causes, send an empty list `[]`.
- Tags: trimmed, blanks dropped, case-insensitive duplicates removed (first spelling kept). Search matches the **complete** tag, ignoring case.
- Contact email: trimmed and stored in lower case; uniqueness is therefore case-insensitive (`A@x.test` conflicts with `a@x.test`).
  Checked via `findByEmailIgnoreCase`, plus a DB unique constraint as a backstop (also mapped to 409).
- Text fields are trimmed before saving.

## Repositories

- `OrganizerProfileRepository`: `findByEmailIgnoreCase`, `findDistinctByTag` (JPQL with bound `:tag`, `lower(c) = lower(:tag)`, `distinct`).
- `VolunteerShiftRepository`: `findDistinctByTag` (same style), `findByOwner_Id` (derived from the `owner` relationship).
- `findByOwnerId` in the service first checks the profile exists (404 for an unknown owner).

## Verification

Automated: `mvn test` runs `VolunteerShiftHubApiTests` (sample walk-through, PUT, PATCH + explicit null, mixed-case search,
no results, 400, 404, 409, owner lookups).

Manual: with the app running, `bash verify.sh` prints every step with the HTTP status and `PASS`/`FAIL`.
Postman: import `postman/volunteer-shift-hub.postman_collection.json` and run the three folders in order.
VS Code: `requests.http` (REST Client extension).

Restart check: after `verify.sh`, stop the app (Ctrl+C), start it again and `curl localhost:8080/api/profiles` - the records are still there.

### Results (fill in after running)

| Check | Expected | Result |
|---|---|---|
| Create profile / listing | 201 | |
| List, get by id | 200, DTO fields only | |
| PUT replaces full state, id kept | 200 | |
| PATCH one field keeps the rest | 200 | |
| PATCH with explicit null | 200, unchanged | |
| Search `ENVIRONMENT` / `CleanUp` | 200, one match each | |
| Search with no match | 200, `[]` | |
| Invalid input | 400 | |
| Missing profile / listing | 404 | |
| Listings of existing owner | 200 | |
| Listings of unknown owner | 404 | |
| Duplicate email (different case) | 409 | |
| Records survive restart | still present | |

## Project layout

```
src/main/java/edu/sst/volunteershifthub
  VolunteerShiftHubApplication.java
  controller/  OrganizerProfileController, VolunteerShiftController
  service/     OrganizerProfileService, VolunteerShiftService
  repository/  OrganizerProfileRepository, VolunteerShiftRepository
  entity/      OrganizerProfile, VolunteerShift
  dto/         8 DTO records (+ ValidationPatterns)
  exception/   ResourceNotFoundException (404), DuplicateEmailException (409), BadRequestException (400)
  util/        TagUtils
```
