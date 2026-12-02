#!/bin/bash

# Copyright (c) UChicago Argonne, LLC. All rights reserved.
# See LICENSE file.


# CDB setup script for Bourne-type shells
# This file is typically sourced in user's .bashrc file

if [ -n "$BASH_SOURCE" ]; then
  input_param=$BASH_SOURCE
elif [ -n "$ZSH_VERSION" ]; then
  setopt function_argzero
  input_param=$0
else
  echo 1>&2 "Unsupported shell. Please use bash or zsh."
  exit 2
fi

myDir=`dirname $input_param`

currentDir=`pwd` && cd $myDir
if [ ! -z "$LOGR_ROOT_DIR" -a "$LOGR_ROOT_DIR" != `pwd` ]; then
    echo "WARNING: Resetting LOGR_ROOT_DIR environment variable (old value: $LOGR_ROOT_DIR)" 
fi
export LOGR_ROOT_DIR=`pwd`

if [ -z $LOGR_INSTALL_DIR ]; then
    export LOGR_INSTALL_DIR=$LOGR_ROOT_DIR/..
    if [ -d $LOGR_INSTALL_DIR ]; then
        cd $LOGR_INSTALL_DIR
        export LOGR_INSTALL_DIR=`pwd`
    fi
fi
if [ -z $LOGR_DATA_DIR ]; then
    export LOGR_DATA_DIR=$LOGR_INSTALL_DIR/data
    if [ -d $LOGR_DATA_DIR ]; then
        cd $LOGR_DATA_DIR
        export LOGR_DATA_DIR=`pwd`
    fi
fi
if [ ! -d $LOGR_DATA_DIR ]; then
    echo "WARNING: $LOGR_DATA_DIR directory does not exist. Developers should point LOGR_DATA_DIR to the desired area." 
    #unset LOGR_DATA_DIR
fi

if [ -z $LOGR_VAR_DIR ]; then
    export LOGR_VAR_DIR=$LOGR_INSTALL_DIR/var
    if [ -d $LOGR_VAR_DIR ]; then
        cd $LOGR_VAR_DIR
        export LOGR_VAR_DIR=`pwd`
    else
    	unset LOGR_VAR_DIR
    fi
fi

# Establish machine architecture and host name
LOGR_HOST_ARCH=$(uname -sm | tr -s '[:upper:][:blank:]' '[:lower:][\-]')
LOGR_SHORT_HOSTNAME=`hostname -s`

# Per-deployment Payara admin password file (read by the support installer and asadmin --passwordfile).
# Kept out of ~/.gfclient so deployments sharing a home don't clash; to share a Payara domain with CDB, point both at one file.
if [ -z $CDB_BELY_SUPPORT_GLASSFISH_ADMIN_PASSWORD_FILE ]; then
    export CDB_BELY_SUPPORT_GLASSFISH_ADMIN_PASSWORD_FILE=$LOGR_INSTALL_DIR/etc/glassfish.admin.$LOGR_SHORT_HOSTNAME.passwd
fi

# Check support setup
if [ -z $LOGR_SUPPORT_DIR ]; then
    export LOGR_SUPPORT_DIR=$LOGR_INSTALL_DIR/support-$LOGR_SHORT_HOSTNAME
    if [ -d $LOGR_SUPPORT_DIR ]; then
        cd $LOGR_SUPPORT_DIR
        export LOGR_SUPPORT_DIR=`pwd`
    fi
fi
if [ ! -d $LOGR_SUPPORT_DIR ]; then
    echo "Warning: $LOGR_SUPPORT_DIR directory does not exist. Developers should point LOGR_SUPPORT_DIR to the desired area." 
    #unset LOGR_SUPPORT_DIR
else
    export LOGR_GLASSFISH_DIR=$LOGR_SUPPORT_DIR/payara/$LOGR_HOST_ARCH
    # Pin asadmin to the support JDK; another java on PATH (e.g. conda's) breaks Payara.
    if [ -d $LOGR_SUPPORT_DIR/java/$LOGR_HOST_ARCH ]; then
        export AS_JAVA=$LOGR_SUPPORT_DIR/java/$LOGR_HOST_ARCH
    fi
fi

# Add to path only if directory exists.
prependPathIfDirExists() {
    _dir=$1
    if [ -d ${_dir} ]; then
        PATH=${_dir}:$PATH
    fi
}

prependPathIfDirExists $LOGR_GLASSFISH_DIR/bin
prependPathIfDirExists $LOGR_SUPPORT_DIR/java/$LOGR_HOST_ARCH/bin
prependPathIfDirExists $LOGR_SUPPORT_DIR/ant/bin
prependPathIfDirExists $LOGR_SUPPORT_DIR/netbeans/currentNetbeans/bin
prependPathIfDirExists $LOGR_ROOT_DIR/bin
#prependPathIfDirExists $LOGR_SUPPORT_DIR/anaconda/$LOGR_HOST_ARCH/bin
prependPathIfDirExists $LOGR_SUPPORT_DIR/netbeans/currentNetbeans/java/maven/bin
prependPathIfDirExists $LOGR_ROOT_DIR/tools/developer_tools/portal_testing/PythonSeleniumTest/support_bin

#mysqlPath=$LOGR_SUPPORT_DIR/mysql/$LOGR_HOST_ARCH
#if [ -d $mysqlPath ]; then
#    cd $mysqlPath
#    pythonDir=`pwd`
#    export PATH=`pwd`/bin:$PATH
#    export LD_LIBRARY_PATH=`pwd`/lib:$LD_LIBRARY_PATH    
#fi

# Check if we have  local python
#if [ -z $LOGR_PYTHON_DIR ]; then
#    pythonDir=$LOGR_SUPPORT_DIR/python/$LOGR_HOST_ARCH
#else
#    pythonDir=$LOGR_PYTHON_DIR
#fi
#if [ -d $pythonDir ]; then
#    cd $pythonDir
#    pythonDir=`pwd`
#    export PATH=`pwd`/bin:$PATH
#    export LD_LIBRARY_PATH=`pwd`/lib:$LD_LIBRARY_PATH
#    export LOGR_PYTHON_DIR=$pythonDir
#fi

# Generated python API client (used by the API tests).
PYTHONPATH=$LOGR_ROOT_DIR/tools/developer_tools/python-client/packages/api${PYTHONPATH:+:$PYTHONPATH}
export PYTHONPATH

# Done
cd $currentDir

