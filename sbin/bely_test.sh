#!/bin/bash

# Copyright (c) UChicago Argonne, LLC. All rights reserved.
# See LICENSE file.

#
# Script to run tests for the BELY Portal and API
# Preserves the current database (rename or backup), deploys the test database, runs unit,
# API and Selenium tests and reverts to the original. To be used only within a development environment
# with BELY running in Payara.
#
# Environment:
#   BELY_TEST_MQTT=false   skip the MQTT tests (API and Selenium)
#
# Usage:
#
# $0
#

CURRENT_DIR=`pwd`
MY_DIR=`dirname $0` && cd $MY_DIR && MY_DIR=`pwd`
cd $MY_DIR/..
LOGR_DIST_DIR=`pwd`
cd $CURRENT_DIR

. $MY_DIR/lib/bely_test_db_lib.sh

bely_read_db_password
bely_preserve_db || exit 1
bely_deploy_test_db || exit 1

printf "\nRestart Payara so it uses the newly deployed test database, then press enter to continue..."
read -r

# Regenerate the API with current code base
API_CLIENT_PATH=$LOGR_DIST_DIR/tools/developer_tools/python-client
export PYTHONPATH="$API_CLIENT_PATH/packages/api${PYTHONPATH:+:$PYTHONPATH}"
cd $API_CLIENT_PATH
./generatePyClient.sh http://localhost:8080/bely

HEADER_TEXT='****************'
PRINTF_HEADER="\n\n$HEADER_TEXT Starting %s Test $HEADER_TEXT\n\n\n"

printf "$PRINTF_HEADER" "Unit Tests"
cd $LOGR_DIST_DIR/tools/developer_tools/code_testing/BelyPortalTest
mvn test

printf "$PRINTF_HEADER" "API"
cd $API_CLIENT_PATH
pytest test/

printf "$PRINTF_HEADER" "Selenium"
cd $LOGR_DIST_DIR/tools/developer_tools/portal_testing/PythonSeleniumTest

# Selenium Manager resolves and downloads a compatible driver when Chrome starts.
# MQTT UI tests mutate shared state, so they are excluded here and run serially below.
pytest tests/ -n auto --dist loadfile --reruns 1 --reruns-delay 1 -rR -m "not mqtt"

# API MQTT tests already ran with the API suite; both skip when BELY_TEST_MQTT=false
# or the broker is unreachable.
printf "$PRINTF_HEADER" "Selenium MQTT"
pytest tests/ -m mqtt -p no:xdist -rsR

printf "\n\n"
bely_prompt_revert_db "Revert to the original database?"

cd $CURRENT_DIR
