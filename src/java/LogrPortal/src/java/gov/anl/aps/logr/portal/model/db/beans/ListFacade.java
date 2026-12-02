/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.portal.model.db.beans;

import gov.anl.aps.logr.portal.model.db.entities.ListTbl;
import gov.anl.aps.logr.portal.utilities.SessionUtility;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 *
 * @author djarosz
 */
@Stateless
public class ListFacade extends CdbEntityFacade<ListTbl> {

    @PersistenceContext(unitName = "LogrPortalPU")
    private EntityManager em;

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    public ListFacade() {
        super(ListTbl.class);
    }
    
    public static ListFacade getInstance() {
        return (ListFacade) SessionUtility.findFacade(ListFacade.class.getSimpleName()); 
    }
    
}
