# BELY Portal Selenium Tests

pytest + Selenium GUI tests for the BELY portal, ported from the ComponentDB framework
(`ComponentDB/tools/developer_tools/portal_testing/PythonSeleniumTest`).

## Layout

| Path | Purpose |
| --- | --- |
| `tests/base.py` | `BelyPortalTestCase`: starts Chrome, logs in, saves failure artifacts, download helpers |
| `tests/conftest.py` | `mqtt` marker, per-test failure logs in `test-failures/` |
| `tests/test_*.py` | Test modules, grouped by feature area |
| `belySeleniumModules/belySeleniumModuleBase.py` | Shared page helpers: ajax/UI idle waits, clicks with retry, growls, data tables, uploads |
| `belySeleniumModules/diagnosticWait.py` | `WebDriverWait` that explains timeouts and saves screenshot + page source |
| `belySeleniumModules/config.py` | Portal URL, credentials and headless switch (environment overrides) |
| `belySeleniumModules/<area>.py` | Page modules (portal, logbook, search, ...) |
| `data/` | Upload fixtures (`AnlLogo.png`) |

## Requirements

- Python 3.10+
- Chrome or Chromium (Selenium Manager downloads a matching driver on first start)
- A running portal deployed from NetBeans, using the test database (`make test-db`, then restart Payara)

Create the local Conda environment (git-ignored) and install the dependencies:

```sh
cd tools/developer_tools/portal_testing/PythonSeleniumTest
conda create -p ./conda-env python=3.12
conda activate ./conda-env
python -m pip install -r requirements.txt
```

## Running

Full suite (backs up the DB, deploys the test DB, runs unit, API and GUI tests) from the repository root:

```sh
source setup.sh
make test
```

Only the GUI tests, against an already running portal with the test database:

```sh
cd tools/developer_tools/portal_testing/PythonSeleniumTest
pytest tests/ -n auto --dist loadfile --reruns 1 --reruns-delay 1 -rR -m "not mqtt"
BELY_TEST_HEADLESS=false pytest tests/test_portal.py    # watch it in a browser window
```

Brute tests (`tests/test_brute.py`, marker `brute`) repeat a UI interaction with random choices and verify
the state after every round, e.g. the System dropdown on the log document create and search pages
(replace or add a system, then select all and unselect one per round; click outside and check the
selection after every change). They run with the standard suite. Run only
them, visible, against another server:

```sh
BELY_TEST_URL=https://otherhost:8181/bely BELY_TEST_HEADLESS=false pytest tests/test_brute.py -p no:xdist -v -s
pytest tests/ -m brute    # every brute test
```

Each test prints its seed; `BELY_TEST_BRUTE_SEED=<seed>` replays the same choices and
`BELY_TEST_BRUTE_ITERATIONS` (default 5) sets the number of rounds.

MQTT tests are marked `mqtt`, change shared state and run serially (`pytest tests/ -m mqtt -p no:xdist`,
or `sbin/bely_mqtt_test.sh` from the repository root, which runs the API MQTT tests first). They skip when
`BELY_TEST_MQTT=false`, `paho-mqtt` is missing or the broker is unreachable. Broker settings: `BELY_TEST_MQTT_HOST`,
`BELY_TEST_MQTT_PORT` (default `localhost:1883`), `BELY_TEST_MQTT_USERNAME`/`_PASSWORD`, `BELY_TEST_MQTT_TIMEOUT`.

| Topic | Covered by |
| --- | --- |
| `bely/add`, `bely/update`, `bely/delete` | API `mqtt_test.py` (documents, entries) and UI document add |
| `bely/logEntry/{Add,Update,Delete}` | API `mqtt_test.py`; UI add in `test_mqtt_logbook.py` |
| `bely/logEntryReply/{Add,Update,Delete}` | API `mqtt_test.py` |
| `bely/search` | API `mqtt_test.py` |
| `bely/logReaction/{Add,Delete}` | UI only, `test_mqtt_logbook.py` (no REST route) |
| `bely/notification/test` | UI only, `test_mqtt_logbook.py` (no REST route) |

The notification test publishes a test event for a `mailto:` configuration of `logr`; a running
`bely-mqtt-message-broker` with the apprise handler would try to send that mail.

### Environment

| Variable | Default |
| --- | --- |
| `BELY_TEST_URL` | `http://localhost:8080/bely` |
| `BELY_TEST_HEADLESS` | `true` |
| `BELY_TEST_ADMIN_USERNAME` / `BELY_TEST_ADMIN_PASSWORD` | `logr` / `logr` |
| `BELY_TEST_USER_USERNAME` / `BELY_TEST_USER_PASSWORD` | `user` / `user` |
| `BELY_TEST_BRUTE_ITERATIONS` / `BELY_TEST_BRUTE_SEED` | `5` / random |

## Failure artifacts

Failed (and rerun) tests write to `test-failures/` (git-ignored), named `<TestClass.test>-<timestamp>-…`:

- `.log`: the pytest failure report (traceback plus captured stdout/stderr/log).
- `.png` / `.html`: screenshot and page source captured when a wait times out or the test raises. The timeout
  message also lists the current URL, visible growl/error messages, loading dialog state and browser console errors.

## Writing tests

- Put page interactions in a `belySeleniumModules/<area>.py` class extending `BelySeleniumModuleBase`; keep
  assertions in `tests/`.
- Use element ids. When a view lacks one, add an `id` attribute to the XHTML (no behaviour change).
- Avoid PrimeFaces-internal DOM paths; match by class (e.g. `ui-fileupload-upload`) so tests survive PF upgrades.
- Create uniquely named data (`uuid` suffix) and clean it up, so tests can run in parallel (`--dist loadfile`).

## Updating the test database

```sh
cd $LOGR_ROOT_DIR
make test-db
# Restart Payara, make the changes in the portal, then:
make backup
cp $LOGR_INSTALL_DIR/backup/logr/`date +%Y%m%d`/populate* $LOGR_ROOT_DIR/db/sql/test
```
