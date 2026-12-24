# Volunteer Shift Hub

Spring Boot 4.2.1 REST API for organizers and their volunteer shifts. The project uses Java 21, Spring Data JPA, PostgreSQL, Jakarta Validation and Lombok.

## Local setup

Install a JDK compatible with Java 21, set `JAVA_HOME`, and put Java and the PostgreSQL command-line tools on your PATH. Start PostgreSQL. The Maven wrapper downloads the build tools and dependencies on first use.

From the project root in PowerShell, create two new databases once. Use a PostgreSQL role with permission to create databases and tables. If an administrator creates the databases for you, use the owning role and skip the two `createdb` commands.

```powershell
$env:VSH_DB_USERNAME = Read-Host 'PostgreSQL role'
createdb -h localhost -p 5432 -U $env:VSH_DB_USERNAME volunteer_hub_lab
createdb -h localhost -p 5432 -U $env:VSH_DB_USERNAME volunteer_hub_test
```

Set these variables in each new PowerShell session. The password prompt hides input. Use a dedicated test database because Hibernate updates the schema on startup. The integration tests roll back their data changes.

```powershell
$env:VSH_DB_URL = 'jdbc:postgresql://localhost:5432/volunteer_hub_lab'
$env:VSH_TEST_DB_URL = 'jdbc:postgresql://localhost:5432/volunteer_hub_test'
$env:VSH_DB_USERNAME = Read-Host 'PostgreSQL role'
$env:VSH_DB_PASSWORD = (Get-Credential -UserName $env:VSH_DB_USERNAME -Message 'PostgreSQL password').GetNetworkCredential().Password

.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

The API listens on `http://localhost:8080`. Press Ctrl+C to stop it.

## River Cleanup Collective walkthrough

Run this in a second PowerShell window. The example email must be available. The shift uses the ID returned by the profile POST.

```powershell
$api = 'http://localhost:8080/api'
$profile = Invoke-RestMethod -Method Post -Uri "$api/profiles" -ContentType 'application/json' -Body '{
  "organizationName": "River Cleanup Collective",
  "email": "river-team@example.test",
  "mission": "Organizes riverside cleanups",
  "causes": ["environment"]
}'
$shiftBody = @{
  title = 'Riverside sorting shift'
  description = 'Saturday 09:00 at the east entrance'
  causes = @('cleanup')
  ownerId = $profile.id
} | ConvertTo-Json
$shift = Invoke-RestMethod -Method Post -Uri "$api/listings" -ContentType 'application/json' -Body $shiftBody

Invoke-RestMethod "$api/profiles/search?tag=EnViRoNmEnT"
Invoke-RestMethod "$api/listings/search?tag=ClEaNuP"
Invoke-RestMethod "$api/listings/by-owner/$($profile.id)"
```

Both POST requests return **201 Created**. The following examples show the IDs from the verification run. Use the IDs from your own responses.

**P** is the profile response.

```json
{"id":1,"organizationName":"River Cleanup Collective","email":"river-team@example.test","mission":"Organizes riverside cleanups","causes":["environment"]}
```

**S** is the shift response.

```json
{"id":1,"title":"Riverside sorting shift","description":"Saturday 09:00 at the east entrance","causes":["cleanup"],"ownerId":1}
```

## Endpoints

Send JSON with `Content-Type: application/json` for writes. In the table, **P body** and **S body** mean the corresponding example above with the generated `id` omitted. Each row assumes the sample state independently. Reads, PUT and PATCH return **200 OK**.

| Method | Path | Example request body | Example response |
| --- | --- | --- | --- |
| POST | `/api/profiles` | P body | P |
| GET | `/api/profiles` | | [P] |
| GET | `/api/profiles/1` | | P |
| PUT | `/api/profiles/1` | P body with `"mission":"Sorts river waste"` | P with the new mission |
| PATCH | `/api/profiles/1` | `{"mission":"Sorts river waste"}` | P with the new mission |
| GET | `/api/profiles/search?tag=EnViRoNmEnT` | | [P] |
| POST | `/api/listings` | S body | S |
| GET | `/api/listings` | | [S] |
| GET | `/api/listings/1` | | S |
| PUT | `/api/listings/1` | S body with `"description":"Sunday 10:00 at the east entrance"` | S with the new description |
| PATCH | `/api/listings/1` | `{"title":"Sorting"}` | S with the new title |
| GET | `/api/listings/search?tag=ClEaNuP` | | [S] |
| GET | `/api/listings/by-owner/1` | | [S] |

## Data and validation

Create and replace DTOs require every editable field. Response DTOs include the generated ID and all resource fields. PATCH ignores omitted fields and explicit nulls. A supplied causes array replaces the entire set. A supplied shift `ownerId` transfers the shift to an existing organizer.

JPA stores each shift's required many-to-one `owner` using the `owner_id` foreign key. An organizer can own multiple shifts. The API exposes the relationship through `ownerId`. Causes are sets of tags stored in collection tables. Search matches a whole tag case-insensitively and returns each record once. Empty lists, searches with no matches and owners without shifts return `[]`.

- **400** for invalid input, including blank text or search tags, invalid email, nonpositive IDs, missing required fields and empty or invalid cause arrays. Names, titles, missions, emails and individual tags have a 255-character limit.
- **404** for a missing profile, shift or referenced owner.
- **409** for a duplicate organizer email. Emails are normalized to lowercase. An organizer may keep its own email when updating.

## Postman and verification

Import [VolunteerShiftHub.postman_collection.json](VolunteerShiftHub.postman_collection.json) and run the collection in order. Set `baseUrl` to the application address. The first request generates a unique email suffix per run. Create responses supply the IDs for later requests. Each run adds two profiles and one shift to the lab database.

Verified locally with PostgreSQL 17.12 and JDK 25 compiling for Java 21.

- Maven passed all 7 tests, including 6 API integration tests and the context test.
- All 13 routes passed live HTTP checks on port 18080. The 61-request sequence covered the exact sample, validation, conflicts, owner changes, distinct searches and preservation after rejected writes.
- The collection JSON parsed successfully. A local Node.js runner executed its requests and assertions three times with fresh IDs. The Postman desktop app was outside this check.
- After restarting Spring Boot against the same database, both sample GET requests returned 200 and matched the original DTOs, including the shift's owner ID.
