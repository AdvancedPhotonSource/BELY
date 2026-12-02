# Update BELY v2026.10 to the next release
This release moves the platform from Payara 5 / Java 11 to Payara 7 (Jakarta EE 11) / Java 25, so the
**support software must be rebuilt**. It also moves the support installers to a shared submodule and renames
the deployment scripts. There are no database changes.

The old Payara domain is not migrated: the JDBC pool, SSL certificate, MQTT connector, plugins, and any manual
domain tweaks are set up again on the new `production` domain.

## What changed
- **Platform:** Payara 7.2026.11 (Jakarta EE 11), Eclipse Temurin 25, PrimeFaces 16, OmniFaces 5. Versions are
  set in `support/bin/versions.sh`.
- **Support submodule:** `support/` is now the shared
  [cdb-bely-support](https://github.com/AdvancedPhotonSource/cdb-bely-support) repository, pinned to the tag in
  `etc/support.version`. Git checkouts need `git submodule update --init`; release tarballs leave `support/` empty
  and `make support` fetches the tag with `git clone` (the host needs `git` and GitHub access).
- **Scripts renamed** from `cdb_*`/`cdb-*` to `bely_*`/`bely-*`. Update cron jobs, systemd units or rc links
  that call them:

  | Old | New |
  |---|---|
  | `sbin/cdb_<name>.sh` | `sbin/bely_<name>.sh` (same `<name>`, e.g. `bely_backup_all.sh`, `bely_update_glassfish_ssl.sh`) |
  | `etc/init.d/cdb-glassfish` | `etc/init.d/bely-glassfish` |
  | `etc/init.d/cdb-mysqld` | `etc/init.d/bely-mysqld` |

- **Variables:** `sbin` and `etc/init.d` use `LOGR_*` only (`CDB_*` names are no longer read). Some scripts
  (backups, cert scripts) used to ignore `etc/<db>.deploy.conf` and now read it.
- **Payara admin password file:** `make support` saves the admin password per deployment to
  `$CDB_BELY_SUPPORT_GLASSFISH_ADMIN_PASSWORD_FILE` (default
  `$LOGR_INSTALL_DIR/etc/glassfish.admin.<short-hostname>.passwd`, owner-only), and `asadmin` calls from
  `make`/`sbin` use it instead of `~/.gfclient`. The `.expect` password scripts are gone; old `~/.gfclient`
  entries can be removed.
- **MQTT:** the connector is now `mqtt-rar-1.0.0.rar`, deployed with `make configure-mqtt`
  (`make mqtt-configuration` creates `etc/mqtt.conf` if missing).
- **Removed:** the Python web service (`src/python`, `sbin/cdbWebService.py`, `etc/init.d/cdb-web-service`,
  `make deploy-web-service`/`undeploy-web-service`), the `bin/cdb-*` commands (use `bely-cli`), Python plugin
  support in the plugin tools, and `sbin/cdb_attachment_cleanup.py`.
- **Local admin password hashing** (`make clean-db`/`test-db`, `sbin/bely_set_user_password.sh`) now uses
  `sbin/bely_crypt_password.py` and writes the same format the portal verifies.

# Update Instructions
## Download
```sh
cd $LOGR_INSTALL_DIR
# git: git pull && git submodule update --init
# or download and unpack the release tarball next to the old distribution
source setup.sh
```

## Update
1. Back up the database while the old installation is still running
```sh
make backup
# Copy aside so a later same-day backup doesn't overwrite it.
cp -r $LOGR_INSTALL_DIR/backup/logr/`date +%Y%m%d` $LOGR_INSTALL_DIR/backup/logr/`date +%Y%m%d`-2026.10
```

2. Stop the old Payara 5 domain (old script name, last time)
```sh
./etc/init.d/cdb-glassfish stop
```

3. Rebuild the support software
```sh
# Keep the old support tree until the new install is verified.
mv $LOGR_INSTALL_DIR/support-`hostname -s` $LOGR_INSTALL_DIR/support-`hostname -s`-2026.10
make support                 # prompts for new Payara master and admin passwords
                             # admin password saved to $CDB_BELY_SUPPORT_GLASSFISH_ADMIN_PASSWORD_FILE
# make support-mysql         # only if using the bundled MariaDB
# make support-netbeans      # development hosts only
source setup.sh              # pick up the new Java/Payara on PATH
```
Versions can be overridden from the environment (e.g. `PAYARA_VERSION=... make support`). `make support` refuses to
run while Payara still uses the support directory.

If the database is served by the bundled MariaDB from the old support tree, either rebuild it with
`make support-mysql` and restore the backup, or start it from the old tree (`etc/init.d/cdb-mysqld` of the previous
distribution) until it is moved.

4. Configure the new Payara domain
```sh
make configure-web-portal    # JDBC pool/resource on the new domain
make configure-mqtt          # only if MQTT/notifications are used (deploys mqtt-rar 1.0.0)
```

5. Redeploy plugins in use (they were rebuilt for Jakarta EE)
```sh
make deploy-cdb-plugin
```

6. Deploy the portal and start it with the new init script
```sh
make deploy-web-portal
# later restarts: ./etc/init.d/bely-glassfish {start|stop|restart}
```

7. Optional: re-apply a real SSL certificate (prompts for the new master password)
```sh
./sbin/bely_update_glassfish_ssl.sh KEY_FILE CRT_FILE
```

8. Restart the MQTT notification service if used, then verify: load the portal's About page and confirm the new
   version, open a logbook, and add an entry. Once verified, the old `support-<hostname>-2026.10` directory can be
   removed.

## Notes
- **CA config:** `etc/cdb.openssl.cnf` generated by older releases refers to `$ENV::CDB_INSTALL_DIR`. Before
  using `sbin/bely_create_{ca,server_cert,user_cert}.sh`, change it to `$ENV::LOGR_INSTALL_DIR` (or delete the
  file; `bely_create_ca.sh` regenerates it from the template).
- **Web service:** if a host still runs the old Python web service, stop it with the old
  `etc/init.d/cdb-web-service stop` from the previous distribution and remove its rc links.
- **Sharing Payara with ComponentDB:** point `LOGR_SUPPORT_DIR` and `CDB_BELY_SUPPORT_GLASSFISH_ADMIN_PASSWORD_FILE`
  at CDB's values before `source setup.sh`; both apps use one `production` domain on different context roots.
  Running `make support` from either application rebuilds the shared domain; redeploy and reconfigure both afterwards.
- The Payara data grid (Hazelcast) now starts at port 6900 instead of 5900, which clashed with VNC / macOS Screen
  Sharing. Ports 4900 and 6900 are used; block them in the firewall if the host is reachable from untrusted networks.
- Keystores are now PKCS12 (`keystore.p12`, `cacerts.p12`); `bely_update_glassfish_ssl.sh` handles both formats.
- The `production` domain gets a 4 GB maximum / 1 GB initial heap. Override with `PAYARA_HEAP_MAX` /
  `PAYARA_HEAP_MIN` when running `make support` (e.g. `PAYARA_HEAP_MAX=8g make support`).
- Custom code or plugins built against `javax.*` must be migrated to `jakarta.*`.
