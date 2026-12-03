# WebMarket — Project Documentation

Web Engineering project A.Y. 2024/2025 — specification #2.

## 1. Project overview

WebMarket is a Jakarta EE web application that manages purchase requests for a
public organisation. The purchaser creates a request choosing a product category
and the desired features (each feature can be left "indifferent"). A technician
claims the request and proposes a real product (manufacturer, name, code, price,
URL, optional notes). The purchaser accepts or rejects the proposal with a
motivation; on rejection the request goes back to the technician, who can submit
a new revision. The technician marks the approved proposal as ordered and the
purchaser closes the request reporting the delivery outcome: accepted / not
compliant / not working.

Notifications (in-application plus e-mail when SMTP is configured) inform the
involved users at every workflow step. Dashboards split active and closed
requests and highlight requests needing an action.

## 2. Requirements compliance

| Spec area | Status | Implementation |
|-----------|--------|----------------|
| Request creation (category tree, per-category features, "indifferent", note) | Implemented | Customer dashboard + `Customer` servlet; `CategoryTree` builds the tree; `RequestAttributes` stores NULL as indifferent |
| Technician claims + proposes product | Implemented | `Technician.claim` + `Request.propose`; `Proposals` with revision history |
| Purchaser accepts / rejects with motivation | Implemented | `Request.accept` / `Request.reject`; rejection stored on the proposal |
| Re-proposal after rejection | Implemented | New `Proposals` row with incremented revision; request returns to `assigned` |
| Technician marks ordered | Implemented | `Request.order` sets `status=ordered` |
| Purchaser closes with outcome | Implemented | `Request.close` records `outcome` + `outcomeNote` |
| Notifications every step (e-mail + dashboard) | Implemented | `NotificationService` + `MailHandler` (async, env-configured, silent skip) |
| Dashboards split active/closed + highlights | Implemented | Customer, Technician, Admin dashboards; `RequestView.highlight` |
| Java servlets | Implemented | `Login`, `FirstStart`, `Logout`, `Admin`, `Customer`, `Technician`, `Request` |
| FreeMarker templates | Implemented | `templates/*.ftl.html`, shared `inc/head`, `inc/foot`, `inc/messages`, HTML auto-escaping |
| JPA/Hibernate + MySQL | Implemented | `persistence.xml` Hibernate provider, MySQL 8 via JNDI `jdbc/WebMarket` |
| HTML5 + CSS layout | Implemented | Responsive CSS, media queries, accessible markup |
| JS client-side | Implemented | `scripts/main.js` (null-safe attribute toggles, banners) |
| Documentation | This file | dependencies, feature list, navigation diagram, DB schema, layout, advanced tech, browser compatibility |

## 3. Dependencies

All libraries are resolved from `~/.m2/repository`; Maven is not installed so
the build script `build.sh` assembles `WEB-INF/lib` manually.

| Library | Version | Scope | Purpose |
|---------|---------|-------|---------|
| jakarta.jakartaee-web-api | 11.0.0 | provided | Servlet 6.1 API |
| jakarta.persistence-api | 3.2.0 | runtime | JPA API |
| hibernate-core | 7.4.5.Final | runtime | JPA provider |
| freemarker | 2.3.34 | runtime | Template engine |
| angus-mail | 2.0.5 | runtime | Jakarta Mail implementation |
| mysql-connector-j | 9.4.0 | runtime | MySQL JDBC driver |
| jakarta.annotation-api | 3.0.0 | runtime | annotations |
| jakarta.transaction-api | 2.0.1 | runtime | transactions |
| jakarta.inject-api | 2.0.1 | runtime | injection |
| jaxb-runtime / jaxb-core / jakarta.xml.bind / jakarta.activation / istack-commons | 4.0.7 / 4.0.7 / 4.0.4 / 2.1.3 / 4.1.2 | runtime | XML binding (Hibernate dependency) |
| hibernate-models, jandex, classmate, antlr4, byte-buddy, jboss-logging, protobuf-java | various | runtime | Hibernate runtime dependencies |

The application targets Tomcat 11.0.10 / Jakarta EE 11 / Java 21.

## 4. Feature list

- Multi-role authentication (admin, technician, purchaser) with PBKDF2-SHA256
  per-user-salt password hashing; legacy PBKDF2-SHA1 hashes are verified and
  transparently upgraded at login.
- One-time administrator bootstrap: the `!bootstrap` password marker forces a
  password change at first start via `/FirstStart`.
- Category tree: root/leaf categories; attributes belong to leaf categories only.
- Purchase request creation with per-category feature values; each feature can be
  marked "indifferent" (NULL value); optional free-text note.
- Technician claims an unassigned request; conditional update prevents double
  claiming.
- Technician inserts a product proposal (manufacturer, name, code, price, URL,
  description, notes); each re-submission creates a new revision preserving
  rejection history.
- Purchaser accepts or rejects a proposal; rejection requires a motivation text
  stored on the proposal.
- Technician marks an approved request as ordered; purchaser is notified.
- Purchaser closes an ordered request with outcome accepted / non_compliant /
  not_working plus optional note.
- In-application notifications shown in dashboards with unread counter and
  highlight badges; matching e-mails sent asynchronously when SMTP credentials
  are present (`WEBMARKET_SMTP_USER`, `WEBMARKET_SMTP_PASSWORD`).
