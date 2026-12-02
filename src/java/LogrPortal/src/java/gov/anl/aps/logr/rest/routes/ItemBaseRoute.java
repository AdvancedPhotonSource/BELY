/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.rest.routes;

import gov.anl.aps.logr.common.exceptions.ObjectNotFound;
import gov.anl.aps.logr.portal.model.db.beans.ItemFacade;
import gov.anl.aps.logr.portal.model.db.entities.Item;
import jakarta.ejb.EJB;
import jakarta.ws.rs.PathParam;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;


/**
 *
 * @author djarosz
 */
public abstract class ItemBaseRoute extends BaseRoute {
    
    @EJB
    ItemFacade itemFacade;    
    
    private static final Logger LOGGER = LogManager.getLogger(ItemBaseRoute.class.getName());        
    
    public Item getItemByIdBase(@PathParam("id") int id) throws ObjectNotFound {        
        Item findById = itemFacade.findById(id);
        if (findById == null) {
            ObjectNotFound ex = new ObjectNotFound("Could not find item with id: " + id);
            LOGGER.error(ex);
            throw ex; 
        }
        return findById;
    }                
}
