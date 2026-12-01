/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.rest.routes;

import gov.anl.aps.logr.common.exceptions.AuthenticationError;
import gov.anl.aps.logr.portal.model.db.beans.UserInfoFacade;
import gov.anl.aps.logr.portal.model.db.entities.UserInfo;
import java.lang.reflect.Field;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

/** Regression test for REST login by an unknown user. */
public class AuthenticationRouteTest {

    @Test
    public void testUnknownUserReturnsAuthenticationError() throws Exception {
        AuthenticationRoute route = new AuthenticationRoute();
        Field userFacade = AuthenticationRoute.class.getDeclaredField("userFacade");
        userFacade.setAccessible(true);
        userFacade.set(route, new UnknownUserFacade());

        try {
            route.authenticateUser("unknown-user", "password");
            fail("Expected authentication to fail");
        } catch (AuthenticationError ex) {
            assertEquals("Could not verify username or password.", ex.getMessage());
        }
    }

    private static class UnknownUserFacade extends UserInfoFacade {
        @Override
        public UserInfo findByUsername(String username) {
            return null;
        }
    }
}
