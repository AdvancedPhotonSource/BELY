# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

BELY (Best Electronic Logbook Yet) is a Java EE web application for electronic logbook management. It is deployed on Payara Server (GlassFish fork) and uses MySQL/MariaDB as its database. The project includes:

- **LogrPortal**: Main Java EE web application (JSF/PrimeFaces frontend + REST API)
- **MQTT integration**: Python framework for handling MQTT events and notifications
- **CLI utilities**: Command-line tools for searching and querying the system

## Build and Development Commands

### Environment Setup

Always source the environment setup script before running any commands:
```bash
source setup.sh
```

This sets up critical environment variables:
- `LOGR_ROOT_DIR`: Root directory of the repository
- `LOGR_SUPPORT_DIR`: Support software directory (Payara, Java, MySQL, etc.)
- `CDB_BELY_SUPPORT_GLASSFISH_ADMIN_PASSWORD_FILE`: Payara admin password file used by `make`/`sbin` `asadmin` calls
- `LOGR_INSTALL_DIR`: Installation directory
- `LOGR_DATA_DIR`: Data directory
- `PYTHONPATH`: Includes the generated Python API client

### Initial Setup

```bash
# Install support software (Java, Payara, etc.)
make support

# Install MySQL (if needed)
make support-mysql

# Install NetBeans IDE
make support-netbeans

# Create development configuration
make dev-config
```

### Database Management

```bash
# Create clean database with schema
make clean-db

# Install test database (preserves current DB by rename or backup; reverts when manual testing is done)
make test-db

# Revert to the DB preserved by test-db/test (if not reverted at the prompt)
make revert-test-db

# Backup database
make backup

# Development database variants
make clean-db-dev
make backup-dev
```

Database SQL files are located in `db/sql/`:
- `clean/`: Clean database schema initialization scripts
- `test/`: Test data initialization scripts
- `static/`: Static lookup data (e.g., notification providers)
- `updates/`: Database migration scripts (e.g., `updateTo2025.3.sql`)
- `create_logr_tables.sql`: Main table creation script
- `create_stored_procedures.sql`: Stored procedures
- `create_views.sql`: Database views

### Building and Deployment

```bash
# Build the web portal
cd src/java/LogrPortal
ant clean
ant dist

# Deploy to Payara (from project root)
make deploy-web-portal

# Undeploy
make undeploy-web-portal

# Development deployment variants
make deploy-web-portal-dev
```

### Running Tests

```bash
# Full suite: preserve DB (rename or backup), test DB, unit + API + Selenium (+ MQTT), revert
make test

# Portal JUnit tests (Maven, no portal needed): tools/developer_tools/code_testing/BelyPortalTest
make test-unit

# API tests against the running portal (test DB)
cd tools/developer_tools/python-client/
pip install -e packages/api && pip install -r test/requirements.txt
pytest test/

# Selenium GUI tests (see tools/developer_tools/portal_testing/PythonSeleniumTest/README.md)
cd tools/developer_tools/portal_testing/PythonSeleniumTest
pytest tests/ -n auto --dist loadfile --reruns 1 -m "not mqtt"

# MQTT end-to-end tests (broker + bely/MQTT/resource configured; BELY_TEST_MQTT=false skips)
make test-mqtt
```

## Architecture

### Java Package Structure

All Java code is under `src/java/LogrPortal/src/java/gov/anl/aps/logr/`:

**portal** - Main web portal application
- `controllers/` - JSF managed beans for UI logic
- `model/db/entities/` - JPA entity classes (e.g., `Log`, `UserInfo`, `NotificationConfiguration`)
- `model/db/beans/` - EJB facades for database operations (stateless session beans)
- `view/` - View objects and JSF utilities
- `import_export/` - Import/export functionality
- `plugins/` - Plugin support system
- `utilities/` - General utility classes

**rest** - REST API
- `routes/` - JAX-RS resource classes (e.g., `LogbookRoute`, `SearchRoute`)
- `authentication/` - Authentication filters and utilities
- `entities/` - DTO classes for API responses
- `provider/` - JAX-RS providers

**common** - Shared utilities
- `mqtt/` - MQTT integration models and utilities
- `objects/` - Common data objects
- `utilities/` - Shared utility classes
- `search/` - Search functionality

**api** - API client interfaces

### Web Application Structure

Location: `src/java/LogrPortal/web/`

- `views/` - XHTML pages organized by entity type (e.g., `log/`, `userInfo/`, `notificationConfiguration/`)
- `templates/` - XHTML template files
- `resources/` - Static resources (CSS, JavaScript, images)
- `WEB-INF/` - Web application configuration

### Technology Stack

