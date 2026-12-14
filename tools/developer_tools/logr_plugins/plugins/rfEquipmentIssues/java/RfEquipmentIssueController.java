/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.portal.plugins.support.rfEquipmentIssues;

import gov.anl.aps.logr.common.exceptions.CdbException;
import gov.anl.aps.logr.portal.controllers.ItemControllerExtensionHelper;
import gov.anl.aps.logr.portal.controllers.ItemDomainLogbookController;
import gov.anl.aps.logr.portal.controllers.utilities.ItemDomainLogbookControllerUtility;
import gov.anl.aps.logr.portal.model.db.entities.EntityType;
import gov.anl.aps.logr.portal.model.db.entities.ItemDomainLogbook;
import gov.anl.aps.logr.portal.model.db.entities.UserInfo;
import gov.anl.aps.logr.portal.plugins.support.rfEquipmentIssues.RfEquipmentIssueMetadata.Field;
import gov.anl.aps.logr.portal.utilities.SessionUtility;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Named
@ViewScoped
public class RfEquipmentIssueController extends ItemControllerExtensionHelper implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = LogManager.getLogger(RfEquipmentIssueController.class);
    private static final String PLUGIN_NAME = "rfEquipmentIssues";
    private static final int MAX_DESCRIPTION_LENGTH = 8000;
    private static final int MAX_TITLE_LENGTH = 128;
    private static final List<String> STATUS_OPTIONS = List.of("Open", "Closed", "Resolved", "No Longer Relevant");
    private static final List<String> URGENCY_OPTIONS = List.of("Info", "Low", "Moderate", "High");

    private Integer typeId;
    private String typeLabel;
    private String sector;
    private String cavity;
    private String group;
    private String equipment;
    private String status = "Open";
    private String urgency = "Moderate";
    private String description;

    @Override
    protected ItemDomainLogbookController getItemController() {
        return ItemDomainLogbookController.getInstance();
    }

    public void initialize() {
        try {
            typeId = Integer.valueOf(SessionUtility.getRequestParameterValue("et"));
        } catch (NumberFormatException ex) {
            typeId = null;
        }
        EntityType type = getAssignedType();
        typeLabel = type == null ? null : type.getDisplayName();
    }

    public String submit() {
        EntityType type = getAssignedType();
        UserInfo user = SessionUtility.getUser();
        if (type == null || user == null) {
            return fail("You can no longer create RF issues for this logbook type.");
        }
        if (!RfEquipmentCatalog.isValidPath(sector, cavity, group, equipment)) {
            return fail("Select a valid sector, cavity, group, and equipment.");
        }
        if (status == null || !STATUS_OPTIONS.contains(status) || urgency == null || !URGENCY_OPTIONS.contains(urgency)) {
            return fail("Select a valid status and urgency.");
        }
        if (description == null || description.isBlank() || description.length() > MAX_DESCRIPTION_LENGTH) {
            return fail("Enter an issue description of 1 to " + MAX_DESCRIPTION_LENGTH + " characters.");
        }

        String path = getEquipmentPath();
        ItemDomainLogbook draft;
        try {
            ItemDomainLogbookControllerUtility utility = new ItemDomainLogbookControllerUtility();
            draft = (ItemDomainLogbook) utility.createEntityInstance(user);
            draft = utility.completeCreateEntityInstance(draft, type, user, false);
            draft.setName(createTitle(path));
            RfEquipmentIssueMetadata.attach(utility, draft, user, path, Map.of(
                    Field.STATUS, status, Field.URGENCY, urgency, Field.SECTOR, sector,
                    Field.CAVITY, cavity, Field.GROUP, group, Field.EQUIPMENT, equipment));
            draft.addLogEntry(formatEntry(path, status, urgency, description), user);
            getItemController().performCreateOperations(draft, true);
        } catch (CdbException ex) {
            LOGGER.warn("Could not create RF issue for logbook type {}", typeId, ex);
            return fail("Could not create the RF issue: " + ex.getErrorMessage());
        } catch (CloneNotSupportedException | RuntimeException ex) {
            LOGGER.error("Could not create RF issue for logbook type {}", typeId, ex);
            return fail("Could not confirm the RF issue was saved. Check the logbook list before retrying.");
        }
        return "/views/itemDomainLogbook/view.xhtml?id=" + draft.getId() + "&faces-redirect=true";
    }

    private static String fail(String message) {
        FacesContext context = FacesContext.getCurrentInstance();
        context.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, message, null));
        context.validationFailed();
        return null;
    }

    static String createTitle(String path) {
        String suffix = " [" + UUID.randomUUID().toString().substring(0, 12) + "]";
        String title = "RF Issue: " + path;
        return title.substring(0, Math.min(title.length(), MAX_TITLE_LENGTH - suffix.length())) + suffix;
    }

    static String formatEntry(String path, String status, String urgency, String description) {
        // Indentation keeps the reporter's text literal when BELY renders Markdown.
        String literal = description.replace("\r\n", "\n").replace('\r', '\n').indent(4);
        return """
                - **Equipment path:** %s
                - **Status:** %s
                - **Urgency:** %s

                ### Issue Description

                %s""".formatted(path, status, urgency, literal);
    }

    private EntityType getAssignedType() {
        ItemDomainLogbookController controller = getItemController();
        return controller.canCurrentUserCreate() ? controller.findPluginListType(typeId, PLUGIN_NAME) : null;
    }

    public boolean isAvailable() {
        return typeLabel != null && getItemController().canCurrentUserCreate();
    }

    public Integer getTypeId() {
        return typeId;
    }

    public String getTypeLabel() {
        return typeLabel;
    }

    public void sectorChanged() {
        cavity = null;
        cavityChanged();
    }

    public void cavityChanged() {
        group = null;
        groupChanged();
    }

    public void groupChanged() {
        equipment = null;
    }

    public void clear() {
        sector = null;
        sectorChanged();
        status = "Open";
        urgency = "Moderate";
        description = null;
    }

    public List<String> getSectorOptions() {
        return RfEquipmentCatalog.SECTORS;
    }

    public List<String> getCavityOptions() {
        return RfEquipmentCatalog.cavities(sector);
    }

    public List<String> getGroupOptions() {
        return RfEquipmentCatalog.groups(sector, cavity);
    }

    public List<String> getEquipmentOptions() {
        return RfEquipmentCatalog.equipment(sector, cavity, group);
    }

    public String getEquipmentPath() {
        return RfEquipmentCatalog.isValidPath(sector, cavity, group, equipment)
                ? String.join(" › ", sector, cavity, group, equipment) : "No equipment selected.";
    }

    public List<String> getStatusOptions() {
        return STATUS_OPTIONS;
    }

    public List<String> getUrgencyOptions() {
        return URGENCY_OPTIONS;
    }

    public String getSector() {
        return sector;
    }

    public void setSector(String sector) {
        this.sector = sector;
    }

    public String getCavity() {
        return cavity;
    }

    public void setCavity(String cavity) {
        this.cavity = cavity;
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group;
    }

    public String getEquipment() {
        return equipment;
    }

    public void setEquipment(String equipment) {
        this.equipment = equipment;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getUrgency() {
        return urgency;
    }

    public void setUrgency(String urgency) {
        this.urgency = urgency;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
