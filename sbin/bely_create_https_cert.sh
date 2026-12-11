#!/bin/bash

# Copyright (c) UChicago Argonne, LLC. All rights reserved.
# See LICENSE file.


sbindir=`dirname $0` 
$sbindir/bely_create_server_cert.sh httpd localhost logr@aps.anl.gov

