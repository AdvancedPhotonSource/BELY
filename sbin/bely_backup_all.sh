#!/bin/bash

# Copyright (c) UChicago Argonne, LLC. All rights reserved.
# See LICENSE file.


#
# Script used for backing up CDB database + web app
# Deployment configuration can be set in etc/$LOGR_DB_NAME.deploy.conf file
#
# Usage:
#
# $0 [LOGR_DB_NAME [LOGR_BACKUP_DIR]]
#

LOGR_DB_NAME=logr

CURRENT_DIR=`pwd`
MY_DIR=`dirname $0` && cd $MY_DIR && MY_DIR=`pwd`

$MY_DIR/bely_backup_db.sh $1 $2 || exit 1

cd $CURRENT_DIR
if [ -z "${LOGR_ROOT_DIR}" ]; then
    LOGR_ROOT_DIR=$MY_DIR/..
fi
LOGR_ENV_FILE=${LOGR_ROOT_DIR}/setup.sh
if [ ! -f ${LOGR_ENV_FILE} ]; then
    echo "Environment file ${LOGR_ENV_FILE} does not exist."
    exit 2
fi
. ${LOGR_ENV_FILE} > /dev/null

# Use first argument as db name, if provided
if [ ! -z "$1" ]; then
    LOGR_DB_NAME=$1
fi

timestamp=`date +%Y%m%d`
LOGR_BACKUP_DIR=$2
if [ -z $LOGR_BACKUP_DIR ]; then
    LOGR_BACKUP_DIR=$LOGR_INSTALL_DIR/backup/$LOGR_DB_NAME/$timestamp
fi

# Backup web app
echo "Backing up $LOGR_DB_NAME web app"
# Find the last version already backed up.
LOGR_WAR_BACKUP_DIR=$LOGR_INSTALL_DIR/backup/$LOGR_DB_NAME/deployments
if [ ! -d $LOGR_WAR_BACKUP_DIR ]; then
    mkdir -p $LOGR_WAR_BACKUP_DIR
fi

LOGR_GLASSFISH_WAR_FILE_PATH="$LOGR_SUPPORT_DIR/payara/linux-x86_64/glassfish/domains/production/applications/__internal/$LOGR_DB_NAME/$LOGR_DB_NAME.war"
if [ ! -f $LOGR_GLASSFISH_WAR_FILE_PATH ]; then
    >&2 echo "Error: file $LOGR_GLASSFISH_WAR_FILE_PATH was not found"
    exit 1
fi

createNewDeploymentBackupFile=false
lastAddedWarFileName=`ls -t $LOGR_WAR_BACKUP_DIR | head -1`
lastAddedWarFilePath=$LOGR_WAR_BACKUP_DIR/$lastAddedWarFileName

if [ -z "$lastAddedWarFileName" ]; then
    createNewDeploymentBackupFile=true
else
    # Compare hash of latest saved war deployment file
    currentWarHash=`md5sum $LOGR_GLASSFISH_WAR_FILE_PATH | awk '{print $1}'`
    lastAddedWarFile=`ls -t $LOGR_WAR_BACKUP_DIR | head -1`

    lastAddedWarHash=`md5sum $lastAddedWarFilePath | awk '{print $1}'`

    if [ "$currentWarHash" != "$lastAddedWarHash" ]; then
	createNewDeploymentBackupFile=true
    fi
fi

getNextBackupCounter() {
    pathUpToCounter=$1

    fileBaseName=`basename $pathUpToCounter`
    lastPath=`ls -t $pathUpToCounter* | head -1 | grep $fileBaseName-`

    if [ -z $lastPath ]; then
	return 1
    else
	lastFileName=`basename $lastPath`
	lastFileBaseName=`echo "$lastFileName" | awk 'BEGIN { FS = "." } ; { print $1 }'`
	lastBackupCount=`echo $lastFileBaseName  | awk 'BEGIN { FS = "-" } ; { print $3 }'`
	return $(($lastBackupCount + 1))
    fi

}

if $createNewDeploymentBackupFile ; then
    deploymentBackupFileName="$LOGR_DB_NAME-$timestamp.war"

    # Check if the file with standard name was already created.
    if [ -f "$LOGR_WAR_BACKUP_DIR/$deploymentBackupFileName" ]; then
	deploymentBackupFileBaseName=`echo "$deploymentBackupFileName" | awk 'BEGIN { FS = "." } ; { print $1 }'`

	getNextBackupCounter "$LOGR_WAR_BACKUP_DIR/$deploymentBackupFileBaseName"

	backupCounter=$?
	deploymentBackupFileName="$deploymentBackupFileBaseName-$backupCounter.war"
    fi

    deploymentBackupFilePath="$LOGR_WAR_BACKUP_DIR/$deploymentBackupFileName"
    echo "Creating new war backup: $deploymentBackupFilePath"
    rsync -arlvP $LOGR_GLASSFISH_WAR_FILE_PATH $deploymentBackupFilePath
fi

# Create Symbolic link to the backup with a relative path this way the backup directory is portable.
lastAddedWarFilePath=$LOGR_WAR_BACKUP_DIR/`ls -t "$LOGR_WAR_BACKUP_DIR" | head -1`
backupLinkFileName="deployment-$LOGR_DB_NAME.war"
backupLinkFilePath="$LOGR_BACKUP_DIR/deployment-$LOGR_DB_NAME.war"

if [ -f "$LOGR_BACKUP_DIR/$backupLinkFileName" ]; then
    backupLinkFileBaseName=`echo "$backupLinkFileName" | awk 'BEGIN { FS = "." } ; { print $1 }'`
    lastBackupLinkFilePath=`ls -t $LOGR_BACKUP_DIR/$backupLinkFileBaseName* | head -1`

    linkHash=`md5sum $lastBackupLinkFilePath | awk '{print $1}'`
    lastAddedWarHash=`md5sum $lastAddedWarFilePath | awk '{print $1}'`

    if [ "$linkHash" == "$lastAddedWarHash" ]; then
	backupLinkFilePath=$lastBackupLinkFilePath
    else
	getNextBackupCounter "$LOGR_BACKUP_DIR/$backupLinkFileBaseName"
	backupCounter=$?
	backupLinkFileName="$backupLinkFileBaseName-$backupCounter.war"
    fi
fi

backupLinkFilePath=$LOGR_BACKUP_DIR/$backupLinkFileName

if [ ! -f $backupLinkFilePath ]; then
    lastAddedWarFileName=`basename $lastAddedWarFilePath`
    echo "Creating new deployment backup link: $backupLinkFilePath -> $lastAddedWarFileName"
    ln -s ../deployments/$lastAddedWarFileName $backupLinkFilePath
fi

echo "Backup of $LOGR_DB_NAME is done."
