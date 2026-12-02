#!/bin/bash

# Copyright (c) UChicago Argonne, LLC. All rights reserved.
# See LICENSE file.


#
# Script used for updating scaled portal images (used for thumbnails and gallery) for images and viewable documents.
#
# Usage:
#
# $0 [LOGR_DB_NAME | LOGR_DATA_DIR | ATTACHMENT_FILE_PATH]
#

MY_DIR=`dirname $0` && cd $MY_DIR && MY_DIR=`pwd`
if [ -z "${LOGR_ROOT_DIR}" ]; then
    LOGR_ROOT_DIR=$MY_DIR/..
fi
LOGR_ENV_FILE=${LOGR_ROOT_DIR}/setup.sh
if [ ! -f ${LOGR_ENV_FILE} ]; then
    >&2 echo "Environment file ${LOGR_ENV_FILE} does not exist."
    exit 1
fi
. ${LOGR_ENV_FILE} > /dev/null

# Unset custom varaibles that need to still be set from ENV_FILE.
unset LOGR_DB_NAME
unset LOGR_DATA_DIR

# Use first argument as db name or data directory.
if [ ! -z "$1" ]; then
    if [ -d "$1" ]; then
	LOGR_DATA_DIR=$1
    elif [ -f "$1" ]; then
	ATTACHMENT_FILE=$1
    else
    	LOGR_DB_NAME=$1
    fi
else
    >&2 echo "No databse or data directory provided, please provide the database or data directory and try again"
    echo "USAGE: $0 [LOGR_DB_NAME | LOGR_DATA_DIR | ATTACHMENT_FILE]"
    exit 1
fi

if [ -z $LOGR_DATA_DIR ] && [ -z $ATTACHMENT_FILE ]; then
    echo "Using DB name: $LOGR_DB_NAME"

    # Look for deployment file in etc directory, and use it to override
    # default entries

    deployConfigFile=$LOGR_INSTALL_DIR/etc/${LOGR_DB_NAME}.deploy.conf
    if [ -f $deployConfigFile ]; then
	echo "Using deployment config file: $deployConfigFile"
	. $deployConfigFile
    else
	>&2 echo "Deployment config file $deployConfigFile not found, exiting."
	exit 1
    fi

    if [ ! -d $LOGR_DATA_DIR ]; then
	>&2 echo "Data directory: $LOGR_DATA_DIR does not exist, exiting."
	exit 1
    fi
fi

LOGR_BUILD_WEB_INF_DIR=$LOGR_ROOT_DIR/src/java/CdbWebPortal/build/web/WEB-INF

if [ ! -d "$LOGR_BUILD_WEB_INF_DIR" ]; then
    >&2 echo "Build directory: $LOGR_BUILD_WEB_INF_DIR was not found, please build the portal and try again"
    exit 1
fi

if [ ! -z $LOGR_DATA_DIR ]; then
    echo "Using data directory: $LOGR_DATA_DIR"
    echo
    read -p "Would you like to backup the data directory before continuing? [Y/n] " backupDataDir
    if [ -z $backupDataDir ]; then
        backupDataDir="y"
    fi
else
    echo "Using attachment file: $ATTACHMENT_FILE"
    echo
    backupDataDir="n"
fi

if [ $backupDataDir == "y" -o $backupDataDir == "Y" ]; then
    if [ -z $LOGR_DB_NAME ]; then
	read -p "Please enter the deployment database for the entered data directory [cdb]: " LOGR_DB_NAME
	if [ -z $LOGR_DB_NAME ]; then
	    LOGR_DB_NAME="cdb"
	fi
    fi
    LOGR_BACKUP_DATA_DIR=$LOGR_INSTALL_DIR/backup/$LOGR_DB_NAME/data
    echo ""
    echo "Using backup directory: $LOGR_BACKUP_DATA_DIR"
    read -p "Proceed? [Y/n]: " proceedBackup

    if [ -z $proceedBackup ]; then
	proceedBackup="y"
    fi

    if [ $proceedBackup == "y" -o $proceedBackup == "Y" ]; then
	echo "Backing up"

	if [ ! -d $LOGR_BACKUP_DATA_DIR ]; then
	    echo "Creating Directory: $LOGR_BACKUP_DATA_DIR"
	    mkdir -p $LOGR_BACKUP_DATA_DIR
	fi

	timestamp=`date +%Y%m%d-%H%M%S`
	backupName="$timestamp.tgz"
	backupCommand="tar -czvf $LOGR_BACKUP_DATA_DIR/$backupName $LOGR_DATA_DIR"
	echo "Executing: $backupCommand"
	eval $backupCommand
    else
	echo "Exiting script"
	exit
    fi
fi

if [ -z $LOGR_DATA_DIR ]; then
    TYPE="document"
    DATA=$ATTACHMENT_FILE
else
    TYPE="directory"
    DATA="$LOGR_DATA_DIR"
fi

javaCmd="java -cp $LOGR_BUILD_WEB_INF_DIR/classes:$LOGR_BUILD_WEB_INF_DIR/lib/* gov.anl.aps.cdb.portal.utilities.GalleryUtility $TYPE $DATA"

echo "Executing: $javaCmd"
eval $javaCmd
