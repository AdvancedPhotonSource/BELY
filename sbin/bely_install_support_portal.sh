#!/bin/bash

# Copyright (c) UChicago Argonne, LLC. All rights reserved.
# See LICENSE file.


MY_DIR=`dirname $0` && cd $MY_DIR && MY_DIR=`pwd`
if [ -z "${LOGR_ROOT_DIR}" ]; then
    LOGR_ROOT_DIR=$MY_DIR/..
fi
LOGR_INSTALL_DIR=$LOGR_ROOT_DIR/..
LOGR_SHORT_HOSTNAME=`hostname -s`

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

echo "Creating new CDB support directory $LOGR_SUPPORT_DIR."
cd `dirname $LOGR_SUPPORT_DIR`
execute cp -R $LOGR_ROOT_DIR/support $LOGR_SUPPORT_DIR

cd $LOGR_SUPPORT_DIR
echo "Building support in $PWD"

execute $LOGR_SUPPORT_DIR/bin/clean_all.sh
execute $LOGR_SUPPORT_DIR/bin/install_all_portal.sh

if [ ! -d $LOGR_DATA_DIR ]; then
    echo "Creating data directories in $LOGR_DATA_DIR"
    mkdir -p "$LOGR_DATA_DIR/log"
    mkdir -p "$LOGR_DATA_DIR/propertyValue"
fi
