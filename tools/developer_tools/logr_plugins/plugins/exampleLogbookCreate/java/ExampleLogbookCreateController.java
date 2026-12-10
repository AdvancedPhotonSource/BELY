/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.portal.plugins.support.exampleLogbookCreate;

import gov.anl.aps.logr.portal.controllers.ItemControllerExtensionHelper;
import gov.anl.aps.logr.portal.controllers.ItemDomainLogbookController;
import gov.anl.aps.logr.portal.model.db.beans.EntityTypeFacade;
import gov.anl.aps.logr.portal.model.db.entities.Domain;
import gov.anl.aps.logr.portal.model.db.entities.EntityType;
import gov.anl.aps.logr.portal.utilities.SessionUtility;
import jakarta.ejb.EJB;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

@Named
@ViewScoped
public class ExampleLogbookCreateController extends ItemControllerExtensionHelper implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final String CUSTOM_LIST = "plugin:exampleLogbookCreate";

    @EJB
    private EntityTypeFacade entityTypeFacade;

    private Integer typeId;
    private String typeLabel;
    private String summary;
    private boolean confirmed;

    @Override
    protected ItemDomainLogbookController getItemController() {
        return ItemDomainLogbookController.getInstance();
    }

    public void initialize() {
        try {
            // Read et on initial entry only, not from the postback request.
            typeId = Integer.valueOf(SessionUtility.getRequestParameterValue("et"));
        } catch (NumberFormatException ex) {
            typeId = null;
        }
        validateAccess();
    }

    public void submit() {
        confirmed = false;
        if (!validateAccess()) {
            return;
        }
        if (summary == null || summary.isBlank() || summary.length() > 120) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Enter a summary of 1 to 120 characters.", null));
            return;
        }
        confirmed = true;
    }

    private boolean validateAccess() {
        typeLabel = null;
        if (getItemController().canCurrentUserCreate() && typeId != null && typeId > 0) {
            EntityType type = entityTypeFacade.find(typeId);
            if (type != null && !type.getIsInternal() && !type.isHasChildren()
                    && CUSTOM_LIST.equals(type.getCustomListUrl())
                    && type.getAllowedDomainList().stream().map(Domain::getId)
                            .anyMatch(getItemController().getDomainId()::equals)) {
                typeLabel = type.getDisplayName();
                return true;
            }
        }
        return false;
    }

    public boolean isAvailable() {
        return typeLabel != null && getItemController().canCurrentUserCreate();
    }

    public String getTypeLabel() {
        return typeLabel;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public boolean isConfirmed() {
        return confirmed;
    }
}