- **Framework**: Jakarta EE 11 (`jakarta.*`; Faces 4.1/Mojarra, EJB 4, JPA 3.2, JAX-RS 4/Jersey), Java 25 (Temurin)
- **UI**: PrimeFaces 16.0.2 + PrimeFaces Extensions 16.0.2, OmniFaces 5.5.7
- **App Server**: Payara 7.2026.11 (GlassFish fork)
- **Database**: MySQL/MariaDB (driver: mariadb-java-client-3.1.0.jar)
- **ORM**: EclipseLink 5 (JPA implementation)
- **Build**: Apache Ant 1.10.18 + NetBeans 32 project
- **API Docs**: Swagger/OpenAPI (`swagger-*-jakarta` 2.2.52)
- **PDF Generation**: openhtmltopdf 1.0.10 via flexmark-pdf-converter; iText 5.5.13.1
- **Markdown**: Flexmark 0.64.8
- **Logging**: Log4j 2.26.0 (`src/java/log4j2.xml`)
- **XHTML namespaces**: use jakarta URNs (`jakarta.faces.html`, `jakarta.faces.core`, `jakarta.faces.facelets`, `jakarta.tags.core`); `plans/taglib_check.py` checks tags/attributes against the PrimeFaces taglibs

### MQTT Integration

The MQTT notification framework is a pluggable Python system for handling MQTT events:
- Location: `tools/developer_tools/bely-mqtt-message-broker/`
- Features: Type-safe Pydantic models, topic matching with wildcards, notification handlers (email, Slack, Discord)
- See `tools/developer_tools/bely-mqtt-message-broker/README.md` for details
- Payara side: `mqtt-rar-1.0.0.rar` connector (`src/lib/`), JNDI `bely/MQTT/resource`; `make mqtt-configuration` then `make configure-mqtt` (or `make configure-mqtt-dev` for the NetBeans Payara)

### Plugins System

BELY supports custom plugins for extending functionality:
- Templates: `tools/developer_tools/logr_plugins/pluginTemplates/`
- Deployment: `make deploy-cdb-plugin` or `make deploy-cdb-plugin-dev`

## Development Workflow

### NetBeans Setup

1. Open NetBeans: `netbeans &`
2. File > Open Project > Select `src/java/LogrPortal`
3. Resolve missing server: Right-click project > "Resolve Missing Server Problem"
4. Add Payara Server pointing to `$LOGR_SUPPORT_DIR/netbeans/payara` (Payara 7, default JDK 25)
5. Copy MariaDB driver to Payara:
   ```bash
   cp src/java/LogrPortal/lib/mariadb-java-client-3.1.0.jar \
      $LOGR_SUPPORT_DIR/netbeans/payara/glassfish/domains/domain1/lib/
   ```
6. Raise the domain heap to `-Xmx4g` (see README) and run project from NetBeans
7. After files change outside the IDE (patches, `git pull`), use Clean and Build: copy-on-save misses them

### Adding New Entities

When adding new database entities (e.g., notification system):

1. Update `db/sql/create_logr_tables.sql` with new table definitions
2. Add static data SQL files to `db/sql/static/` if needed
3. Create JPA `@Entity` class in `portal/model/db/entities/`
4. Create `@Stateless` facade in `portal/model/db/beans/` (extends `AbstractFacade`)
5. Create JSF controller in `portal/controllers/` (extends appropriate base controller)
6. Create XHTML views in `web/views/<entity_name>/`
7. Update database with `make clean-db` or create migration in `db/sql/updates/`

### Database Migrations

Version updates go in `db/sql/updates/updateToYYYY.X.sql` (e.g., `updateTo2025.3.sql`)

## Key Patterns

- **Entity/Facade/Controller**: Standard Java EE pattern - JPA entities, EJB facades for CRUD, JSF controllers for UI
- **Named Queries**: Use JPA `@NamedQuery` annotations on entities for common queries
- **Lazy Loading**: JSF data tables use lazy loading models
- **Session Management**: Session-scoped JSF beans maintain user state
- **REST Authentication**: Token-based auth via `rest/authentication/`
- **MQTT Events**: Notification configurations trigger MQTT messages handled by Python framework

## Important Files

- `Makefile`: Top-level make targets for building, deploying, testing
- `setup.sh`: Environment variable setup (must be sourced)
- `sbin/`: Deployment and utility scripts (`bely_*.sh`; `bely_asadmin_env.sh` authenticates `asadmin` with the admin password file)
- `support/`: git submodule [cdb-bely-support](https://github.com/AdvancedPhotonSource/cdb-bely-support) (runtime installers shared with ComponentDB), pinned to `etc/support.version`; `make support` copies it to `$LOGR_SUPPORT_DIR`
- `src/java/LogrPortal/build.xml`: Ant build file
- `src/java/LogrPortal/nbproject/project.properties`: NetBeans project configuration
- `db/sql/create_logr_tables.sql`: Main database schema

## Notes

- The project is also known as "ComponentDB" or "CDB" in some contexts
- Default database name: `logr` (development: `logr_dev`)
- Application URL after deployment: `https://<hostname>:8181/bely` or `https://<hostname>:8181/cdb`
- The main branch is `master` (not `main`)
- Always run database operations and deployments from the repository root after sourcing `setup.sh`
