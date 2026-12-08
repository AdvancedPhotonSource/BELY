#!/bin/bash

# Copyright (c) UChicago Argonne, LLC. All rights reserved.
# See LICENSE file.

#
# Shared helpers for swapping the test database in and reverting to the original.
# Sourced by bely_test.sh, bely_test_db.sh and bely_revert_test_db.sh.
# The preserve state is saved to a file so the revert can happen in a later session.
#

# Resolve sbin/ (parent of sbin/lib/) where the invoked scripts live.
LOGR_SBIN_DIR=`cd \`dirname ${BASH_SOURCE[0]}\`/.. && pwd`
LOGR_TEST_DB_DIST_DIR=`cd $LOGR_SBIN_DIR/.. && pwd`
if [ -z "$LOGR_INSTALL_DIR" ]; then
    . $LOGR_TEST_DB_DIST_DIR/setup.sh > /dev/null
fi
LOGR_TEST_DB_NAME=logr
LOGR_TEST_DB_STATE_FILE=$LOGR_INSTALL_DIR/var/${LOGR_TEST_DB_NAME}.test_db.state

bely_read_db_password() {
    if [ -z "$db_password" ]; then
        echo -n "Database root password: "
        read -s db_password
        echo
    fi
}

bely_revert_hint() {
    echo "Revert to the original database with: make revert-test-db"
}

# Prompt for how to preserve the current database and do it.
bely_preserve_db() {
    if [ -f $LOGR_TEST_DB_STATE_FILE ]; then
        echo "A previous test database session has not been reverted:"
        cat $LOGR_TEST_DB_STATE_FILE
        bely_revert_hint
        return 1
    fi

    printf "\nPreserve the current $LOGR_TEST_DB_NAME database while the test database is installed?\n"
    printf "  [R]ename it aside and rename it back afterwards (default; fast, no data copy)\n"
    printf "  [B]ack up and restore from the dump\n"
    printf "  [N]o, overwrite it\n"
    printf "Choice [R/b/n]: "
    read -r preserve_response

    local timestamp=`date +%Y%m%d%H%M%S`
    local mode ref
    case "$preserve_response" in
        [Nn]*) return 0 ;;
        [Bb]*)
            mode=backup
            ref=$LOGR_INSTALL_DIR/backup/$LOGR_TEST_DB_NAME/pretest_$timestamp
            $LOGR_SBIN_DIR/bely_backup_db.sh $LOGR_TEST_DB_NAME $ref || return 1
            ;;
        *)
            mode=rename
            ref=${LOGR_TEST_DB_NAME}_pretest_$timestamp
            echo $db_password | $LOGR_SBIN_DIR/bely_rename_db.sh $LOGR_TEST_DB_NAME $ref || return 1
            ;;
    esac

    mkdir -p `dirname $LOGR_TEST_DB_STATE_FILE`
    printf "preserve_mode=$mode\npreserve_ref=$ref\n" > $LOGR_TEST_DB_STATE_FILE
}

bely_deploy_test_db() {
    if ! yes $db_password | $LOGR_SBIN_DIR/bely_create_db.sh $LOGR_TEST_DB_NAME $LOGR_TEST_DB_DIST_DIR/db/sql/test; then
        echo "Test database creation failed."
        [ -f $LOGR_TEST_DB_STATE_FILE ] && bely_revert_hint
        return 1
    fi
}

# Restore the original database recorded in the state file.
bely_revert_db() {
    if [ ! -f $LOGR_TEST_DB_STATE_FILE ]; then
        echo "No preserved database recorded; the test database remains installed as $LOGR_TEST_DB_NAME."
        return 0
    fi
    local preserve_mode preserve_ref
    . $LOGR_TEST_DB_STATE_FILE

    case "$preserve_mode" in
        rename)
            echo $db_password | $LOGR_SBIN_DIR/bely_rename_db.sh $preserve_ref $LOGR_TEST_DB_NAME --replace || return 1
            ;;
        backup)
            yes $db_password | $LOGR_SBIN_DIR/bely_create_db.sh $LOGR_TEST_DB_NAME $preserve_ref || return 1
            ;;
        *)
            echo "Unknown preserve mode '$preserve_mode' in $LOGR_TEST_DB_STATE_FILE"
            return 1
            ;;
    esac
    rm -f $LOGR_TEST_DB_STATE_FILE
    echo "Original $LOGR_TEST_DB_NAME database restored; restart Payara to reconnect."
}

# Ask whether to revert now; otherwise leave the state for a later revert.
bely_prompt_revert_db() {
    [ -f $LOGR_TEST_DB_STATE_FILE ] || { bely_revert_db; return; }
    printf "$1 [Y/n] "
    read -r revert_response
    case "$revert_response" in
        [Nn]*)
            echo "The test database remains installed as $LOGR_TEST_DB_NAME."
            bely_revert_hint
            ;;
        *) bely_revert_db ;;
    esac
}
