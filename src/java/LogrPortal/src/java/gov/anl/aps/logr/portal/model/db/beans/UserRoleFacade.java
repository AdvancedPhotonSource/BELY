/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.portal.model.db.beans;

import gov.anl.aps.logr.portal.model.db.entities.UserRole;
import gov.anl.aps.logr.portal.utilities.SessionUtility;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 *
 * @author djarosz
 */
@Stateless
public class UserRoleFacade extends CdbEntityFacade<UserRole> {

    @PersistenceContext(unitName = "LogrPortalPU"
    
    )
    private EntityManager em;

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    public UserRoleFacade() {
        super(UserRole.class);
    }
    
    public static UserRoleFacade getInstance() {
        return (UserRoleFacade) SessionUtility.findFacade(UserRoleFacade.class.getSimpleName()); 
    }
    
}
