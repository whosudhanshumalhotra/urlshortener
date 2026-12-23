# URL Shortener

Java 17, Spring Boot 4.1, Spring Data JPA, MySQL, plain HTML/CSS/JS, Docker.

Features: random or custom short codes, expiry, click counts, token-protected delete, URL validation, rate limiting, health check, tests and CI.

## Run locally
    cp .env.example .env          # set a password
    docker compose up --build     # http://localhost:8080
Without Docker: set `DB_PASSWORD` and run `./gradlew bootRun`. Tests (no MySQL needed): `./gradlew test`.

## Host it free (Render + TiDB Cloud)
1. Push this folder to GitHub. Never commit `.env`.
2. On tidbcloud.com create a free Starter cluster. In its SQL editor run `CREATE DATABASE url_shortener;`. Open **Connect** and copy host, user and password.
3. On render.com choose New > Web Service, pick the repo, runtime **Docker**, instance **Free**.
4. Add environment variables:
   - `DB_URL` = `jdbc:mysql://HOST:4000/url_shortener?sslMode=VERIFY_IDENTITY`
   - `DB_USERNAME` = the TiDB user (keep the prefix)
   - `DB_PASSWORD` = the TiDB password
5. Set the health check path to `/actuator/health`, then deploy.

The free Render service sleeps after 15 minutes idle, so open the site a few minutes before your interview. Check both providers' current free limits when you sign up.

## Architecture
    Browser -> RateLimitFilter -> UrlController -> UrlService -> UrlRepository -> MySQL

- **Create:** validate the URL, take the alias or generate 7 random characters, save, return the short link plus a secret delete token.
- **Redirect:** look up the code (indexed by the unique constraint), 404 if missing, 410 if expired, add one click, reply 302.
- **Your links:** the browser keeps codes and tokens in localStorage and fetches stats for each.

| Method | Path | Purpose |
|---|---|---|
| POST | /api/v1/urls/shorten | create (`originalUrl`, `customAlias?`, `expiresAt?`) |
| GET | /{code} | redirect |
| GET | /api/v1/urls/analytics/{code} | stats |
| DELETE | /api/v1/urls/{code} | delete (`X-Delete-Token` header) |

Table `urls`: id, original_url, short_url (unique), click_count, created_at, expires_at, delete_token.

## Interview questions
**30-second pitch:** "A Spring Boot service that turns long URLs into short ones, with aliases, expiry and click tracking. I focused on correctness under concurrency and on abuse prevention, and deployed it with Docker."

- **Why 302, not 301?** Browsers cache 301, so clicks would be missed and expiry ignored.
- **Collisions?** 36^7 is about 78 billion codes. I check first, and the unique constraint catches races. A racing request currently gets a 409; a retry would be the improvement.
- **Why random, not Base62 of the id?** Sequential ids are guessable. The cost is an existence check.
- **Why lowercase only?** MySQL's default collation ignores case, so `Ab` and `ab` would clash.
- **Lost clicks?** Read-then-write loses updates, so the database does `click_count = click_count + 1`.
- **Security?** Only http/https targets, no HTML injection (`textContent`), delete tokens, rate limit, secrets in environment variables.
- **Scaling?** Cache code lookups in Redis, move the rate limiter to Redis, run several stateless instances, record clicks asynchronously through a queue.
- **Limitations?** No user accounts; anyone who knows a code can see its stats; no malicious-URL scanning; `ddl-auto=update` should become Flyway migrations; rate limit is per instance.
