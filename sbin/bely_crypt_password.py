#!/usr/bin/env python3

# Copyright (c) UChicago Argonne, LLC. All rights reserved.
# See LICENSE file.

"""
Hash a portal password read from stdin; prints the value stored in user_info.password.

Same format as the portal's CryptUtility.cryptPasswordWithPbkdf2 (Java), so the portal can verify it:
$pbkdf2-sha512$25000$<base64 salt>$<base64 hash>

Usage: printf '%s' "$password" | bely_crypt_password.py
"""

import base64
import hashlib
import secrets
import string
import sys

ITERATIONS = 25000
SALT_LENGTH = 16
SALT_CHARSET = string.ascii_letters + string.digits


def crypt_password(password):
    salt = ''.join(secrets.choice(SALT_CHARSET) for _ in range(SALT_LENGTH)).encode('utf-8')
    hashed = hashlib.pbkdf2_hmac('sha512', password.encode('utf-8'), salt, ITERATIONS)
    return '$pbkdf2-sha512$%d$%s$%s' % (
        ITERATIONS, base64.b64encode(salt).decode(), base64.b64encode(hashed).decode())


if __name__ == '__main__':
    password = sys.stdin.read()
    if not password:
        sys.exit('No password on stdin.')
    print(crypt_password(password))
