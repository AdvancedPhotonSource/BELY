#!/bin/bash

# Copyright (c) UChicago Argonne, LLC. All rights reserved.
# See LICENSE file.

#
# Script to install the test database for manual testing.
# Preserves the current database (rename or backup), deploys the test database,
# and reverts once manual testing is done (now or later via bely_revert_test_db.sh).
#
# Usage:
#
# $0
#

MY_DIR=`cd \`dirname $0\` && pwd`
. $MY_DIR/lib/bely_test_db_lib.sh

bely_read_db_password
bely_preserve_db || exit 1
bely_deploy_test_db || exit 1

[ -f $LOGR_TEST_DB_STATE_FILE ] || exit 0

printf "\nRestart Payara so it uses the test database and do your manual testing.\n"
bely_prompt_revert_db "Manual testing done? Revert to the original database now? (n keeps the test database for later)"
