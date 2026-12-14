# Release next

## Platform

- Upgrade to Payara 7.2026.11 (Jakarta EE 11) and Java 25 (Eclipse Temurin). The support software must be rebuilt; see the [update guide](../update/next.md).
- Upgrade to PrimeFaces 16.0.2, PrimeFaces Extensions 16.0.2 and OmniFaces 5.5.7, and move the code from `javax.*` to `jakarta.*`.
- Upgrade the bundled libraries to the ComponentDB versions (Jackson 2.19, Swagger 2.2.52, POI 5.5, log4j 2.26, snakeyaml 2.6, commons libraries).
- Deploy the MQTT connector `mqtt-rar` 1.0.0 with the new `make mqtt-configuration`, `make configure-mqtt` and `make configure-mqtt-dev` targets.
- Port all plugins to Jakarta EE and PrimeFaces 16.
- Allow plugins to provide routable `.xhtml` views under `pages/`, including custom logbook list and create pages configured by setting a logbook type's **Custom List** to `plugin:<pluginName>`, with an `exampleLogbookCreate` example plugin.
- Development uses NetBeans 32 on JDK 25.

### Behaviour changes

| Area | Before | Now |
|---|---|---|
| List filter dropdowns | PrimeFaces `filterOptions` | Dropdown in the column filter |
| Upload size and type limits | Checked on the server, custom messages | Checked in the browser, PrimeFaces messages |
| Login fields | Watermark text | Placeholder text |
| View-scoped pages | Page state released when the browser tab unloads | Released on navigation or when the session's view limit is reached |
| User settings table | Ignored items-per-page and dropped filters | Honours items-per-page and keeps filters |
| Item view and import forms | Regular form posts | Multipart form posts (needed by file uploads) |
| Loading indicator | "Loading Results... Please Wait..." with an animated GIF | Spinner with "Loading…" in a rounded box, page dimmed |
| Dialogs, tables and forms | PrimeFaces 11 look | PrimeFaces 16 look; paginators above and below tables |

## Support and Deployment

- Move the runtime installers to the shared [cdb-bely-support](https://github.com/AdvancedPhotonSource/cdb-bely-support) repository, included as a git submodule at `support/`. Clone with `git clone --recurse-submodules`.
- Store the Payara admin password in a per-deployment file instead of `~/.gfclient`, so deployments sharing a home directory no longer overwrite each other's login.
- Allow BELY and ComponentDB to share one support directory and Payara domain.
- Rename deployment scripts from `cdb_*` to `bely_*` and init scripts from `cdb-*` to `bely-*`. Update any cron jobs or service links that call them.

  | Before | Now |
  |---|---|
  | `sbin/cdb_<name>.sh` | `sbin/bely_<name>.sh` |
  | `etc/init.d/cdb-glassfish` | `etc/init.d/bely-glassfish` |
  | `etc/init.d/cdb-mysqld` | `etc/init.d/bely-mysqld` |

- Use `LOGR_*` environment variables consistently in deployment scripts.
- Pin `asadmin` to the support JDK.
- Prevent `make support` from running while Payara is still using the support directory.
- Support PKCS12 keystores when installing SSL certificates.

## Removed

- Remove the legacy Python web service and its deployment targets.
- Remove the `bin/cdb-*` command-line tools. Use `bely-cli` instead.
- Remove Python plugin support from the plugin tools.

## Testing and Development

- Add a Selenium GUI test suite for the portal.
- Expand the REST API tests.
- Add end-to-end MQTT tests.
- Add Maven-based Java unit tests.
- Add `make test` to run all test suites, plus `make test-unit`, `make test-mqtt` and `make test-plugins`.
- Preserve the current database during `make test` and `make test-db` by renaming or backing it up, and add `make revert-test-db` and `sbin/bely_rename_db.sh` to restore it.
- Add a brute-force Selenium stress test and unit/Selenium tests for the plugin framework and custom logbook lists.
- Add developer documentation for the plugin framework.
- Run the Java unit tests in GitHub Actions on JDK 25.
- Update the Selenium tests for PrimeFaces 16 dialogs and paginators.

## Bug Fixes

- Fix the system log level filter showing no entries.
- Fix property type, source and user lists skipping their page setup actions.
- Fix "Select" placeholder options being submitted as a value.
- Fix the Faces flash cookie being lost on large pages.
- Fix an LDAP login error when the user lookup returns no result.
- Remove log noise: file upload enctype warnings, missing-attachment EJB exceptions, PDF export and Excel export messages, and user role settings errors.
- Fix an error when opening the search page from a bookmark or external link.
- Fix local admin passwords set by `make clean-db` and `bely_set_user_password.sh` not being accepted by the portal.
- Fix broken action links and header logo loading on plugin-hosted and nested views by using context-relative paths and JSF resource lookup.
- Fix the SSL certificate script reading the wrong certificate file argument.
- Fix backup and certificate scripts ignoring deployment configuration.
