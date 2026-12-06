# Team Setup Guide — AI-marketing

Read NOTES.md for the project plan and architecture. This file gets a new
teammate from zero to running the app.

## One-time setup (10 minutes)

### 1. Install Git
Download from https://git-scm.com/downloads → 64-bit installer → Next through
the defaults. Verify: open a **new** Command Prompt and run `git --version`.

### 2. Install Java JDK
Any JDK 17+ works (e.g. Adoptium Temurin 21 from https://adoptium.net).
Most of us already have it from the NetBeans semester. Verify: `java -version`.

### 3. Get the code
```
git clone https://github.com/Awliya-2026/AI-marketing.git
cd AI-marketing
```
(A GitHub sign-in pops up — "Sign in with your browser" and authorize.
This works because the repo owner invited you as a collaborator first.)

### 4. Create the AI key file (LOCAL ONLY — never commit this!)
In `src/main/resources/` create a file named exactly `application-local.yml`
(beware the Windows `.txt` trap — enable "View → Show → File name extensions"):
```yaml
app:
  ai:
    base-url: "https://api.ilmu.ai/v1"
    api-key: "ASK_THE_TEAM_FOR_THE_KEY"
    model: "ilmu-glm-5.3-flash"
```
Get the real key from the team group chat.

Verify it is ignored (should print the path back):
```
git check-ignore src/main/resources/application-local.yml
```
If nothing prints, STOP and ask — do not commit.

### 5. Run it
```
mvnw.cmd spring-boot:run        (Windows)
./mvnw spring-boot:run          (Mac/Linux)
```
First run downloads dependencies (a few minutes). Keep the window open while
testing — closing it stops the app. Then open http://localhost:8080

## Demo accounts
| Role | Email | Password |
|---|---|---|
| Customer | ali@example.com | password123 |
| Business owner | aina@dental.com | password123 |

Test the AI: 🤖 button → "book haircut tomorrow at 3pm" → check My Bookings.

## Daily workflow
```
git pull          # before starting work
# ... do your work in YOUR area ...
git add -A
git commit -m "short description of what you did"
git push
```

## Area ownership (avoid merge conflicts)
| Member | Folder |
|---|---|
| Frontend | `src/main/resources/static/` |
| Backend controllers | `src/main/java/.../controller/` |
| Backend services/data | `src/main/java/.../service/`, `entity/`, `repository/` |
| AI agent | `src/main/java/.../service/AiAgentService.java` |

The API contract (endpoints frontend may call) is documented in README.md —
whoever changes an endpoint updates that table in the same commit.

## Troubleshooting
- `'git' is not recognized` → Git not installed or terminal opened before install; open a fresh terminal
- `Port 8080 already in use` → another instance of the app is running; close it
- `403` when pushing → you weren't added as collaborator yet
- AI chat says it is not configured → create `application-local.yml` as described above, then restart the app
- `Column TOTAL_PRICE not found` → restart the app so the automatic H2 schema migration can run
- Login page loads but booking fails → check the terminal window for the error, share it in the group chat
