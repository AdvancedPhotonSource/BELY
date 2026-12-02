/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.rest.routes;

import gov.anl.aps.logr.common.exceptions.AuthorizationError;
import gov.anl.aps.logr.portal.controllers.LoginController;
import gov.anl.aps.logr.portal.model.db.beans.UserInfoFacade;
import gov.anl.aps.logr.portal.model.db.entities.EntityInfo;
import gov.anl.aps.logr.portal.model.db.entities.Item;
import gov.anl.aps.logr.portal.model.db.entities.UserInfo;
import gov.anl.aps.logr.portal.utilities.AuthorizationUtility;
import gov.anl.aps.logr.rest.authentication.User;
import java.security.Principal;
import jakarta.ejb.EJB;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.SecurityContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 *
 * @author djarosz
 */
public abstract class BaseRoute {

    @Context
    SecurityContext securityContext;

    @EJB
    UserInfoFacade userFacade;
    
    private static final Logger LOGGER = LogManager.getLogger(BaseRoute.class.getName());        

    protected boolean isUserAdmin(UserInfo userInfo) {
        String username = userInfo.getUsername();
        return LoginController.isAdmin(username, userFacade);
    }

    protected boolean isUserMaintainer(UserInfo userInfo) {
        String username = userInfo.getUsername();
        return LoginController.isMaintainer(username, userFacade);
    }
    
    protected UserInfo verifyCurrentUserPermissionForItem(Item item) throws AuthorizationError {
        UserInfo updatedByUser = getCurrentRequestUserInfo();
        
        try {
            verifyUserPermissionForItem(updatedByUser, item);
        } catch (AuthorizationError ex) {
            LOGGER.error(ex);
            throw ex; 
        }
        
        return updatedByUser; 
    }   

    protected void verifyUserPermissionForItem(UserInfo user, Item item) throws AuthorizationError {
        if (user != null) {
            if (isUserAdmin(user)) {
                return; 
            }
            if (isUserMaintainer(user)) {
                return; 
            }
            EntityInfo entityInfo = item.getEntityInfo();
            AuthorizationUtility.isEntityWriteableByUserWithException(entityInfo, user);
        }        
    }

    protected boolean isCurrentRequestUserAdmin() {
        UserInfo currentRequestUserInfo = getCurrentRequestUserInfo();
        return isUserAdmin(currentRequestUserInfo);
    }

    protected UserInfo getCurrentRequestUserInfo() {
        Principal userPrincipal = securityContext.getUserPrincipal();
        if (userPrincipal instanceof User) {
            UserInfo user = ((User) userPrincipal).getUser();
            return user;
        }
        return null;
    }

}
