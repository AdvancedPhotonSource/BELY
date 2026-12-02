/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.rest.routes;

import gov.anl.aps.logr.portal.model.db.beans.DomainFacade;
import gov.anl.aps.logr.portal.model.db.beans.ItemCategoryFacade;
import gov.anl.aps.logr.portal.model.db.beans.ItemTypeFacade;
import gov.anl.aps.logr.portal.model.db.entities.Domain;
import gov.anl.aps.logr.portal.model.db.entities.EntityType;
import gov.anl.aps.logr.portal.model.db.entities.ItemCategory;
import gov.anl.aps.logr.portal.model.db.entities.ItemType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import jakarta.ejb.EJB;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 *
 * @author djarosz
 */
@Path("/Domains")
@Tag(name = "domain")
public class DomainRoute extends BaseRoute {
    
    private static final Logger LOGGER = LogManager.getLogger(Domain.class.getName());
    
    @EJB
    DomainFacade domainFacade; 
    
    @EJB
    ItemCategoryFacade itemCategoryFacade;
    
    @EJB 
    ItemTypeFacade itemTypeFacade;
    
    @GET
    @Path("/all")
    @Operation(responses = {@ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)})
    @Produces(MediaType.APPLICATION_JSON)
    public List<Domain> getDomainList() {
        LOGGER.debug("Fetching domain list");
        return domainFacade.findAll();
    }
    
    @GET
    @Path("/ById/{id}")
    @Operation(responses = {@ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)})
    @Produces(MediaType.APPLICATION_JSON)
    public Domain getDomainById(@PathParam("id") int id) {
        LOGGER.debug("Fetching domain with id: " + id);
        return domainFacade.find(id);
    }
    
    @GET
    @Path("/ByName/{name}")
    @Operation(responses = {@ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)})
    @Produces(MediaType.APPLICATION_JSON)
    public Domain getDomainByName(@PathParam("name") String name) {
        LOGGER.debug("Fetching domain with name: " + name);
        return domainFacade.findByName(name);
    }
    
    @GET
    @Path("/ById/{id}/Categories")
    @Operation(responses = {@ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)})
    @Produces(MediaType.APPLICATION_JSON)
    public List<ItemCategory> getDomainCategoryList(@PathParam("id") int id) {
        Domain domainById = getDomainById(id);
        return domainById.getItemCategoryList();
    }
    
    @GET
    @Path("/ById/{id}/Types")
    @Operation(responses = {@ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)})
    @Produces(MediaType.APPLICATION_JSON)
    public List<ItemType> getDomainTypeList(@PathParam("id") int id) {
        Domain domainById = getDomainById(id);
        return domainById.getItemTypeList();
    }
    
    @GET
    @Path("/ById/{id}/EntityTypes")
    @Operation(responses = {@ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)})
    @Produces(MediaType.APPLICATION_JSON)
    public List<EntityType> getAllowedEntityTypeList(@PathParam("id") int id) {
        Domain domainById = getDomainById(id);
        return domainById.getAllowedEntityTypeList();
    }
    
    @GET
    @Path("/Category/ById/{id}")
    @Operation(responses = {@ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)})
    @Produces(MediaType.APPLICATION_JSON)
    public ItemCategory getItemCategoryById(@PathParam("id") int id) {
        return itemCategoryFacade.find(id);
    }
    
    @GET
    @Path("/Category/ById/{id}/Types")
    @Operation(responses = {@ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)})
    @Produces(MediaType.APPLICATION_JSON)
    public List<ItemType> getItemCategoryAllowedTypes(@PathParam("id") int id) {
        ItemCategory itemCategoryById = getItemCategoryById(id);        
        return itemCategoryById.getItemTypeList();
    }
       
    @GET
    @Path("/Type/ById/{id}")
    @Operation(responses = {@ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)})
    @Produces(MediaType.APPLICATION_JSON)
    public ItemType getItemTypeById(@PathParam("id") int id) {
        return itemTypeFacade.find(id);
    }
    
    @GET
    @Path("/Type/ById/{id}/Categories")
    @Operation(responses = {@ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)})
    @Produces(MediaType.APPLICATION_JSON)
    public List<ItemCategory> getItemTypeAllowedTypes(@PathParam("id") int id) {
        ItemType itemTypeById = getItemTypeById(id);        
        return itemTypeById.getItemCategoryList();
    }
    
}
