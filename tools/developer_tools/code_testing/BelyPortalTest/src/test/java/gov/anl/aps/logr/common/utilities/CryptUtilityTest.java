/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.common.utilities;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/** Ported from CDB; portal login verifies local passwords with these PBKDF2 helpers. */
public class CryptUtilityTest {

    @Test
    public void testRandomString() {
        assertEquals("aaaaa", CryptUtility.randomString(new char[]{'a'}, 5));
    }

    @Test
    public void testCryptVerifyPasswordWithPbkdf2() {
        String password = "logr";
        String otherPassword = "someOtherPassword";
        String crypted = CryptUtility.cryptPasswordWithPbkdf2(password);
        String otherCrypted = CryptUtility.cryptPasswordWithPbkdf2(otherPassword);

        assertTrue(CryptUtility.verifyPasswordWithPbkdf2(password, crypted));
        assertFalse(CryptUtility.verifyPasswordWithPbkdf2(password, otherCrypted));
        assertTrue(CryptUtility.verifyPasswordWithPbkdf2(otherPassword, otherCrypted));
    }

    @Test
    public void testSaltMakesHashesDiffer() {
        assertNotEquals(CryptUtility.cryptPasswordWithPbkdf2("logr"), CryptUtility.cryptPasswordWithPbkdf2("logr"));
    }
}
