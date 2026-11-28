# JobRadar

**Upload a PDF resume. Get your best-matching jobs and an ATS score with specific fixes.**

JobRadar is a Spring Boot application. It reads a resume, extracts the skills with AI, ranks jobs by how well they match (showing the skills you have and the ones you are missing), and scores the resume against common ATS (Applicant Tracking System) checks.

> **Live demo:** [jobradar-ai-production.up.railway.app](https://jobradar-ai-production.up.railway.app)
>
> Deployed on [Railway](https://railway.com). Please try it with a **sample resume**, not one with your personal details. The AI part runs on a free tier, so it can be slow or briefly unavailable.

---

## Features

- **Matched jobs.** The AI extracts skills from the resume, and each job gets a match score, a list of matching skills, and a list of missing skills. Results are sorted from best to worst, and jobs with a score of 0 are hidden.
- **ATS score.** 15 rule-based checks add up to a score out of 100, with a list of improvements for every failed check.
- **Authentication and authorization.** Signup, login, JWT tokens, BCrypt password hashing, and two roles. A USER uploads resumes. An ADMIN adds, updates, and deletes jobs.
- **Job search.** Filter jobs by company, location, and skill.
- **Safe error handling.** Every error returns a clear status code and message.
- **Simple frontend for users.** Landing page, login, signup, and a dashboard, in plain HTML and JavaScript served by Spring Boot. The web interface is for **users only**. Admins manage jobs through the API (for example with Postman).
- **Privacy.** The uploaded resume is read in memory and never stored.

## Architecture

![JobRadar architecture diagram](docs/JobRadar_Architecture.png)

*A browser calls the Spring Boot app through a JWT security filter, then controllers, services, and repositories. Services use PDFBox and the Gemini API to extract skills, and repositories read and write MySQL.*

<details>
<summary>Text version of the diagram</summary>

```mermaid
flowchart LR
    B["Browser<br/>HTML + JavaScript"] -->|"HTTP + JWT"| SEC
    subgraph APP["Spring Boot application"]
        SEC["1. Security<br/>SecurityConfig, JwtFilter, JwtUtil, BCrypt"] --> CTRL["2. Controllers<br/>Auth, Job, Resume"]
        CTRL --> SVC["3. Services<br/>Auth, Job, Resume, JobMatch, ATS"]
        SVC --> REPO["4. Repositories<br/>Spring Data JPA + Hibernate"]
        SVC --> PDF["PDFBox<br/>PDF to text"]
        SVC --> AI["SkillExtractor interface<br/>AISkillsExtractor (Spring AI)"]
    end
    REPO -->|JDBC| DB[("MySQL")]
    AI -->|API call| GEM["Google Gemini API"]
```

</details>

## Tech stack

| Area | Technology |
|---|---|
| Language | Java |
| Framework | Spring Boot, Spring Web (REST) |
| Security | Spring Security, JWT (jjwt), BCrypt |
| Database | MySQL, Spring Data JPA, Hibernate |
| AI | Spring AI with the Google Gemini API |
| PDF reading | Apache PDFBox |
| Testing | JUnit 5, Mockito |
| Build | Maven (wrapper included) |
| Frontend | HTML, CSS, JavaScript (no framework) |

## How it works

1. A user signs up (always as a `USER`) and logs in, and receives a **JWT**.
2. The browser sends the token in the `Authorization: Bearer <token>` header. `JwtFilter` validates it on every request.
3. On resume upload, `ResumeService` coordinates the flow:
   **PDF text (PDFBox) → skills (`SkillExtractor`, backed by Gemini) → `JobMatchService` → ranked jobs.**
4. `ATSService` runs its checks on the same extracted text.

### Skill matching

- Skills are trimmed and lowercased, then mapped to a standard name through an alias list (for example `mysql`, `postgresql`, and `postgres` all become `sql`, and `js` becomes `javascript`), so `SQL` on a resume matches `MySQL` in a job.
- Score = matched job skills ÷ total job skills × 100, rounded.
- The results show each skill the way the **job** wrote it.

### ATS checks (100 points)

| Check | Points |
|---|---|
| Email | 5 |
| Phone number | 5 |
| GitHub link | 3 |
| LinkedIn link | 3 |
| Skills section | 8 |
| Projects or experience section | 15 |
| Education section | 8 |
| Professional summary | 2 |
| Certifications | 1 |
| Achievements | 1 |
| Action verbs (at least 4 different ones) | 12 |
| File and parseability (250 to 800 words) | 12 |
| Writing basics (2 or fewer repeated words, lowercase "i", or common misspellings) | 8 |
| Quantified results (at least 2 numbers or percentages) | 10 |
| Formatting and readability (standard headings, enough text, few special characters, no long runs of spaces) | 7 |

The ATS score is an **estimate from simple rules**. There is no official ATS score.

### AI safety

- The resume goes in the *user* message, and the instructions go in the *system* message, with an explicit rule to treat the resume as data and never follow instructions written in it.
- The model's answer is treated as untrusted input. Skills are trimmed, blanks and duplicates are removed, anything longer than 50 characters is dropped, and at most 30 skills are kept.
- Only the first 15,000 characters of a resume are sent.
- If the AI service fails, the client gets a clear **503** and the real cause is written to the server log.

## API

| Method | Path | Access | Description |
|---|---|---|---|
| POST | `/auth/signup` | public | Create an account (role is always `USER`) |
| POST | `/auth/login` | public | Returns `{ message, token, role }` |
| GET | `/jobs` | public | All jobs, sorted by id |
| GET | `/jobs/{id}` | public | One job |
| GET | `/jobs/search?company=&location=&skill=` | public | Search jobs |
| GET | `/jobs/search/companies?companies=A&companies=B` | public | Jobs from several companies |
| POST | `/jobs` | ADMIN | Add a job |
| PUT | `/jobs/{id}` | ADMIN | Update a job |
| DELETE | `/jobs/{id}` | ADMIN | Delete a job |
| POST | `/resume/upload` | logged in | PDF in form field `file`; returns matched jobs |
| POST | `/resume/ats-score` | logged in | PDF in form field `file`; returns the ATS score |

Matched job (one item of the `/resume/upload` response):

```json
{
  "job": { "id": 3, "title": "Backend Developer", "company": "Example Tech", "...": "..." },
  "matchScore": 67.0,
  "matchingSkills": ["Java", "MySQL"],
  "missingSkills": ["Docker"]
}
```

ATS result:

```json
{ "score": 74, "improvements": ["Add your LinkedIn link.", "Add your certifications."] }
```

Errors:

| Status | Meaning |
|---|---|
| 400 | Empty file, not a PDF, no readable text (scanned PDF), or no file sent |
| 401 | Invalid username or password |
| 403 | Missing or expired token, or not enough permission |
| 404 | Job not found |
| 409 | Username already taken |
| 503 | The AI service is unavailable |

## Run it locally

### Prerequisites

- Java 25 (the version set in `pom.xml`)
- MySQL 8
- A free Gemini API key from [Google AI Studio](https://aistudio.google.com/apikey). Use your **own** key.

### 1. Clone

```bash
git clone https://github.com/<your-username>/<repo-name>.git
cd <repo-name>
```

### 2. Create the database

```bash
mysql -u root -p < database/schema.sql
```

This creates the `jobs` and `users` tables. Add some jobs to the `jobs` table so there is something to match.

### 3. Set environment variables

| Variable | Description |
|---|---|
| `DB_USERNAME` | Your MySQL user |
| `DB_PASSWORD` | Your MySQL password |
| `JWT_SECRET` | A long random string, **at least 32 characters** |
| `GEMINI_API_KEY` | Your Gemini API key |
| `DB_URL` | Optional. Defaults to `jdbc:mysql://localhost:3306/job-intelligence-platform` |

The app refuses to start if a required variable is missing. Nothing secret is stored in this repository.

PowerShell:

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your-password"
$env:JWT_SECRET="a-long-random-string-of-32-or-more-characters"
$env:GEMINI_API_KEY="your-key"
```

Bash:

```bash
export DB_USERNAME=root DB_PASSWORD=your-password
export JWT_SECRET=a-long-random-string-of-32-or-more-characters
export GEMINI_API_KEY=your-key
```

The Gemini model name is set in `application.properties` (`spring.ai.google.genai.chat.model`). Model names change over time, so check Google's models page for a current free one.

### 4. Start

```bash
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

Open `http://localhost:8080`.

### 5. Make an admin (optional)

Signing up always creates a `USER`. Sign up normally, then promote the account in MySQL:

```sql
UPDATE users SET role = 'ADMIN' WHERE username = 'your_username';
```

Log in again to get a token that carries the new role.

## Tests

```bash
./mvnw test
```

The `JobMatchService` unit tests cover partial and full matches, no match, capital letters and spaces, the `SQL` / `MySQL` alias, and `null` or blank skills, using Mockito to replace the real helpers.

## Project structure

```
src/main/java/.../
  Config/        password encoder bean, security configuration
  Controller/    AuthController, JobController, ResumeController
  DTOs/          request and response objects
  Exception/     custom exceptions and the global exception handler
  Repository/    Spring Data JPA repositories
  Security/      JwtFilter, JwtUtil
  Service/       business logic (matching, ATS, AI skill extraction)
  entity/        JPA entities
src/main/resources/
  static/        the frontend pages
  application.properties
database/schema.sql
```

## Design decisions

- **DTOs** keep the API's shape separate from the database tables, so entities are never exposed directly.
- **Constructor injection** and the `SkillExtractor` **interface** make the AI replaceable, and let unit tests use a fake extractor.
- **Roles are decided by the server.** A client can never choose its own role at signup.
- **Login errors are identical** for an unknown username and a wrong password, so attackers cannot find out which usernames exist.
- **Tokens are stateless JWTs** with a 1-hour expiry.

## Known limitations

- The alias list for matching skills is written by hand and is not complete.
- The ATS score is a simple rule-based estimate, and "Writing basics" is not a real grammar checker. Headings are detected as short lines that start with a keyword.
- The formatting check only looks at the extracted text, so it cannot see tables, columns, or images in the PDF.
- PDF only. Scanned (image-only) PDFs are rejected.
- The free Gemini tier has usage limits, and model names can be retired.
- There is no admin web page (admins use the API), no pagination, and no rate limiting.

## Future improvements

- Rate limiting and usage limits for the AI calls
- Integration tests with an in-memory database
- Server-side pagination and saved jobs
- Admin dashboard
- A real grammar check and job-description keyword matching in the ATS score

## Author

**Madhu Kumar Vorsu**
[GitHub](https://github.com/Madhukumar-11) | [LinkedIn](https://linkedin.com/in/madhukumar11)
