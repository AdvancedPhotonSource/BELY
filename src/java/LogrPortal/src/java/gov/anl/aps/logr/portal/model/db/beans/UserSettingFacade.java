/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.portal.model.db.beans;

import gov.anl.aps.logr.portal.model.db.entities.UserSetting;
import gov.anl.aps.logr.portal.utilities.SessionUtility;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 *
 * @author djarosz
 */
@Stateless
public class UserSettingFacade extends CdbEntityFacade<UserSetting> {

    @PersistenceContext(unitName = "LogrPortalPU")
    private EntityManager em;

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    public UserSettingFacade() {
        super(UserSetting.class);
    }
    
    public static UserSettingFacade getInstance() {
        return (UserSettingFacade) SessionUtility.findFacade(UserSettingFacade.class.getSimpleName()); 
    }
    
}
