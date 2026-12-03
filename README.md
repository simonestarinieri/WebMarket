# WebMarket

![Java 21](https://img.shields.io/badge/Java%2021-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![Jakarta EE](https://img.shields.io/badge/Jakarta%20EE-F58220?style=flat-square&logo=jakartaee&logoColor=white)
![Tomcat](https://img.shields.io/badge/Tomcat-F8DC75?style=flat-square&logo=apachetomcat&logoColor=black)
![Hibernate](https://img.shields.io/badge/Hibernate-59666C?style=flat-square&logo=hibernate&logoColor=white)
![FreeMarker](https://img.shields.io/badge/FreeMarker-326CA6?style=flat-square&logo=apachefreemarker&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-4479A1?style=flat-square&logo=mysql&logoColor=white)
![JavaScript](https://img.shields.io/badge/JavaScript-F7DF1E?style=flat-square&logo=javascript&logoColor=black)
![HTML5](https://img.shields.io/badge/HTML5-E34F26?style=flat-square&logo=html5&logoColor=white)
![CSS](https://img.shields.io/badge/CSS-663399?style=flat-square&logo=css&logoColor=white)

A Jakarta EE application that manages purchase requests for a public organisation. Web Engineering project, A.Y. 2024/2025, specification #2.

## Workflow

1. A **purchaser** creates a request: product category plus desired features (each may be "indifferent").
2. A **technician** takes charge and proposes a real product.
3. The purchaser accepts, or rejects with a reason. A rejection leads to a new proposal revision.
4. The technician marks the approved product as ordered.
5. The purchaser closes the request: accepted, not compliant or not working.

An **admin** registers users and manages categories and attributes. Each step creates an in-app notification, plus an e-mail if SMTP is configured.

## Stack

Java 21 · Jakarta EE 11 servlets · Tomcat 11 · Hibernate (JPA) · FreeMarker · MySQL 8 · HTML, CSS, JavaScript

## Getting started

```bash
mysql -u root -p < WebMarket.sql     # WARNING: drops any existing WebMarket database
mvn package                          # builds target/WebMarket.war
```

Before running the script, set your own database password in both `WebMarket.sql` and `src/main/webapp/META-INF/context.xml`.

Deploy the WAR to Tomcat 11 and open `http://localhost:8080/WebMarket/`. On first start, set the password for `admin@webmarket.it` at `/WebMarket/FirstStart`.

To upgrade a v1 database, use `WebMarket-migration-v1-to-v2.sql` and back up first.

### E-mail (optional)

| Variable | Default |
|----------|---------|
| `WEBMARKET_SMTP_USER`, `WEBMARKET_SMTP_PASSWORD` | none (e-mail disabled) |
| `WEBMARKET_SMTP_HOST` | `smtp.gmail.com` |
| `WEBMARKET_SMTP_PORT` | `587` |
| `WEBMARKET_SMTP_FROM` | same as the user |

## Security

PBKDF2-SHA256 password hashing with per-user salts, CSRF tokens on every POST, security headers, `HttpOnly` and `SameSite=Strict` session cookies, template auto-escaping.

## Documentation

See [docs/documentation.md](docs/documentation.md) for requirements coverage, navigation diagram and database schema.