- CSRF protection on every POST (`FormToken`), UTF-8 request encoding, security
  headers (`X-Content-Type-Options`, `X-Frame-Options`, `CSP`).
- Admin page: register purchasers/technicians, create categories, add attributes,
  view category tree and attribute table.

## 5. Navigation diagram

```
Login ──→ Dashboard (role-specific)
  ↑
FirstStart (if admin hash is '!bootstrap')

Customer dashboard:
  ├─ Requests in progress (active, split vs closed)
  ├─ Closed requests
  ├─ New purchase request → /Customer?action=createRequest
  └─ Notifications → mark all read

Request detail (/Request?id=N):
  ├─ Take charge (technician, pending)
  ├─ Purchase proposal (technician, assigned)
  ├─ Accept / Reject (purchaser, awaiting_decision)
  ├─ Mark as ordered (technician, approved)
  └─ Delivery verification / close (purchaser, ordered)
     → Closed (outcome accepted / non_compliant / not_working)

Technician dashboard:
  ├─ Requests without a technician → claim
  ├─ Requests I am in charge of (active)
  └─ Closed requests I handled

Admin dashboard:
  ├─ Register user (purchaser / technician)
  ├─ Create category (with optional parent)
  ├─ Add attribute (leaf categories only)
  ├─ Registered users table
  ├─ Category tree
  └─ Attribute table
```

## 6. Database schema

Created by `WebMarket.sql` (fresh install) or upgraded by
`WebMarket-migration-v1-to-v2.sql` (preserves v1 data).

Tables:

- `Users(userId PK, email UK, passwordHash, sex, pfp, role ENUM admin|purchaser|technician)`
- `Categories(categoryId PK, title, superCategory FK → Categories)`
- `Attributes(attributeId PK, name, categoryId FK → Categories, UK(categoryId,name))`
- `Requests(requestId PK, createdBy FK, managedBy FK, categoryId FK, note, status ENUM, outcome ENUM, outcomeNote, creationTime, updateTime, orderTime, closureTime, version)`
- `RequestAttributes(requestAttributeId PK, requestId FK, attributeId FK, UK(requestId,attributeId), value NULL means indifferent)`
- `Proposals(proposalId PK, requestId FK, revision, producer, productName, productCode, price DECIMAL(10,2), url, description, notes, createdBy FK, creationTime, status ENUM submitted|accepted|rejected, rejectionReason, decisionTime, UK(requestId,revision))`
- `Notifications(notificationId PK, userId FK, requestId FK, type, message, creationTime, readTime)`

Seed data: administrator `admin@webmarket.it` with placeholder hash `!bootstrap`;
categories Informatics/Computers/Notebooks, Furniture/Office/Desks & Chairs,
Appliances, Other; attributes such as CPU, RAM, Storage, Screen size, GPU,
Length, Height, Material, Colour, Type, Description.

A full schema dump is kept in `backup/WebMarket-v1-20261201-202029.sql` (v1) and
`backup/WebMarket-v2-pretest-*.sql` (post-migration test state).

## 7. Layout description

Single-page layout built from shared FreeMarker fragments:

- `templates/inc/head.ftl.html` — HTML5 head, CSS links, topbar with brand,
  signed-in user role/e-mail and logout form.
- `templates/inc/foot.ftl.html` — main closure, site footer, shared JS include.
- `templates/inc/messages.ftl.html` — success/error alert banners (flash scope).
- Page templates: `Login`, `FirstStart`, `Customer`, `Technician`, `Request`,
  `Admin`.

CSS (`style/*.css`): design-token variables (`--ink`, `--accent`, etc.), card
surface style, buttons (primary/danger/ghost/small), form fields, tables with
status pills, alerts, notifications list, definition lists. Responsive media
queries for mobile (< 720px) and print. `scripts/main.js` toggles attribute
groups per selected category, disables "indifferent" inputs, auto-closes alert
banners, and guards every DOM lookup against missing elements.

## 8. Advanced technology

- JPA/Hibernate 7.4.5 with a single shared `EntityManagerFactory`
  (`EMF`) initialised by `AppContextListener` at startup.
- Resource-local transactions managed explicitly in each servlet action.
- Optimistic locking on `Requests` via `@Version` for conditional claim
  updates.
- FreeMarker 2.3.34 with `HTMLOutputFormat` auto-escaping; shared thread-safe
  `Configuration` created once.
- Async e-mail delivery via `MailHandler` single daemon thread; credentials from
  env vars only; silently skipped when unconfigured.
- CSRF tokens per session (`FormToken`), verified by `SecurityFilter` on POST;
  `HttpOnly`/`SameSite=Strict` session cookies.
- PBKDF2-HMAC-SHA256 with random per-user salt; legacy PBKDF2-SHA1 fixed-salt
  verification and automatic upgrade.

## 9. Browser compatibility

Tested in modern evergreen browsers (Chrome/Chromium, Firefox, Edge, Safari).
The CSS uses standard variables and media queries; the page degrades
gracefully without JavaScript (attribute groups remain visible, labelled by
category path). No IE11 support is required; CSS grid/flexbox assumes
evergreen browsers.

## 10. Screenshots

Screenshots are optional per the specification and are not included. The
running application can be verified at `http://localhost:8080/WebMarket/`
after deployment to Tomcat 11.

## 11. Per-member contributions

Single-member project. All specification areas (schema migration, entities,
servlets, templates, CSS/JS, configuration, build script, deployment, testing)
were implemented by the author.
