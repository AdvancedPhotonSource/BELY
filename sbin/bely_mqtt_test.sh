#!/bin/bash

# Copyright (c) UChicago Argonne, LLC. All rights reserved.
# See LICENSE file.

#
# Runs the MQTT integration tests against a deployed portal and a running broker.
#
# Prerequisites (not handled by this script):
#   - an MQTT broker reachable by both Payara and this shell
#   - Payara connector resource bely/MQTT/resource configured
#     (sbin/bely_create_mqtt_configuration.sh, sbin/bely_configure_mqtt_service.sh)
#   - portal deployed at http://localhost:8080/bely using the test database
#   - a Python environment with paho-mqtt (v2), pytest, the generated belyApi
#     client and, for the UI tests, selenium
#
# This script never provisions a broker, reconfigures Payara, replaces the
# database, builds, deploys or restarts services.
#
# Environment:
#   BELY_TEST_MQTT=false        skip all MQTT tests
#   BELY_TEST_MQTT_HOST         broker host (default localhost)
#   BELY_TEST_MQTT_PORT         broker port (default 1883)
#   BELY_TEST_MQTT_USERNAME     optional broker username
#   BELY_TEST_MQTT_PASSWORD     optional broker password
#   BELY_TEST_MQTT_TIMEOUT      seconds to wait for connect/messages (default 10)
#   BELY_TEST_MQTT_SKIP_SELENIUM=true   run only the API MQTT tests
#
# Usage:
#
# $0 [extra pytest args]
#

MY_DIR=`dirname $0` && cd $MY_DIR && MY_DIR=`pwd`
LOGR_DIST_DIR=`cd $MY_DIR/.. && pwd`

if [ -z "${LOGR_ROOT_DIR}" ]; then
    if [ ! -f $LOGR_DIST_DIR/setup.sh ]; then
        echo "Environment file $LOGR_DIST_DIR/setup.sh does not exist."
        exit 2
    fi
    . $LOGR_DIST_DIR/setup.sh > /dev/null
fi

API_CLIENT_PATH=$LOGR_DIST_DIR/tools/developer_tools/python-client
SELENIUM_PATH=$LOGR_DIST_DIR/tools/developer_tools/portal_testing/PythonSeleniumTest

# Shared helper (mqtt_test_support) lives in the API test directory.
export PYTHONPATH="$API_CLIENT_PATH/packages/api:$API_CLIENT_PATH/test${PYTHONPATH:+:$PYTHONPATH}"

if ! command -v pytest > /dev/null; then
    echo "pytest is not on PATH; activate the test environment first."
    exit 2
fi

PYTHON_CMD=`command -v python || command -v python3`
if ! $PYTHON_CMD -c "import paho.mqtt" > /dev/null 2>&1; then
    echo "Warning: paho-mqtt is not importable; MQTT tests will be skipped."
fi

HEADER_TEXT='****************'
PRINTF_HEADER="\n\n$HEADER_TEXT Starting %s $HEADER_TEXT\n\n\n"

result=0

printf "$PRINTF_HEADER" "API MQTT Tests"
cd $API_CLIENT_PATH
pytest test/mqtt_test.py -rs "$@" || result=1

skip_selenium=`echo "$BELY_TEST_MQTT_SKIP_SELENIUM" | tr "[:upper:]" "[:lower:]"`
if [[ "$skip_selenium" == "true" ]]; then
    printf "\nSkipping Selenium MQTT tests (BELY_TEST_MQTT_SKIP_SELENIUM=true).\n"
elif ls $SELENIUM_PATH/tests/test_mqtt_*.py > /dev/null 2>&1; then
    printf "$PRINTF_HEADER" "Selenium MQTT Tests"
    cd $SELENIUM_PATH
    # Serial on purpose: the tests drain and match events on a shared subscription.
    pytest tests/ -m mqtt -p no:xdist -rs "$@" || result=1
fi

exit $result
