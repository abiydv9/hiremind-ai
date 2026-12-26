# HireMind AI

A local Spring Boot recruitment API for managing openings and candidate contacts. Turn a job brief into a draft description or technical interview questions, or extract skills and experience from anonymized resume text. Review every output before use.

## Run on Windows

Use JDK 17 or 21, PowerShell and Docker Desktop with Linux containers. The Maven wrapper downloads the build tools on first use. Run in the folder containing pom.xml.

```powershell
.\mvnw.cmd test
.\start.ps1
```

The script prompts for the PostgreSQL password and two distinct login passwords (12–72 ASCII characters each). Save them privately. Use the same database password on subsequent starts because Docker keeps the data in a named volume. Stop the API with Ctrl+C and run `docker compose stop` in the same shell to stop PostgreSQL.

**Already have PostgreSQL?** Create an empty database called hiremind in pgAdmin. Give your development user permission to create tables there. Set the variables below before running the script. This skips Docker and asks for your existing database password. Use a dedicated database because Hibernate updates its schema.

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5432/hiremind'
$env:DB_USER = 'postgres'
.\start.ps1
```

If scripts are restricted, set DB_PASSWORD, ADMIN_PASSWORD and READER_PASSWORD in IntelliJ's local Run Configuration and run HireMindApplication. Set DB_URL and DB_USER as above for your existing PostgreSQL database. Never commit your run configuration.

## Try a request

Open [Swagger UI](http://localhost:8080/swagger-ui/index.html). Expand POST /api/login, click Try it out, replace the example with the following and enter your own admin password.

```json
{"username":"admin","password":"YOUR_ADMIN_PASSWORD"}
```

Click Execute. Copy the token value into Authorize without the Bearer prefix. Tokens expire after 30 minutes and on restart. The reader account can view all jobs and contacts. Only admin can edit or call AI.

| Method | Path | Sample body |
| --- | --- | --- |
| POST | /api/jobs | {"title":"Java developer","description":"Build REST services with Spring Boot"} |
| POST | /api/candidates | {"name":"Demo","email":"demo@example.org"} |
| POST | /api/ai/description | {"text":"Java developer, Spring Boot, PostgreSQL, REST APIs"} |
| POST | /api/ai/questions | {"text":"Backend engineer working with JPA transactions and SQL indexes"} |
| POST | /api/ai/resume | {"text":"Built Spring Boot APIs for two years. Skills include SQL and Java."} |

For jobs and candidates use GET on the collection, or GET, PUT and DELETE on the path followed by /{id}. PUT replaces both fields. DELETE is permanent.

## Local AI

Install [Ollama](https://ollama.com/) and start the desktop app. In another terminal run:

```powershell
ollama pull qwen2.5:3b
ollama list
```

Spring AI uses localhost port 11434. Set OLLAMA_MODEL before startup to change the installed model. A 503 means generation failed. Check that Ollama is running and the model is installed. CRUD works independently. AI accepts up to 12,000 characters of pasted text, not files. The result is a plain-text draft, not a hiring decision. Prompts go to the configured Ollama server and are not stored by this application.

## Development

Run `sh mvnw test` on Linux or macOS. Tests use H2 and a local simulated Ollama HTTP service. GitHub Actions runs verification on Java 17 with disposable PostgreSQL. Never point TEST_URL at a persistent database. Tests drop their tables.

This is a local demo with two in-memory accounts, no tenant isolation and no production hardening. Use fictional examples only. Do not expose the API publicly. Keep secrets, resumes and personal data out of Git and issue reports. To contribute, include a reproducible example and tests in your pull request.
