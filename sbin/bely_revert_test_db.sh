#!/bin/bash

# Copyright (c) UChicago Argonne, LLC. All rights reserved.
# See LICENSE file.

#
# Script to revert to the database preserved by bely_test_db.sh or bely_test.sh.
#
# Usage:
#
# $0
#

MY_DIR=`cd \`dirname $0\` && pwd`
. $MY_DIR/lib/bely_test_db_lib.sh

if [ ! -f $LOGR_TEST_DB_STATE_FILE ]; then
    echo "No preserved database recorded ($LOGR_TEST_DB_STATE_FILE); nothing to revert."
    exit 0
fi
cat $LOGR_TEST_DB_STATE_FILE
bely_read_db_password
bely_revert_db || exit 1
