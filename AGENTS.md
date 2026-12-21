# StayPG contributor guide

Added during challenge release preparation. Earlier milestones predate this file.

- Use Java 21, Maven, Spring Boot MVC, Thymeleaf and the existing single application. Java sources and integration tests live in workshop.staypg.
- Run mvn clean test before committing. Run mvn clean verify to build the executable JAR. Set STAYPG_RECEIPT_FONT to a readable TTF with a rupee glyph for receipt tests.
- Derive identity from Spring Security. Filter owner queries by PG owner and resident queries by applicant or stay. Preserve CSRF on writes. Never accept a submitted username as proof of ownership.
- Preserve agreed booking prices, recorded payment amounts, original receipt bed details and stay history. Lock beds in consistent order for transfers. Test duplicate actions, ownership and concurrency.
- Keep migrations compatible with existing MySQL data. Test upgrades against a disposable database with separate credentials and a free application port. Override DB_URL, DB_USERNAME, DB_PASSWORD and STAYPG_PHOTO_DIR; do not reuse Eclipse's database or uploads.
- Keep credentials, local Eclipse settings, photos, logs, target output and challenge evidence out of Git. See README.md for Windows startup and demo instructions.
