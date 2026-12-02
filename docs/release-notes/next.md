# Release next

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
- Add `make test` to run all test suites, plus `make test-unit` and `make test-mqtt`.
- Run the Java unit tests in GitHub Actions.

## Bug Fixes

- Fix an error when opening the search page from a bookmark or external link.
- Fix local admin passwords set by `make clean-db` and `bely_set_user_password.sh` not being accepted by the portal.
- Fix the SSL certificate script reading the wrong certificate file argument.
- Fix backup and certificate scripts ignoring deployment configuration.
