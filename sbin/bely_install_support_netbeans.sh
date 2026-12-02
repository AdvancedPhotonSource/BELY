#!/bin/bash

# Copyright (c) UChicago Argonne, LLC. All rights reserved.
# See LICENSE file.


MY_DIR=`dirname $0` && cd $MY_DIR && MY_DIR=`pwd`
if [ -z "${LOGR_ROOT_DIR}" ]; then
    LOGR_ROOT_DIR=$MY_DIR/..
fi
LOGR_SHORT_HOSTNAME=`hostname -s`
LOGR_INSTALL_DIR=${LOGR_INSTALL_DIR:=$LOGR_ROOT_DIR/..}
LOGR_SUPPORT_DIR=${LOGR_SUPPORT_DIR:=$LOGR_INSTALL_DIR/support-$LOGR_SHORT_HOSTNAME}

execute() {
    echo "Executing: $@"
    eval "$@"
}

echo "Creating new CDB support directory $LOGR_SUPPORT_DIR."
cd `dirname $LOGR_SUPPORT_DIR`
execute cp -R $LOGR_ROOT_DIR/support/* $LOGR_SUPPORT_DIR

cd $LOGR_SUPPORT_DIR
execute $LOGR_SUPPORT_DIR/bin/install_netbeans.sh
