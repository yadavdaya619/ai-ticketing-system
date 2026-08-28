# Candidate Information

Name: Dayashankar Yadav
Role: AEM Developer
Primary Technology Stack: AEM as a Cloud Service (Java/OSGi), Vue 3, Tailwind CSS, JCR
Primary AI Tool Used: Cursor
Project Option Selected: Support Ticket Management System
Assessment Start Date: 10th August 2026
Submission Date: 28th AUgust 2026

## Project Summary

The Support Ticket Management System is an internal AEM as a Cloud Service application for creating, listing, updating, commenting on, searching, and progressing tickets through an enforced status lifecycle. Ticket UI is a Vue 3 SPA on a single AEM dashboard page (`/content/ai-practical-assessment/us/en/ticket-system`); tickets and comments persist in JCR under `/content/ticket-system`. Domain logic runs in OSGi services and Sling servlets (`/bin/ai-practical-assessment/tickets`); assignees come from seeded users in group `ai-practical-assessment`. The Cloud Service topology is one Author, one Publisher, and one Dispatcher (`dispatcher` module plus Author/Publish deploy targets in the root POM).

## Tools Used

- Cursor (primary AI tool)
- Maven 3 and the Adobe Maven repository
- AEM as a Cloud Service SDK (`aem-sdk-api` `2026.7.27083.20260713T105930Z-260700`)
- Java / OSGi / Sling / HTL
- Vue 3, TypeScript, Webpack, Tailwind CSS v4 (Node `v20.19.0`, npm `10.8.2` via `frontend-maven-plugin`)
- JUnit 5; Cypress (`ui.tests`); AEM Testing Clients (`it.tests`)

## Setup Summary

From the project [README.md](./README.md) and root [pom.xml](./pom.xml):

1. Configure the Adobe Maven repository (see README).
2. From the project root, build with Maven 3: `mvn clean install`. This also runs AEMaaCS static analysis.
3. Deploy the combined `all` package to local Author (`aem.host=localhost`, `aem.port=6502`, `sling.user`/`vault.user=admin`): `mvn clean install -PautoInstallSinglePackage`.
4. Deploy to local Publish (`aem.publish.host=localhost`, `aem.publish.port=6503`): `mvn clean install -PautoInstallSinglePackagePublish`. Optionally override Author port with `-Daem.port=4503`.
5. Incremental deploys: `mvn clean install -PautoInstallBundle` (OSGi only) or `mvn clean install -PautoInstallPackage` from a content module such as `ui.apps`.
6. Unit tests: `mvn clean test`. Integration tests against a running instance: `mvn clean verify -Plocal` (`it.tests` defaults to Author `http://localhost:4502` and Publish `http://localhost:4503` unless overridden with `-D`).
7. The `dispatcher` module is part of the Maven reactor; frontend is built as part of `ui.frontend` during the Maven build (Node/npm versions pinned in the root POM).
