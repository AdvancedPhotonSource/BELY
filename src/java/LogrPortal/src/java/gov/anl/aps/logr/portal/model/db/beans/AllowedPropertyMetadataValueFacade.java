/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.portal.model.db.beans;

import gov.anl.aps.logr.portal.model.db.entities.AllowedPropertyMetadataValue;
import gov.anl.aps.logr.portal.utilities.SessionUtility;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 *
 * @author djarosz
 */
@Stateless
public class AllowedPropertyMetadataValueFacade extends CdbEntityFacade<AllowedPropertyMetadataValue> {

    @PersistenceContext(unitName = "LogrPortalPU")
    private EntityManager em;

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    public AllowedPropertyMetadataValueFacade() {
        super(AllowedPropertyMetadataValue.class);
    }
    
    public static AllowedPropertyMetadataValueFacade getInstance() {
        return (AllowedPropertyMetadataValueFacade) SessionUtility.findFacade(AllowedPropertyMetadataValueFacade.class.getSimpleName()); 
    }
    
}
