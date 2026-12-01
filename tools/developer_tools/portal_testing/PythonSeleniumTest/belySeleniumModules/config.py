#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

Test settings shared by tests and modules; override with environment variables.
"""
import os


def env_flag(name, default):
    return os.getenv(name, str(default)).lower() in ('true', '1', 't', 'y', 'yes')


PORTAL_URL = os.getenv('BELY_TEST_URL', 'http://localhost:8080/bely').rstrip('/')
HEADLESS = env_flag('BELY_TEST_HEADLESS', True)

ADMIN_USERNAME = os.getenv('BELY_TEST_ADMIN_USERNAME', 'logr')
ADMIN_PASSWORD = os.getenv('BELY_TEST_ADMIN_PASSWORD', 'logr')
USER_USERNAME = os.getenv('BELY_TEST_USER_USERNAME', 'user')
USER_PASSWORD = os.getenv('BELY_TEST_USER_PASSWORD', 'user')
