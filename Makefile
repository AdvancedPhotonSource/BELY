# Copyright (c) UChicago Argonne, LLC. All rights reserved.
# See LICENSE file.

# The top level makefile. Targets like "all" and "clean"
# are defined in the RULES file.

TOP = .
#SUBDIRS = irmis src
SUBDIRS = src

.PHONY: help
.PHONY: support support-mysql dev-config
.PHONY: db backup db-dev test-db revert-test-db deploy-web-portal undeploy-web-portal
.PHONY: db-dev backup-dev deploy-web-portal-dev undeploy-web-portal-dev
.PHONY: prepare-release release-python-client
.PHONY: mqtt-configuration configure-mqtt configure-mqtt-dev

default:

help:
	@echo "BELY - available make targets"
	@echo ""
	@echo "Setup:"
	@echo "  support               Install support software (Java, Payara, MySQL, etc.)"
	@echo "  support-portal        Install support software for the web portal only"
	@echo "  support-mysql         Install MySQL and deploy mysqld"
	@echo "  support-netbeans      Install NetBeans IDE"
	@echo "  dev-config            Create development configuration"
	@echo "  configuration         Create deployment configuration"
	@echo "  prepare-dev-env       support + db + dev-config"
	@echo ""
	@echo "Database:"
	@echo "  clean-db              Create a clean database with schema"
	@echo "  test-db               Install the test database (preserves the current DB by"
	@echo "                        rename or backup; reverts when manual testing is done)"
	@echo "  revert-test-db        Revert to the DB preserved by test-db/test"
	@echo "  db                    Create the database (interactive)"
	@echo "  backup                Backup the database"
	@echo ""
	@echo "Build & Deploy:"
	@echo "  configure-web-portal  Configure the web portal"
	@echo "  mqtt-configuration    Create the MQTT configuration file (etc/mqtt.conf)"
	@echo "  configure-mqtt        Deploy the MQTT connector (mqtt-rar) and connection pool"
	@echo "  deploy-web-portal     Deploy the web portal"
	@echo "  deploy-cdb-plugin     Deploy a BELY plugin"
	@echo "  unconfigure-web-portal  Unconfigure the web portal"
	@echo "  undeploy-web-portal   Undeploy the web portal"
	@echo ""
	@echo "Testing:"
	@echo "  test                  Run the full test suite (preserves DB, deploys test DB,"
	@echo "                        runs tests, reverts DB)"
	@echo "  test-unit             Run the portal JUnit tests (Maven)"
	@echo "  test-mqtt             Run the MQTT tests against the running portal and broker"
	@echo "  test-plugins          Run plugin utility tests"
	@echo ""
	@echo "Release:"
	@echo "  prepare-release       Bump the version across the repo and scaffold release notes"
	@echo "  release-python-client Build and publish bely-api, bely-cli, and"
	@echo "                        bely-mqtt-framework to PyPI"
	@echo ""
	@echo "Development variants:"
	@echo "  Most Setup/Database/Build & Deploy targets above have a '-dev' counterpart"
	@echo "  (e.g. db-dev, backup-dev, deploy-web-portal-dev) that operates against the"
	@echo "  dev configuration/database instead of the production one."

prepare-release:
	$(TOP)/sbin/bely_prepare_release.py

release-python-client:
	$(TOP)/sbin/bely_release_pip.py

prepare-dev-env: support db dev-config

dev-config:
	$(TOP)/sbin/bely_prepare_dev_config.sh

configuration:
	$(TOP)/sbin/bely_create_configuration.sh

support:
	$(TOP)/sbin/bely_install_support.sh

support-portal:
	$(TOP)/sbin/bely_install_support_portal.sh

support-mysql:
	$(TOP)/sbin/bely_install_support_mysql.sh && $(TOP)/sbin/bely_deploy_mysqld.sh

support-netbeans:
	$(TOP)/sbin/bely_install_support_netbeans.sh

clean-db:
	$(TOP)/sbin/bely_create_db.sh logr $(TOP)/db/sql/clean

test-db:
	$(TOP)/sbin/bely_test_db.sh

revert-test-db:
	$(TOP)/sbin/bely_revert_test_db.sh

test:
	$(TOP)/sbin/bely_test.sh

# MQTT tests against the running portal and broker (no database changes).
test-mqtt:
	$(TOP)/sbin/bely_mqtt_test.sh

# Portal JUnit tests (Maven); no portal or database needed.
test-unit:
	cd $(TOP)/tools/developer_tools/code_testing/BelyPortalTest && mvn test

test-plugins:
	cd $(TOP)/tools/developer_tools/logr_plugins && python -m pytest test/ -v

db:
	$(TOP)/sbin/bely_create_db.sh

backup:
	$(TOP)/sbin/bely_backup_all.sh logr

configure-web-portal: dist
	$(TOP)/sbin/bely_configure_web_portal.sh

mqtt-configuration:
	$(TOP)/sbin/bely_create_mqtt_configuration.sh

configure-mqtt:
	$(TOP)/sbin/bely_configure_mqtt_service.sh

# NetBeans development Payara ($LOGR_SUPPORT_DIR/netbeans/payara, domain1).
configure-mqtt-dev:
	$(TOP)/sbin/bely_configure_mqtt_service.sh --dev

deploy-cdb-plugin:
	$(TOP)/tools/developer_tools/logr_plugins/deploy_plugin.py bely

deploy-web-portal: dist
	$(TOP)/sbin/bely_deploy_web_portal.sh

unconfigure-web-portal:
	$(TOP)/sbin/bely_unconfigure_web_portal.sh

undeploy-web-portal:
	$(TOP)/sbin/bely_undeploy_web_portal.sh

configuration-dev:
	$(TOP)/sbin/bely_create_configuration.sh cdb_dev

db-dev:
	$(TOP)/sbin/bely_create_db.sh logr_dev

clean-db-dev:
	$(TOP)/sbin/bely_create_db.sh logr_dev $(TOP)/db/sql/clean

backup-dev:
	$(TOP)/sbin/bely_backup_all.sh logr_dev

deploy-cdb-plugin-dev:
	$(TOP)/tools/developer_tools/logr_plugins/deploy_plugin.py cdb_dev

deploy-web-portal-dev: dist 
	$(TOP)/sbin/bely_deploy_web_portal.sh cdb_dev Dev

configure-web-portal-dev: dist
	$(TOP)/sbin/bely_configure_web_portal.sh cdb_dev

unconfigure-web-portal-dev:
	$(TOP)/sbin/bely_unconfigure_web_portal.sh cdb_dev

undeploy-web-portal-dev:
	$(TOP)/sbin/bely_undeploy_web_portal.sh cdb_dev

include $(TOP)/tools/make/RULES_CDB
