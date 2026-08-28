# Plan Mode Prompts

Log of prompts used in Cursor Plan mode for the AI Ticketing System project.
Add new entries at the top (newest first).

---

## 2026-08-22 — Ticketing requirements (AEM / JCR)

```
Act as a senior AEM engineer. Produce:
1. A restated set of functional requirements in your own words.
2. Non-functional requirements relevant to an AEM/JCR-backed app
   (concurrency on JCR writes, validation, error handling, CSRF).
3. Edge cases specific to a JCR persistence model (e.g., missing node,
   concurrent status update, orphaned comments if a ticket is deleted).
4. Open questions you'd ask a product owner.

Format as markdown with headers: Functional Requirements, Non-Functional
Requirements, Assumptions, Edge Cases, Clarifications.
```

---

## 2026-08-22 — Support Ticketing System project map

```
You're helping me build a Support Ticket Management System on AEM Cloud SDK.
Read the project structure that currently exists (core/, ui.apps/, ui.content/,
ui.frontend/, dispatcher/) and summarize:
1. The Maven module layout and what belongs in each module.
2. Where I should add: Sling Models, Servlets, OSGi services, HTL components,
   client libraries, and JCR content structure for a custom app under
   /content/ticketing-system.
3. Any archetype defaults I should rename or remove before starting
   (example content, sample components).

Do not write code yet — just give me the map so I can confirm before we start.
```

---

## 2026-08-12 — Maintain Ask / Plan / Agent prompt files

```
I want to maintain 3 files that will hold all the prompts I am using for this project . I file for ask mode i for plan mode and 1 for agent mode
```

---

## 2026-08-11 — Create AEM user daya-user

```
As my mcp server is active now on 6502. Can you create a user under /home/users username- daya-user , lastname- yadav, emailId = yadavdaya@gmail.com. password - [REDACTED]
```

---

## 2026-08-06 — Create AEM Cursor rules

```
Create cursor rules So that the project use aem best practices while working on the project.
```

---

## 2026-08-06 — Generate AEM archetype project (v57, Java 21)

```
Generate a new AEM as a Cloud Service project using Adobe's official Maven archetype
(latest version 57, groupId com.adobe.aem, artifactId aem-project-archetype).
Run the below command in terminal

mvn -B org.apache.maven.plugins:maven-archetype-plugin:3.3.1:generate \
-D archetypeGroupId=com.adobe.aem \
-D archetypeArtifactId=aem-project-archetype \
-D archetypeVersion=57\
-D appTitle="AI Ticketing System" \
-D appId="ai-ticketing-system" \
-D groupId="com.ttn.ticketing.system"
-D aemVersion="cloud" \


After generating the project:
1. Show me the resulting multi-module folder structure (core, ui.apps, ui.content,
   ui.config, ui.frontend, dispatcher, all, it.tests etc.) and briefly explain what
   each module is for.
2. Confirm the project uses the AEM Cloud Service SDK (not a specific AEM 6.5 version)
   as its dependency in the root pom.xml.
3. Do not modify or add any custom code yet — just generate and show me the structure
   first so I can review it.
```

Follow-up in the same plan thread:

```
I want to use java 21
```
