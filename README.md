# Drive API

The backend of a file storage app, like a small Google Drive, built with Spring Boot.

**Live demo:** https://drive.207-11-163-143.sslip.io (click "Try the demo", the account is read-only)

![The drive's home page](docs/images/drive.png)

**The front end:** [drive-front (Angular)](https://github.com/bhiri-achraf/drive-front)

## What it does

- **Files and folders:** upload, download, rename, move, star, trash and restore
- **Versions:** a new upload keeps the old versions, and any of them can be restored
- **Sharing:** invite people as viewer, commenter or editor, or create a public link with an optional password and end date
- **Teamwork:** comments, drafts, an activity history and notifications
- **Search:** by file name, and by the text inside PDFs and images
- **Accounts:** login with JWT and refresh tokens, and a list of open sessions

## Built with

Java 21, Spring Boot 4.2, Spring Security, Spring Data JPA, PostgreSQL 17, Flyway, PDFBox, Tesseract, Lombok, Docker

## How some parts work

- **The same file is stored once.** Each file is identified by its SHA-256, so two uploads of the same file share one copy on the disk.
- **The disk follows the database.** If a transaction fails, the uploaded file is removed again. A deleted file only leaves the disk once the transaction has succeeded.
- **Reading text runs in the background.** A scheduled job takes the waiting files one by one. `FOR UPDATE SKIP LOCKED` stops two workers from taking the same file.
- **A folder is deleted with everything inside it.** A recursive SQL query finds all the files under it.

## What I learned

- **Protecting the API with roles:** the account's role (admin, user or read-only viewer) is checked in `SecurityConfig`, before the request reaches a controller.
- **A role for each file:** the same person can be an editor on one folder and only a viewer on another, so the app also checks their role on the file itself.
- **More about security:** any address I forget to list is closed, not open: it needs a login.
- **Special queries:** I write SQL by hand with `@Query` when a method name is not enough, for example to search the text inside files or to find everything under a folder.

## Run it on your computer

You need Java 21 and Docker. To read text inside images, you also need [Tesseract](https://github.com/tesseract-ocr/tesseract); everything else works without it.

1. Create a secret key for the login tokens:

   ```bash
   openssl rand -base64 32
   ```

2. Copy `.env.example` to `.env`, and fill in `JWT_SECRET` (your key) and `DB_PASSWORD` (any password). Add this line for the demo account and its files:

   ```properties
   DEMO_ENABLED=true
   ```

3. Start the database:

   ```bash
   docker compose up -d
   ```

4. Start the app (on Windows, use `mvnw.cmd`):

   ```bash
   ./mvnw spring-boot:run
   ```

Flyway creates the tables on the first start. To check that it works, open http://localhost:8080/actuator/health: you should see `UP`.

The API has no pages of its own. To use the app, start [drive-front](https://github.com/bhiri-achraf/drive-front) too, and log in with `demo@demo.com` / `demo1234`.

## Where things are

| Folder in `src/main/java/com/drive/drive` | What is inside |
|---|---|
| `item`, `file`, `draft` | folders, files, versions, trash, drafts |
| `storage` | writing the files to the disk |
| `permission`, `invitation`, `sharelink` | who can see or change what |
| `extraction`, `search` | reading the text in files, and searching it |
| `comment`, `activity`, `notification` | teamwork |
| `auth`, `security`, `user` | login, tokens, accounts |
| `common`, `config` | settings, errors and security rules |
| `demo` | the demo account and its files |

The database diagram is in `docs/drive.dbml` (open it on [dbdiagram.io](https://dbdiagram.io)), and its changes are in `src/main/resources/db/migration`.
