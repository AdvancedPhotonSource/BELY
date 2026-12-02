#!/bin/bash

# Copyright (c) UChicago Argonne, LLC. All rights reserved.
# See LICENSE file.


MY_DIR=`dirname $0` && cd $MY_DIR && MY_DIR=`pwd`
if [ -z "${LOGR_ROOT_DIR}" ]; then
    LOGR_ROOT_DIR=$MY_DIR/..
fi
LOGR_INSTALL_DIR=$LOGR_ROOT_DIR/..
LOGR_SHORT_HOSTNAME=`hostname -s`

# Same default as setup.sh, so 'make support' works before setup.sh is sourced.
if [ -z "$CDB_BELY_SUPPORT_GLASSFISH_ADMIN_PASSWORD_FILE" ]; then
    export CDB_BELY_SUPPORT_GLASSFISH_ADMIN_PASSWORD_FILE=`cd $LOGR_INSTALL_DIR && pwd`/etc/glassfish.admin.$LOGR_SHORT_HOSTNAME.passwd
fi

# Check support directory
if [ -z $LOGR_SUPPORT_DIR ]; then
    export LOGR_SUPPORT_DIR=$LOGR_INSTALL_DIR/support-$LOGR_SHORT_HOSTNAME
    if [ -d $LOGR_SUPPORT_DIR ]; then
        cd $LOGR_SUPPORT_DIR
	export LOGR_SUPPORT_DIR=`pwd`
    fi
fi

# Check data directory
if [ -z $LOGR_DATA_DIR ]; then
    export LOGR_DATA_DIR=$LOGR_INSTALL_DIR/data
    if [ -d $LOGR_DATA_DIR ]; then
        cd $LOGR_DATA_DIR
	export LOGR_DATA_DIR=`pwd`
    fi
fi

execute() {
    echo "Executing: $@"
    eval "$@"
}

. $MY_DIR/bely_support_copy.sh

# Running processes (e.g. Payara) keep support files open; on NFS rm -rf then leaves
# directories behind and the new JDK gets nested inside the old one.
if pgrep -f "$LOGR_SUPPORT_DIR/" > /dev/null 2>&1; then
    echo "Processes are still running from $LOGR_SUPPORT_DIR:"
    pgrep -fl "$LOGR_SUPPORT_DIR/" 2>/dev/null || pgrep -f "$LOGR_SUPPORT_DIR/"
    echo "Stop them first (e.g. ./etc/init.d/bely-glassfish stop) and re-run."
    exit 1
fi

echo "Creating new BELY support directory $LOGR_SUPPORT_DIR."
cd `dirname $LOGR_SUPPORT_DIR`
bely_copy_support

cd $LOGR_SUPPORT_DIR
echo "Building support in $PWD"

execute $LOGR_SUPPORT_DIR/bin/clean_all.sh
execute $LOGR_SUPPORT_DIR/bin/install_minimal.sh

if [ ! -d $LOGR_DATA_DIR ]; then
    echo "Creating data directories in $LOGR_DATA_DIR"
    mkdir -p "$LOGR_DATA_DIR/log"
    mkdir -p "$LOGR_DATA_DIR/propertyValue"
fi
