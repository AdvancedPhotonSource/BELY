/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.portal.controllers;

import gov.anl.aps.logr.common.exceptions.CdbException;
import gov.anl.aps.logr.common.exceptions.InvalidObjectState;
import gov.anl.aps.logr.common.mqtt.constants.CallSource;
import gov.anl.aps.logr.common.mqtt.model.entities.LogbookSearchOptions;
import gov.anl.aps.logr.common.utilities.CollectionUtility;
import gov.anl.aps.logr.portal.constants.EntityTypeName;
import gov.anl.aps.logr.portal.constants.LogDocumentSettings;
import gov.anl.aps.logr.portal.controllers.extensions.ItemCreateWizardController;
import gov.anl.aps.logr.portal.controllers.extensions.ItemCreateWizardDomainLogbookController;
import gov.anl.aps.logr.portal.controllers.settings.ItemDomainLogbookSettings;
import gov.anl.aps.logr.portal.controllers.settings.SearchSettings;
import gov.anl.aps.logr.portal.controllers.utilities.EntityInfoControllerUtility;
import gov.anl.aps.logr.portal.controllers.utilities.EntityTypeControllerUtility;
import gov.anl.aps.logr.portal.controllers.utilities.ItemDomainLogbookControllerUtility;
import gov.anl.aps.logr.portal.controllers.utilities.SearchControllerUtility;
import gov.anl.aps.logr.portal.controllers.utilities.LogReactionControllerUtility;
import gov.anl.aps.logr.portal.controllers.utilities.PropertyTypeControllerUtility;
import gov.anl.aps.logr.portal.controllers.utilities.SettingTypeControllerUtility;
import gov.anl.aps.logr.portal.model.ItemDomainLogbookLazyDataModel;
import gov.anl.aps.logr.portal.model.db.beans.ItemDomainLogbookFacade;
import gov.anl.aps.logr.portal.model.db.beans.LogFacade;
import gov.anl.aps.logr.portal.model.db.beans.LogReactionFacade;
import gov.anl.aps.logr.portal.model.db.beans.ReactionFacade;
import gov.anl.aps.logr.portal.model.db.entities.Domain;
import gov.anl.aps.logr.portal.model.db.entities.EntityInfo;
import gov.anl.aps.logr.portal.model.db.entities.EntityType;
import gov.anl.aps.logr.portal.model.db.entities.Item;
import gov.anl.aps.logr.portal.model.db.entities.ItemDomainLogbook;
import gov.anl.aps.logr.portal.model.db.entities.ItemElement;
import gov.anl.aps.logr.portal.model.db.entities.ItemType;
import gov.anl.aps.logr.portal.model.db.entities.Log;
import gov.anl.aps.logr.portal.model.db.entities.LogReaction;
import gov.anl.aps.logr.portal.model.db.entities.PropertyType;
import gov.anl.aps.logr.portal.model.db.entities.PropertyValue;
import gov.anl.aps.logr.portal.model.db.entities.Reaction;
import gov.anl.aps.logr.portal.model.db.entities.SettingType;
import gov.anl.aps.logr.portal.model.db.entities.UserInfo;
import gov.anl.aps.logr.portal.model.db.utilities.EntityInfoUtility;
import gov.anl.aps.logr.portal.utilities.LogbookPdfExportUtility;
import gov.anl.aps.logr.portal.utilities.MarkdownParser;
import gov.anl.aps.logr.portal.utilities.SearchResult;
import gov.anl.aps.logr.portal.utilities.SessionUtility;
import gov.anl.aps.logr.portal.view.objects.GroupedReaction;
import gov.anl.aps.logr.portal.view.objects.ItemDomainLogbookHomeObject;
import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.net.MalformedURLException;
import java.util.ArrayList;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Level;

import jakarta.ejb.EJB;
import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.convert.Converter;
import jakarta.faces.convert.FacesConverter;
import jakarta.faces.model.DataModel;
import jakarta.faces.model.ListDataModel;
import jakarta.faces.model.SelectItem;
import jakarta.faces.model.SelectItemGroup;
import jakarta.inject.Named;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.primefaces.model.StreamedContent;

/**
 * Controller that provides functionality to create, edit, delete, and view
 * logbook documents and its related data such as log entries.
 *
 * @author djarosz
 */
@Named(ItemDomainLogbookController.controllerNamed)
@SessionScoped
public class ItemDomainLogbookController extends ItemController<ItemDomainLogbookControllerUtility, ItemDomainLogbook, ItemDomainLogbookFacade, ItemDomainLogbookSettings, ItemDomainLogbookLazyDataModel> {

    private static final Logger logger = LogManager.getLogger(ItemDomainLogbookController.class.getName());

    @EJB
    ItemDomainLogbookFacade itemDomainLogbookFacade;

    @EJB
    LogFacade logFacade;

    @EJB
    ReactionFacade reactionFacade;

    @EJB
    LogReactionFacade logReactionFacade;

    private EntityType currentEntityType = null;
    private boolean fullListMode = false;
    private Log lastLog;
    private String logEntryPreviewHtml = null;

    private List<SearchResult> logResults;
    private List<EntityType> logbookEntityTypes;
    private List<EntityType> topLevelEntityTypeList;

    private String generatedName = null;

    // <editor-fold defaultstate="collapsed" desc="Home Page">
    private List<ItemDomainLogbookHomeObject> logbookHome;
    private List<EntityType> logbookHomeTypeCandidateList;
    private EntityType logbookHomeType1 = null;
    private EntityType logbookHomeType2 = null;
    private EntityType logbookHomeType3 = null;
    // </editor-fold>

    // <editor-fold defaultstate="collapsed" desc="Advanced Search">
    private List<SelectItem> searchLogbookTypeSelectItemList = null;
    private List<EntityType> searchLogbookTypeList = null;
    private List<ItemType> searchSystemList = null;
    private List<UserInfo> searchUserList = null;
    private Date searchModifiedStartDate = null;
    private Date searchModifiedEndDate = null;
    private Date searchCreatedStartDate = null;
    private Date searchCreatedEndDate = null;

    private static final String SEARCH_ETL_IDS = "logbookTypeIds";
    private static final String SEARCH_ITL_IDS = "logbookItemTypeIds";
    private static final String SEARCH_USR_IDS = "logbookUserIds";
    private static final String SEARCH_CREATE_START_DATE = "logbookCreateStartDate";
    private static final String SEARCH_CREATE_END_DATE = "logbookCreateEndDate";
    private static final String SEARCH_MOD_START_DATE = "logbookModStartDate";
    private static final String SEARCH_MOD_END_DATE = "logbookModEndDate";

    // URL options
    private String searchOpts = null;
    // </editor-fold>

    private EntityInfoControllerUtility entityInfoControllerUtility;
    private LogReactionControllerUtility logReactionControllerUtility;

    private static final String OPS_ENTITY_TYPE_NAME = "ops";

    // Entity type url parameter requesting every logbook type. 
    private static final int FULL_LIST_ET_ID = -1;
    private static final String FULL_LIST_URL = "fullList";
    private static final String PLUGIN_LIST_PREFIX = "plugin:";
    private static final String PLUGIN_PAGES_ROOT = "/views/plugins/pages/";
    private static final String PLUGIN_LIST_TYPE_KEY = ItemDomainLogbookController.class.getName() + ".pluginListType";
    private static final String FULL_LIST_PAGE_TITLE = "All Log Documents";

    private static final String LOGBOOK_SETTINGS_SHOW_TIMESTAMP_KEY = LogDocumentSettings.showTimestampKey.getValue();
    private static final String LOGBOOK_SETTINGS_TEMPLATE_LOG_MODE_KEY = LogDocumentSettings.logTemplateModeKey.getValue();
    private static final String LOGBOOK_SETTINGS_TEMPLATE_LOG_MODE_NONE_VAL = LogDocumentSettings.logTemplateModeNoneVal.getValue();
    private static final String LOGBOOK_SETTINGS_TEMPLATE_LOG_MODE_COPY_VAL = LogDocumentSettings.logTemplateModeCopyVal.getValue();
    private static final String LOGBOOK_SETTINGS_TEMPLATE_LOG_MODE_TEMPLATE_VAL = LogDocumentSettings.logTemplateModeTemplatePerEntryVal.getValue();

    private transient Boolean reversedLogs = false;

    // Cache for full reaction list. 
    private List<Reaction> reactionList = null;

    // Custom operations functionality.. 
    // <editor-fold defaultstate="collapsed" desc="Operations specific variables.">
    private static final String OPS_TEMPLATE_NAME = "Operations Shift";
    private static final String OPS_GENERAL_FIRST_LOG_ENTRY = "Personnel: %s\n\nShift Type: %s";

    private static final String OPS_SHIFT_START_PROPERTY_TYPE_NAME = "Shift Start";
    private static final String OPS_SHIFT_END_PROPERTY_TYPE_NAME = "Shift End";
    private static final String OPS_PERSONNEL_PROPERTY_TYPE_NAME = "Personnel";
    private static final String OPS_SHIFT_TYPE_PROPERTY_TYPE_NAME = "Shift Type";

    private static final DateTimeFormatter dayFormatter = DateTimeFormatter.ofPattern("EEEE");
    private static final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("MMMM dd, yyyy");
    private static final DateTimeFormatter dayYearNumFormatter = DateTimeFormatter.ofPattern("dd, yyyy");
    private static final DateTimeFormatter shortDateFormatter = DateTimeFormatter.ofPattern("MMMM dd");
    private static final DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");

    private static final int[] COPY_OPS_SHIFT_SECTIONS_INX = new int[]{5};
    private boolean initialOpsSelectionReset;
    private List<String> opsSectionCopyList = null;
    private List<String> opsSelectedCopyList = null;

    // </editor-fold>
    public final static String controllerNamed = "itemDomainLogbookController";

    public static ItemDomainLogbookController getInstance() {
        return (ItemDomainLogbookController) SessionUtility.findBean(controllerNamed);
    }

    public StreamedContent downloadCurrentDocumentPdf() {
        try {
            return LogbookPdfExportUtility.exportDocument(getCurrent());
        } catch (Exception ex) {
            logger.error("Could not export log document PDF", ex);
            SessionUtility.addErrorMessage("PDF Export Error", "Could not create the log document PDF.");
            return null;
        }
    }

    public StreamedContent downloadLogEntryPdf(Log log) {
        try {
            return LogbookPdfExportUtility.exportEntry(getCurrent(), log);
        } catch (Exception ex) {
            logger.error("Could not export log entry PDF", ex);
            SessionUtility.addErrorMessage("PDF Export Error", "Could not create the log entry PDF.");
            return null;
        }
    }

    @Override
    public ItemDomainLogbookLazyDataModel createItemLazyDataModel() {
        return new ItemDomainLogbookLazyDataModel(itemDomainLogbookFacade, getDefaultDomain(), settingObject);
    }

    @Override
    protected ItemDomainLogbookControllerUtility createControllerUtilityInstance() {
        return new ItemDomainLogbookControllerUtility();
    }

    @Override
    protected ItemDomainLogbookSettings createNewSettingObject() {
        return new ItemDomainLogbookSettings(this);
    }

    @Override
    protected ItemCreateWizardController getItemCreateWizardController() {
        return ItemCreateWizardDomainLogbookController.getInstance();
    }

    @Override
    public String getCreateDisplayEntityTypeName() {
        if (currentEntityType != null) {
            String displayName = currentEntityType.getDisplayName();
            return String.format("%s %s", displayName, getDisplayEntityTypeName());
        }

        return super.getCreateDisplayEntityTypeName();
    }

    @Override
    public List<ItemDomainLogbook> getTemplatesList() {
        if (templatesList == null) {
            templatesList = getEntityDbFacade().findByDomainAndEntityTypeAndTopLevel(getDefaultDomainName(), EntityTypeName.template.getValue());
        }
        return templatesList;
    }

    @Override
    public DataModel getTemplateItemsListDataModel() {
        if (templateItemsListDataModel == null) {
            List<ItemDomainLogbook> templatesList = getTemplatesList();
            templateItemsListDataModel = new ListDataModel(templatesList);
        }
        return templateItemsListDataModel;
    }

    @Override
    protected ItemDomainLogbookFacade getEntityDbFacade() {
        return itemDomainLogbookFacade;
    }

    @Override
    public boolean getEntityDisplayItemConnectors() {
        return false;
    }

    @Override
    public boolean getEntityDisplayDerivedFromItem() {
        return false;
    }

    @Override
    public boolean getEntityDisplayItemGallery() {
        return true;
    }

    @Override
    public boolean getEntityDisplayItemLogs() {
        return true;
    }

    @Override
    public boolean getEntityDisplayItemSources() {
        return false;
    }

    @Override
    public boolean getEntityDisplayItemProperties() {
        return true;
    }

    @Override
    public boolean getEntityDisplayItemElements() {
        return true;
    }

    @Override
    public boolean getEntityDisplayItemsDerivedFromItem() {
        return false;
    }

    @Override
    public boolean getEntityDisplayTemplates() {
        return true;
    }

    @Override
    public boolean getRenderItemElementList() {
        return true;
    }

    @Override
    public boolean getEntityDisplayItemMemberships() {
        return false;
    }

    @Override
    public boolean getEntityDisplayItemEntityTypes() {
        return false;
    }

    @Override
    public String getStyleName() {
        return "logbook";
    }

    private EntityInfoControllerUtility getEntityInfoControllerUtility() {
        if (entityInfoControllerUtility == null) {
            entityInfoControllerUtility = new EntityInfoControllerUtility();
        }

        return entityInfoControllerUtility;
    }

    public LogReactionControllerUtility getLogReactionControllerUtility() {
        if (logReactionControllerUtility == null) {
            logReactionControllerUtility = new LogReactionControllerUtility();
        }
        return logReactionControllerUtility;
    }

    @Override
    public String getDefaultDomainDerivedFromDomainName() {
        throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
    }

    @Override
    public String getDefaultDomainDerivedToDomainName() {
        throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
    }

    @Override
    public String getItemsDerivedFromItemTitle() {
        throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
    }

    @Override
    public boolean entityCanBeCreatedByUsers() {
        return true;
    }

    public Double getLogLockoutHours() {
        ItemDomainLogbook current = getCurrent();
        return current.getLogLockoutHours();
    }

    public void setLogLockoutHours(Double hours) {
        if (hours == null) {
            hours = 0.0;
        }
        String LOG_LOCKOUT_SETTING_KEY = ItemDomainLogbook.LOG_LOCKOUT_SETTING_KEY;

        ItemDomainLogbook current = getCurrent();
        current.setLogLockoutHours(hours);
        setLogbookSettingPropertyKey(LOG_LOCKOUT_SETTING_KEY, hours.toString());
    }

    public Double getDocumentLockoutHours() {
        ItemDomainLogbook current = getCurrent();
        return current.getDocumentLockoutHours();
    }

    public void setDocumentLockoutHours(Double hours) {
        if (hours == null) {
            hours = 0.0;
        }
        String DOC_LOCKOUT_SETTING_KEY = ItemDomainLogbook.DOC_LOCKOUT_SETTING_KEY;

        ItemDomainLogbook current = getCurrent();
        current.setDocumentLockoutHours(hours);
        setLogbookSettingPropertyKey(DOC_LOCKOUT_SETTING_KEY, hours.toString());
    }

    public boolean getLogbookDisplayTimestamps() {
        return getLogbookSettingBoolean(true, LOGBOOK_SETTINGS_SHOW_TIMESTAMP_KEY);
    }

    public void setLogbookDisplayTimestamps(boolean displayTimestamp) {
        String value = String.valueOf(displayTimestamp);
        setLogbookSettingPropertyKey(LOGBOOK_SETTINGS_SHOW_TIMESTAMP_KEY, value);
    }

    public String getLogbookTemplateLogMode() {
        return getLogbookSetting(LOGBOOK_SETTINGS_TEMPLATE_LOG_MODE_NONE_VAL, LOGBOOK_SETTINGS_TEMPLATE_LOG_MODE_KEY);
    }

    public void setLogbookTemplateLogMode(String logMode) {
        setLogbookSettingPropertyKey(LOGBOOK_SETTINGS_TEMPLATE_LOG_MODE_KEY, logMode);
    }

    public String getLOGBOOK_SETTINGS_TEMPLATE_LOG_MODE_NONE_VAL() {
        return LOGBOOK_SETTINGS_TEMPLATE_LOG_MODE_NONE_VAL;
    }

    public String getLOGBOOK_SETTINGS_TEMPLATE_LOG_MODE_COPY_VAL() {
        return LOGBOOK_SETTINGS_TEMPLATE_LOG_MODE_COPY_VAL;
    }

    public String getLOGBOOK_SETTINGS_TEMPLATE_LOG_MODE_TEMPLATE_VAL() {
        return LOGBOOK_SETTINGS_TEMPLATE_LOG_MODE_TEMPLATE_VAL;
    }

    public Boolean getReversedLogs() {
        return reversedLogs;
    }

    public void setReversedLogs(Boolean reversedLogs) {
        this.reversedLogs = reversedLogs;
    }

    @Override
    public String getItemElementsListTitle() {
        return "Log Document Sections";
    }

    private PropertyValue getLogbookSettingsProperty() {
        ItemDomainLogbook current = getCurrent();

        return getLogbookSettingsProperty(current);

    }

    private PropertyValue getLogbookSettingsProperty(ItemDomainLogbook logbookItem) {
        return logbookItem.getLogbookDocumentSettings();
    }

    private PropertyValue getOrCreateLogbookSettingsProperty() {
        PropertyValue logbookSettingsProperty = getLogbookSettingsProperty();

        if (logbookSettingsProperty == null) {
            try {
                String LOGBOOK_SETTINGS_PROPERTY_TYPE_NAME = ItemDomainLogbook.LOGBOOK_SETTINGS_PROPERTY_TYPE_NAME;
                return addSystemPropertyValue(LOGBOOK_SETTINGS_PROPERTY_TYPE_NAME, true, "");
            } catch (CdbException ex) {
                SessionUtility.addErrorMessage("ERROR", ex.getErrorMessage());
            }
        }
        return logbookSettingsProperty;
    }

    private void setLogbookSettingPropertyKey(String key, String value) {
        PropertyValue logbookSettingsProperty = getOrCreateLogbookSettingsProperty();

        if (logbookSettingsProperty == null) {
            SessionUtility.addErrorMessage("ERROR", "Cannot update setting no setting property value exists.");
            return;
        }

        logbookSettingsProperty.setPropertyMetadataValue(key, value);
    }

    private boolean getLogbookSettingBoolean(boolean defaultValue, String settingKey) {
        String logbookSetting = getLogbookSetting(null, settingKey);

        if (logbookSetting != null) {
            return Boolean.parseBoolean(logbookSetting);
        }

        return defaultValue;
    }

    private String getLogbookSetting(String defaultValue, String settingKey) {
        PropertyValue logbookSettingsProperty = getLogbookSettingsProperty();

        if (logbookSettingsProperty != null) {
            String propertyMetadataValueForKey = logbookSettingsProperty.getPropertyMetadataValueForKey(settingKey);
            if (propertyMetadataValueForKey != null) {
                return propertyMetadataValueForKey;
            }
        }

        return defaultValue;
    }

    private void displayMessageAndRefreshCurrent(String summary, String message) {
        SessionUtility.addErrorMessage(summary, message);

        try {
            String domainPath = getDomainPath();
            String viewForCurrentEntity = viewForCurrentEntity();
            String url = String.format("%s/%s", domainPath, viewForCurrentEntity);
            SessionUtility.redirectTo(url);
        } catch (IOException ex) {
            SessionUtility.addErrorMessage("Error", ex.getMessage());
            logger.error(ex);
        }
    }

    private boolean isSaveLogLockoutsForCurrent() {
        return isSaveLogLockoutsForCurrent(null);
    }

    private boolean isSaveLogLockoutsForCurrent(Log log) {
        // Use current for the lockout timeout especially for documents with sections. 
        ItemDomainLogbook current = getCurrent();
        UserInfo user = SessionUtility.getUser();

        ItemDomainLogbookControllerUtility utility = getControllerUtility();

        try {
            utility.verifySaveLogLockoutsForItem(current, log, user);
        } catch (InvalidObjectState ex) {
            displayMessageAndRefreshCurrent("Cannot change log entries", ex.getErrorMessage());
            setNewLogEdit(null);
            return false;
        }
        return true;
    }

    public Log prepareAddLogReply(Log parentLog) {
        UserInfo user = SessionUtility.getUser();
        Log logEntry = getControllerUtility().prepareAddLogReply(parentLog, user);
        setNewLogEdit(logEntry);
        return logEntry;
    }

    @Override
    public Log prepareAddLog(ItemDomainLogbook cdbDomainEntity) {
        if (!isSaveLogLockoutsForCurrent()) {
            return null;
        }

        return super.prepareAddLog(cdbDomainEntity);
    }

    public void prepareCreateLogbookSection() {
        UserInfo user = SessionUtility.getUser();

        ItemDomainLogbook createEntityInstance = null;
        try {
            createEntityInstance = getControllerUtility().createLogbookSectionItem(user);
        } catch (CdbException ex) {
            SessionUtility.addErrorMessage("Error", ex.getErrorMessage());
        }

        getCurrent().setNewLogbookSection(createEntityInstance);
    }

    public String createLogbookSection() {
        ItemDomainLogbook current = getCurrent();
        ItemDomainLogbookControllerUtility controllerUtility = getControllerUtility();

        UserInfo user = SessionUtility.getUser();
        ItemDomainLogbook newLogbookSection = current.getNewLogbookSection();

        // Save 
        try {
            controllerUtility.addLogbookSection(current, newLogbookSection, user);
            controllerUtility.update(current, user);
        } catch (Exception ex) {
            String persitanceErrorMessage = current.getPersitanceErrorMessage();
            SessionUtility.addErrorMessage("Error", persitanceErrorMessage);

            // Reload Current to try again. 
            reloadCurrent();
            current = getCurrent();
            current.setNewLogbookSection(newLogbookSection);
            return null;
        }

        return viewForCurrentEntity();
    }

    public void prepareEditLogEntry(Log entry) {
        if (isSaveLogLockoutsForCurrent(entry)) {
            // Fetch latest log entry in db. 
            Log updatedEntry = logFacade.find(entry.getId());

            if (updatedEntry != null) {
                String originalText = entry.getText();
                entry = updatedEntry;
                String latestText = entry.getText();

                if (!originalText.equals(latestText)) {
                    SessionUtility.addInfoMessage("Entry Refreshed", "Fetched latest chages for the log entry.");
                }

                entry.setOriginalLogEntryText(latestText);
            } else {
                handleDeletedLogEntryDuringSync(entry);
            }

            setNewLogEdit(entry);
        }
    }

    private void handleDeletedLogEntryDuringSync(Log deletedEntry) {
        SessionUtility.addWarningMessage("Deleted Entry", "This entry was deleted in another session. Created new entry with existing text.");
        String text = deletedEntry.getText();
        deletedEntry = prepareAddLog(getCurrent());
        deletedEntry.setText(text);

    }

    private void updateModifiedDateForCurrent() {
        ItemDomainLogbook current = getCurrent();
        EntityInfo entityInfo = current.getEntityInfo();
        UserInfo user = SessionUtility.getUser();
        EntityInfoUtility.updateEntityInfo(entityInfo, user);
        EntityInfoControllerUtility eicu = getEntityInfoControllerUtility();
        try {
            eicu.update(entityInfo, user);
        } catch (CdbException ex) {
            logger.error(ex);
            SessionUtility.addErrorMessage("Error saving modified information", ex.getMessage());
        } catch (RuntimeException ex) {
            logger.error(ex);
            SessionUtility.addErrorMessage("Error saving modified information", ex.getMessage());
        }
    }

    public void destroyLogEntry(Log entry) {
        if (isSaveLogLockoutsForCurrent(entry)) {
            ItemDomainLogbookControllerUtility utility = getControllerUtility();
            UserInfo user = SessionUtility.getUser();
            try {
                utility.destroyLogEntry(entry, user);
            } catch (CdbException ex) {
                logger.error(ex);
                SessionUtility.addErrorMessage("Error", ex.getErrorMessage());
            }
            updateModifiedDateForCurrent();
        }
    }

    public String getAddedReactionsString(Log entry) {
        String addedReactionsString = entry.getAddedReactionsString();

        if (addedReactionsString == null) {
            addedReactionsString = "";
            List<GroupedReaction> groupedReactions = getGroupedReactions(entry);

            for (GroupedReaction groupedReaction : groupedReactions) {
                List<LogReaction> logReactionList = groupedReaction.getLogReactionList();
                if (logReactionList.size() > 0) {
                    Reaction reaction = groupedReaction.getReaction();

                    addedReactionsString += String.format("%s(%d) ",
                            reaction.getEmoji(),
                            logReactionList.size());
                }
            }

            entry.setAddedReactionsString(addedReactionsString);
        }

        return addedReactionsString;
    }

    public List<GroupedReaction> getGroupedReactions(Log entry) {
        List<GroupedReaction> groupedReactions = entry.getGroupedReactions();

        if (groupedReactions == null) {
            UserInfo user = SessionUtility.getUser();
            if (reactionList == null) {
                reactionList = reactionFacade.findAll();
            }

            groupedReactions = GroupedReaction.createGroupedReactionList(reactionList, entry, user);
            entry.setGroupedReactions(groupedReactions);
        }

        return groupedReactions;
    }

    public void toggleReaction(Log entry, Reaction reaction) {
        LogReactionControllerUtility utility = getLogReactionControllerUtility();
        UserInfo user = SessionUtility.getUser();

        try {
            utility.toggleReaction(entry, reaction, user);
        } catch (CdbException ex) {
            logger.error(ex);
            SessionUtility.addErrorMessage("Error", ex.getMessage());
        }

        // No need to scroll to any log entry. Ajax event. 
        lastLog = null;
        reloadCurrent();
    }

    @Override
    public String saveLogList() {
        Log newLogEdit = getNewLogEdit();
        Log savedLogEntry = null;
        if (newLogEdit.getId() != null) {
            // Perform validation 
            savedLogEntry = logFacade.find(newLogEdit.getId());

            if (savedLogEntry == null) {
                handleDeletedLogEntryDuringSync(newLogEdit);
            } else {
                String loadedTextEntry = newLogEdit.getOriginalLogEntryText();
                String savedText = savedLogEntry.getText();

                if (!loadedTextEntry.equals(savedText)) {
                    SessionUtility.addWarningMessage("Outdated Local Entry", "A newer version was detected before saving. Review changes and try again.");
                    newLogEdit.setOriginalLogEntryText(savedText);
                    newLogEdit.setOriginalLogEntryUser(savedLogEntry.getLastModifiedByUser());
                    newLogEdit.setSaveConflict(true);

                    return null;
                }

            }
        }

        UserInfo userInfo = SessionUtility.getUser();

        try {
            controllerUtility.saveLog(newLogEdit, userInfo, savedLogEntry);
        } catch (CdbException ex) {
            String persitanceErrorMessage = newLogEdit.getPersitanceErrorMessage();
            SessionUtility.addErrorMessage("Error", persitanceErrorMessage);
            return null;
        } catch (RuntimeException ex) {
            String persitanceErrorMessage = newLogEdit.getPersitanceErrorMessage();
            SessionUtility.addErrorMessage("Error", persitanceErrorMessage);
            return null;
        }

        lastLog = newLogEdit;
        if (newLogEdit.getId() == null) {
            // New log entry 
            List<ItemElement> itemElementList = newLogEdit.getItemElementList();
            ItemDomainLogbook parentItem = (ItemDomainLogbook) itemElementList.get(0).getParentItem();

            parentItem = (ItemDomainLogbook) getItem(parentItem.getId());
            List<Log> logList = parentItem.getLogList();
            lastLog = logList.get(logList.size() - 1);
        }
        setNewLogEdit(null);
        updateModifiedDateForCurrent();

        return viewForCurrentEntity();
    }

    @Override
    public String update() {
        // Refresh logs from DB before update. 
        ItemDomainLogbook current = getCurrent();
        Integer id = current.getId();
        ItemDomainLogbook findById = findById(id);
        List<Log> latestLogs = findById.getLogList();
        current.setLogList(latestLogs);

        return super.update();
    }

    public Log getLastLog() {
        if (lastLog != null) {
            Log temp = lastLog;
            lastLog = null;
            return temp;
        }
        return lastLog;
    }

    @Override
    protected String preserveAdditionalParameters(String paramString) {
        String logId = SessionUtility.getRequestParameterValue("logId");
        if (logId != null) {
            paramString += "&logId=" + logId;
        }
        return paramString;
    }

    @Override
    public void processViewRequestParams() {
        super.processViewRequestParams();

        String logId = SessionUtility.getRequestParameterValue("logId");

        if (logId != null) {
            int logIdInt = Integer.parseInt(logId);
            Log log = logFacade.find(logIdInt);
            lastLog = log;
        }
    }

    public void processPreRenderOPSList() {
        fullListMode = false;
        if (currentEntityType != null && itemLazyDataModel != null) {
            String name = currentEntityType.getName();
            if (name.equals(OPS_ENTITY_TYPE_NAME)) {
                // Perform Refresh     
                ItemDomainLogbookLazyDataModel dataModel = getItemLazyDataModel();
                dataModel.refreshDataModel();
                return;
            }
        }

        EntityType opsET = entityTypeFacade.findByName(OPS_ENTITY_TYPE_NAME);
        redirectToEntityTypeList(opsET);
    }

    private void redirectToEntityTypeList(EntityType entityType) {
        // Prevent redirect to a parent entity type. 
        List<EntityType> entityTypeChildren = entityType.getEntityTypeChildren();
        if (!entityTypeChildren.isEmpty()) {
            EntityType childET = entityTypeChildren.get(0);
            SessionUtility.addWarningMessage("Cannot load parent type.", "Redirecting to first child of type.");
            redirectToEntityTypeList(childET);
            return;
        }

        selectListType(entityType);

        redirectToList(getListRedirectForEntityType(entityType, false, false));
    }

    private void selectListType(EntityType entityType) {
        currentEntityType = entityType;
        fullListMode = false;
        getItemLazyDataModel().setCurrentEntityType(entityType.getName());
    }

    private void redirectToList(String redirect) {
        try {
            SessionUtility.redirectTo(redirect);
        } catch (IOException ex) {
            logger.error(ex);
            SessionUtility.addErrorMessage("Error", ex.getMessage());
        }
    }

    private String getListRedirectForEntityType(EntityType entityType, boolean includeETURLParam, boolean skipCustomURL) {
        String setting = skipCustomURL ? null : entityType.getCustomListUrl();
        if (setting != null && setting.startsWith(PLUGIN_LIST_PREFIX)) {
            String pluginView = resolvePluginListView(setting);
            if (pluginView != null) {
                return pluginView + "?et=" + entityType.getId();
            }
            includeETURLParam = true;
            setting = null;
        }
        if (setting == null || setting.isBlank()) {
            return getDomainPath() + "/list" + (includeETURLParam ? "?et=" + entityType.getId() : "");
        }
        return getDomainPath() + "/" + setting;
    }

    private String resolvePluginListView(String setting) {
        if (setting == null || !setting.startsWith(PLUGIN_LIST_PREFIX) || setting.length() > 64) {
            return null;
        }
        String pluginName = setting.substring(PLUGIN_LIST_PREFIX.length());
        if (!pluginName.matches("[A-Za-z0-9_][A-Za-z0-9_-]*")) {
            return null;
        }
        String view = PLUGIN_PAGES_ROOT + pluginName + "/list.xhtml";
        try {
            return FacesContext.getCurrentInstance().getExternalContext().getResource(view) == null ? null : view;
        } catch (MalformedURLException ex) {
            return null;
        }
    }

    private static Integer parseListTypeId(String value) {
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private boolean isLogbookListType(EntityType type) {
        return type != null && !type.getIsInternal()
                && type.getAllowedDomainList().stream().anyMatch(domain -> getDomainId().equals(domain.getId()));
    }

    public EntityType findPluginListType(Integer typeId, String pluginName) {
        if (typeId == null || typeId <= 0) {
            return null;
        }
        EntityType type = entityTypeFacade.find(typeId);
        if (!isLogbookListType(type) || type.isHasChildren()
                || !(PLUGIN_LIST_PREFIX + pluginName).equals(type.getCustomListUrl())) {
            return null;
        }
        return type;
    }

    /**
     * Whether the current document's primary type is assigned to the plugin via Custom List;
     * guards plugin sections on the stock document view.
     */
    public boolean isPluginDocumentView(String pluginName) {
        ItemDomainLogbook document = getCurrent();
        if (document == null || pluginName == null || Boolean.TRUE.equals(document.getIsItemTemplate())) {
            return false;
        }
        List<EntityType> types = document.getEntityTypeList();
        // Same primary type Back to List navigates to.
        EntityType type = types == null || types.isEmpty() ? null : types.get(0);
        // Check the assignment first so unrelated documents skip the domain lookup.
        return type != null && (PLUGIN_LIST_PREFIX + pluginName).equals(type.getCustomListUrl())
                && !type.isHasChildren() && isLogbookListType(type);
    }

    public void processPreRenderPluginList(String pluginName) {
        FacesContext context = FacesContext.getCurrentInstance();
        Integer typeId = context.isPostback() ? getPluginListTypeId()
                : parseListTypeId(SessionUtility.getRequestParameterValue("et"));
        EntityType type = findPluginListType(typeId, pluginName);
        if (type == null || !SessionUtility.getCurrentViewId().equals(resolvePluginListView(type.getCustomListUrl()))) {
            handleInvalidSessionRequest("This plugin list is not assigned to the requested logbook type.");
            return;
        }
        context.getViewRoot().getViewMap().put(PLUGIN_LIST_TYPE_KEY, typeId);
        super.processPreRenderList();
        selectListType(type);
        getItemLazyDataModel().refreshDataModel();
    }

    public Integer getPluginListTypeId() {
        Map<String, Object> viewMap = FacesContext.getCurrentInstance().getViewRoot().getViewMap(false);
        return viewMap == null ? null : (Integer) viewMap.get(PLUGIN_LIST_TYPE_KEY);
    }

    private boolean isPluginListView() {
        FacesContext context = FacesContext.getCurrentInstance();
        return context != null && context.getViewRoot() != null
                && context.getViewRoot().getViewId().startsWith(PLUGIN_PAGES_ROOT)
                && getPluginListTypeId() != null;
    }

    @Override
    public String prepareList() {
        String outcome = super.prepareList();
        if (isPluginListView()) {
            return getDomainPath() + "/list.xhtml?faces-redirect=true&et=" + getPluginListTypeId();
        }
        return outcome;
    }

    @Override
    public String edit() {
        String outcome = super.edit();
        return isPluginListView() ? getDomainPath() + "/edit.xhtml?faces-redirect=true" : outcome;
    }

    @Override
    public String templateList() {
        return isPluginListView() ? getDomainPath() + "/templateList.xhtml?faces-redirect=true" : super.templateList();
    }

    private static String listViewPath(String url) {
        return url.split("\\?", 2)[0].replaceFirst("\\.xhtml$", "");
    }

    @Override
    public void processPreRenderList() {
        super.processPreRenderList();

        fullListMode = false;

        EntityType lastEntityType = currentEntityType;
        String currentEntityTypeIdStr = SessionUtility.getRequestParameterValue("et");

        if (currentEntityTypeIdStr != null) {
            Integer etId = parseListTypeId(currentEntityTypeIdStr);
            if (Objects.equals(etId, FULL_LIST_ET_ID)) {
                redirectToFullList();
                return;
            }
            EntityType type = etId != null && etId > 0 ? entityTypeFacade.find(etId) : null;
            if (!isLogbookListType(type)) {
                handleInvalidSessionRequest("Invalid logbook type.");
                return;
            }
            String target = getListRedirectForEntityType(type, false, false);
            if (type.isHasChildren() || !listViewPath(SessionUtility.getCurrentViewId()).equals(listViewPath(target))) {
                redirectToEntityTypeList(type);
                return;
            }
            selectListType(type);
            getItemLazyDataModel().refreshDataModel();
            return;
        } else if (itemLazyDataModel == null && lastEntityType != null) {
            // EntitytypeId was not specified and list was reset. 
            redirectToEntityTypeList(lastEntityType);
            return;
        }

        // no entity type has been selected. 
        if (currentEntityType == null) {
            if (lastEntityType != null) {
                currentEntityType = lastEntityType;
            } else {
                List<EntityType> topLevelEntityTypeList = getTopLevelEntityTypeList();
                SessionUtility.addWarningMessage("No list selected", "Redirecting to first list.");
                EntityType et = topLevelEntityTypeList.get(0);
                redirectToEntityTypeList(et);
                return;
            }
        }

        // Redirect if user has wrong base page URL for currentEntityType. 
        String redirect = getListRedirectForEntityType(currentEntityType, false, false);
        if (!listViewPath(SessionUtility.getCurrentViewId()).equals(listViewPath(redirect))) {
            redirectToEntityTypeList(currentEntityType);
            return;
        }

        ItemDomainLogbookLazyDataModel dataModel = getItemLazyDataModel();
        dataModel.refreshDataModel();
    }

    @Override
    public void processPreRenderTemplateList() {
        fullListMode = false;
        super.processPreRenderList();
    }

    // Calls super.processPreRenderList() to skip this class' redirect to a single type list. 
    public void processPreRenderFullList() {
        super.processPreRenderList();

        fullListMode = true;
        currentEntityType = null;

        ItemDomainLogbookLazyDataModel dataModel = getItemLazyDataModel();
        dataModel.setAllLogbookTypes();
        dataModel.refreshDataModel();
    }

    private void redirectToFullList() {
        String redirect = String.format("%s/%s", getDomainPath(), FULL_LIST_URL);
        try {
            SessionUtility.redirectTo(redirect);
        } catch (IOException ex) {
            logger.error(ex);
            SessionUtility.addErrorMessage("Error", ex.getMessage());
        }
    }

    public boolean isFullListMode() {
        return fullListMode;
    }

    @Override
    public ItemDomainLogbook createEntityInstance() {
        ItemDomainLogbook entity = super.createEntityInstance();

        UserInfo user = SessionUtility.getUser();

        ItemDomainLogbookControllerUtility utility = getControllerUtility();
        try {
            entity = utility.completeCreateEntityInstance(entity, currentEntityType, user);
            // Sync the UI template selection. 
            templateToCreateNewItem = (ItemDomainLogbook) entity.getCreatedFromTemplate();
        } catch (CdbException ex) {
            SessionUtility.addErrorMessage("Error", ex.getErrorMessage());
            logger.error(ex);
        } catch (CloneNotSupportedException ex) {
            logger.error(ex);
            SessionUtility.addErrorMessage("Error", ex.getMessage());
        }

        return entity;
    }

    @Override
    protected void appendTemplateEntityType(ItemDomainLogbook item) throws CdbException {
        List<EntityType> entityTypeList = item.getEntityTypeList();
        if (entityTypeList != null) {
            entityTypeList.clear();
        }
        super.appendTemplateEntityType(item);
    }

    @Override
    protected void performDestroyOperation(ItemDomainLogbook entity) throws CdbException {
        ItemDomainLogbookControllerUtility controllerUtility = getControllerUtility();
        UserInfo user = SessionUtility.getUser();
        controllerUtility.destroyLogDocument(entity, user);
    }

    @Override
// TODO this may not be needed once the property gets its own custom UI. 
    public String updateEditProperty() {
        super.updateEditProperty();
        return viewForCurrentEntity();
    }

    @Override
    public void destroy(ItemDomainLogbook entity) {
        super.destroy(entity); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/OverriddenMethodBody
    }

    @Override
    public String destroy() {
        return super.destroy(); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/OverriddenMethodBody
    }

    @Override
    public boolean isDisplayRowExpansionAssembly(Item item) {
        return false;
    }

    @Override
    public String getItemListPageTitle() {
        String itemListPageTitle = super.getItemListPageTitle();

        if (fullListMode) {
            return FULL_LIST_PAGE_TITLE;
        }

        if (currentEntityType != null) {
            String displayName = currentEntityType.getLongDisplayName();;

            if (displayName == null || displayName.isBlank()) {
                displayName = currentEntityType.getDisplayName();
            }

            itemListPageTitle = displayName + " " + itemListPageTitle;
        }
        return itemListPageTitle;
    }

    public void navigateToLogDocumentList() {
        if (fullListMode) {
            redirectToFullList();
            return;
        }

        EntityType entityType = getCurrent().getEntityTypeList().get(0);

        redirectToEntityTypeList(entityType);
    }

    public ItemDomainLogbook getNextLogDocument() {
        ItemDomainLogbook nextDoc;
        ItemDomainLogbook currentDoc = getCurrent();
        boolean nextDocLoaded = currentDoc.getNextDocLoaded();
        if (!nextDocLoaded) {
            Integer logId = currentDoc.getId();
            if (fullListMode) {
                nextDoc = itemDomainLogbookFacade.getNextLogDocument(logId);
            } else {
                String entityTypeName = currentDoc.getEntityTypeList().get(0).getName();
                nextDoc = itemDomainLogbookFacade.getNextLogDocument(entityTypeName, logId);
            }
            currentDoc.setNextDoc(nextDoc);
            currentDoc.setNextDocLoaded(true);
        } else {
            nextDoc = currentDoc.getNextDoc();
        }
        return nextDoc;
    }

    public ItemDomainLogbook getPrevLogDocument() {
        ItemDomainLogbook prevDoc;
        ItemDomainLogbook currentDoc = getCurrent();
        boolean prevDocLoaded = currentDoc.getPrevDocLoaded();
        if (!prevDocLoaded) {
            Integer logId = currentDoc.getId();
            if (fullListMode) {
                prevDoc = itemDomainLogbookFacade.getPreviousLogDocument(logId);
            } else {
                String entityTypeName = currentDoc.getEntityTypeList().get(0).getName();
                prevDoc = itemDomainLogbookFacade.getPreviousLogDocument(entityTypeName, logId);
            }
            currentDoc.setPrevDoc(prevDoc);
            currentDoc.setPrevDocLoaded(true);
        } else {
            prevDoc = currentDoc.getPrevDoc();
        }
        return prevDoc;
    }

    public String navigateToNextDoc() {
        String nextId = getNextLogDocument().getId().toString();
        return "view?id=" + nextId + "&faces-redirect=true";
    }

    public Boolean getNextPageButtonDisabled() {
        ItemDomainLogbook nextDoc = getNextLogDocument();
        return nextDoc == null;
    }

    public String navigateToPrevDoc() {
        String prevId = getPrevLogDocument().getId().toString();
        return "view?id=" + prevId + "&faces-redirect=true";
    }

    public Boolean getPrevPageButtonDisabled() {
        ItemDomainLogbook prevDoc = getPrevLogDocument();
        return prevDoc == null;
    }

    @Override
    public void performEntitySearch(String searchString, boolean caseInsensitive) {
        SearchController searchCtrl = SearchController.getInstance();
        SearchSettings searchSettings = searchCtrl.getSearchSettings();
        Boolean advancedSearch = searchSettings.getAdvancedSearch();

        Date startModifiedTime = null;
        Date endModifiedTime = null;
        Date startCreatedTime = null;
        Date endCreatedTime = null;

        if (advancedSearch) {
            startModifiedTime = searchModifiedStartDate;
            endModifiedTime = searchModifiedEndDate;
            startCreatedTime = searchCreatedStartDate;
            endCreatedTime = searchCreatedEndDate;

            endModifiedTime = ItemDomainLogbookControllerUtility.adjustEndTimeForSearch(endModifiedTime);
            endCreatedTime = ItemDomainLogbookControllerUtility.adjustEndTimeForSearch(endCreatedTime);
        }

        resetSearchVariables();

        ItemDomainLogbookControllerUtility utility = getControllerUtility();
        Map searchArgs = utility.createAdvancedSearchMap(searchLogbookTypeList, searchSystemList, searchUserList,
                startModifiedTime, endModifiedTime, startCreatedTime, endCreatedTime);

        super.performEntitySearch(searchString, searchArgs, caseInsensitive);

        // Search log entries using shared utility method.
        logResults = utility.searchLogEntries(searchString, caseInsensitive, searchArgs);

        // Publish MQTT search event with logbook-specific options
        LogbookSearchOptions options = new LogbookSearchOptions(
                searchLogbookTypeList, searchSystemList, searchUserList,
                startModifiedTime, endModifiedTime,
                startCreatedTime, endCreatedTime, caseInsensitive);
        SearchControllerUtility.publishSearchMqttEvent(searchString, options, CallSource.Portal);
    }

    public String getSearchOpts() {
        if (searchOpts == null) {
            searchOpts = "";
            if (searchLogbookTypeList != null && !searchLogbookTypeList.isEmpty()) {
                String entityTypeIdList = CollectionUtility.generateIdListString(searchLogbookTypeList);
                searchOpts += String.format("&%s=%s", SEARCH_ETL_IDS, entityTypeIdList);
            }
            if (searchSystemList != null && !searchSystemList.isEmpty()) {
                String itemTypeIdList = CollectionUtility.generateIdListString(searchSystemList);
                searchOpts += String.format("&%s=%s", SEARCH_ITL_IDS, itemTypeIdList);
            }
            if (searchUserList != null && !searchUserList.isEmpty()) {
                String userIdList = CollectionUtility.generateIdListString(searchUserList);
                searchOpts += String.format("&%s=%s", SEARCH_USR_IDS, userIdList);
            }
            if (searchCreatedStartDate != null) {
                searchOpts += String.format("&%s=%d", SEARCH_CREATE_START_DATE, searchCreatedStartDate.getTime());
            }
            if (searchCreatedEndDate != null) {
                searchOpts += String.format("&%s=%d", SEARCH_CREATE_END_DATE, searchCreatedEndDate.getTime());
            }
            if (searchModifiedStartDate != null) {
                searchOpts += String.format("&%s=%d", SEARCH_MOD_START_DATE, searchModifiedStartDate.getTime());
            }
            if (searchModifiedEndDate != null) {
                searchOpts += String.format("&%s=%d", SEARCH_MOD_END_DATE, searchModifiedEndDate.getTime());
            }
        }

        return searchOpts;
    }

    public void processSearchRequestParams() {
        String entityTypeIdList = SessionUtility.getRequestParameterValue(SEARCH_ETL_IDS);
        String itemTypeIdList = SessionUtility.getRequestParameterValue(SEARCH_ITL_IDS);
        String userIdList = SessionUtility.getRequestParameterValue(SEARCH_USR_IDS);
        String createStart = SessionUtility.getRequestParameterValue(SEARCH_CREATE_START_DATE);
        String createEnd = SessionUtility.getRequestParameterValue(SEARCH_CREATE_END_DATE);
        String modifyStart = SessionUtility.getRequestParameterValue(SEARCH_MOD_START_DATE);
        String modifyEnd = SessionUtility.getRequestParameterValue(SEARCH_MOD_END_DATE);

        // If any variables have been passed in, reset all search options. 
        if (entityTypeIdList != null
                || itemTypeIdList != null
                || userIdList != null
                || createStart != null
                || createEnd != null
                || modifyStart != null
                || modifyEnd != null) {

            SearchController searchCtrl = SearchController.getInstance();
            SearchSettings searchSettings = searchCtrl.getSearchSettings();
            searchSettings.setAdvancedSearch(true);

            searchLogbookTypeList = null;
            searchSystemList = null;
            searchUserList = null;
            searchCreatedStartDate = null;
            searchCreatedEndDate = null;
            searchModifiedStartDate = null;
            searchModifiedEndDate = null;

            if (entityTypeIdList != null) {
                String[] ids = entityTypeIdList.split(",");
                List<EntityType> selection = new ArrayList<>();

                for (String id : ids) {
                    selection.add(entityTypeFacade.find(Integer.valueOf(id)));
                }
                setSearchLogbookTypeList(selection);
            }
            if (itemTypeIdList != null) {
                String[] ids = itemTypeIdList.split(",");
                List<ItemType> selection = new ArrayList<>();

                for (String id : ids) {
                    selection.add(itemTypeFacade.find(Integer.valueOf(id)));
                }
                setSearchSystemList(selection);
            }
            if (userIdList != null) {
                String[] ids = userIdList.split(",");
                List<UserInfo> selection = new ArrayList<>();

                for (String id : ids) {
                    selection.add(userInfoFacade.find(Integer.valueOf(id)));
                }
                setSearchUserList(selection);
            }
            if (createStart != null) {
                long unixTimestamp = Long.parseLong(createStart);
                setSearchCreatedStartDate(new Date(unixTimestamp));
            }
            if (createEnd != null) {
                long unixTimestamp = Long.parseLong(createEnd);
                setSearchCreatedEndDate(new Date(unixTimestamp));
            }
            if (modifyStart != null) {
                long unixTimestamp = Long.parseLong(modifyStart);
                setSearchModifiedStartDate(new Date(unixTimestamp));
            }
            if (modifyEnd != null) {
                long unixTimestamp = Long.parseLong(modifyEnd);
                setSearchModifiedEndDate(new Date(unixTimestamp));
            }
        }
    }

    public List<SearchResult> getLogResults() {
        return logResults;
    }

    public Item getParentItem(ItemDomainLogbook child) {

        List<Item> parentItemList = getControllerUtility().getParentItemList(child);

        if (parentItemList != null && parentItemList.size() > 0) {
            return parentItemList.get(0);
        }

        return null;
    }

    public String getLogEntryPreviewHtml() {
        return logEntryPreviewHtml;
    }

    // Kept on the controller so previews of unsaved text do not poison Log's cached html.
    public void reloadLogEntryMarkdownPreview() {
        logEntryPreviewHtml = "";

        if (getCurrent() == null) {
            return;
        }

        Log newLogEdit = getNewLogEdit();
        if (newLogEdit == null) {
            return;
        }

        String text = newLogEdit.getText();
        if (text == null || text.isEmpty()) {
            return;
        }

        logEntryPreviewHtml = MarkdownParser.parseMarkdownAsHTML(text);
    }

    public String renderExampleMarkdown() {
        return MarkdownParser.getMarkdownExampleHtml();
    }

    public String getExampleMarkdown() {
        return MarkdownParser.getMarkdownExampleText();
    }

    private PropertyType getSystemPropertyType(String propertyTypeName, boolean isInternal) throws CdbException {
        PropertyType propertyType = propertyTypeFacade.findByName(propertyTypeName);

        if (propertyType == null) {
            PropertyTypeControllerUtility propertyTypeUtility = new PropertyTypeControllerUtility();

            propertyType = new PropertyType();
            propertyType.setName(propertyTypeName);
            propertyType.setIsInternal(isInternal);
            propertyType.setAllowedDomainList(new ArrayList<>());
            Domain defaultDomain = getDefaultDomain();
            propertyType.getAllowedDomainList().add(defaultDomain);

            UserInfo user = SessionUtility.getUser();
            propertyType = propertyTypeUtility.create(propertyType, user);
        }

        return propertyType;
    }

    private PropertyValue addSystemPropertyValue(String propertyTypeName, boolean isInternal, String propertyValue) throws CdbException {
        ItemDomainLogbook current = getCurrent();
        PropertyType systemPropertyType = getSystemPropertyType(propertyTypeName, isInternal);

        ItemDomainLogbookControllerUtility utility = getControllerUtility();
        PropertyValue newPropertyValue = utility.preparePropertyTypeValueAdd(current, systemPropertyType);
        newPropertyValue.setValue(propertyValue);

        return newPropertyValue;
    }

    public String updateDefaultForType() {
        List<EntityType> entityTypesToUpdate = new ArrayList();
        ItemDomainLogbook current = getCurrent();
        List<EntityType> primaryTemplateEntityTypeList = current.getPrimaryTemplateEntityTypeList();

        EntityTypeControllerUtility etUtility = new EntityTypeControllerUtility();

        // Generate entity type update list. 
        for (EntityType et : getLogbookEntityTypeList()) {
            EntityType dbEntity = etUtility.findById(et.getId());

            if (primaryTemplateEntityTypeList.contains(et)) {
                Item primaryTemplateItem = dbEntity.getPrimaryTemplateItem();

                if (!current.equals(primaryTemplateItem)) {
                    String message = String.format("Updating entity type '%s' to current item.", et.getName());
                    if (primaryTemplateItem != null) {
                        message = String.format("%s (from previous item %s)", message, primaryTemplateItem.getName());
                    }

                    SessionUtility.addInfoMessage("Updating", message);
                    dbEntity.setPrimaryTemplateItem(current);
                    entityTypesToUpdate.add(dbEntity);
                }
            } else {
                Item primaryTemplateItem = dbEntity.getPrimaryTemplateItem();
                if (current.equals(primaryTemplateItem)) {
                    String message = String.format("Removing %s from %s", et.getName(), current.getName());
                    SessionUtility.addInfoMessage("Clearing", message);

                    dbEntity.setPrimaryTemplateItem(null);
                    entityTypesToUpdate.add(dbEntity);
                }
            }

        }

        if (!entityTypesToUpdate.isEmpty()) {
            UserInfo user = SessionUtility.getUser();

            try {
                etUtility.updateList(entityTypesToUpdate, user);
            } catch (CdbException ex) {
                SessionUtility.addErrorMessage("ERROR", ex.getMessage());
                logger.error(ex);
            } catch (RuntimeException ex) {
                SessionUtility.addErrorMessage("ERROR", ex.getMessage());
                logger.error(ex);
            }
        }

        return viewForCurrentEntity();
    }

    public List<EntityType> getLogbookEntityTypeList() {
        if (logbookEntityTypes == null) {
            List<EntityType> topLevelEntityTypeList = getTopLevelEntityTypeList();
            logbookEntityTypes = new ArrayList<>();

            for (EntityType topLevelEntityType : topLevelEntityTypeList) {
                List<EntityType> entityTypeChildren = topLevelEntityType.getEntityTypeChildren();
                if (entityTypeChildren != null && !entityTypeChildren.isEmpty()) {
                    logbookEntityTypes.addAll(entityTypeChildren);
                } else {
                    logbookEntityTypes.add(topLevelEntityType);
                }
            }
        }
        return logbookEntityTypes;
    }

    // <editor-fold defaultstate="collapsed" desc="Home Page">
    public void processPreRenderLogbookHome() {
        settingObject.updateSettings();

        // Fetch latest logbook home data. 
        logbookHome = null;
        logbookHomeType1 = null;
        logbookHomeType2 = null;
        logbookHomeType3 = null;

        // Load up the entity type settings.         
        Integer type1Id = settingObject.getDisplayHomeLogbookTypeId1();
        if (type1Id != null && type1Id != -1) {
            logbookHomeType1 = entityTypeFacade.find(type1Id);
        }

        Integer type2Id = settingObject.getDisplayHomeLogbookTypeId2();
        if (type2Id != null && type2Id != -1) {
            logbookHomeType2 = entityTypeFacade.find(type2Id);
        }

        Integer type3Id = settingObject.getDisplayHomeLogbookTypeId3();
        if (type3Id != null && type3Id != -1) {
            logbookHomeType3 = entityTypeFacade.find(type3Id);
        }
    }

    public List<ItemDomainLogbook> getLogbookHomeListByType(ItemDomainLogbookHomeObject homeObject, Integer limit) {
        List<ItemDomainLogbook> logbookList = homeObject.getLogbookList();
        if (logbookList == null) {
            EntityType et = homeObject.getLogbookType();
            logbookList = itemDomainLogbookFacade.findByDomainNameAndEntityTypeOrderByLastModifiedDate(getDefaultDomainName(), et.getName(), limit);
            homeObject.setLogbookList(logbookList);
        }

        return logbookList;
    }

    public List<ItemDomainLogbookHomeObject> getLogbookHome(Integer limit) {
        if (logbookHome == null) {
            logbookHome = new ArrayList<>();
            List<EntityType> etl = new ArrayList<>();
            if (logbookHomeType1 != null) {
                etl.add(logbookHomeType1);
            }
            if (logbookHomeType2 != null) {
                etl.add(logbookHomeType2);
            }
            if (logbookHomeType3 != null) {
                etl.add(logbookHomeType3);
            }

            for (EntityType et : etl) {
                List<ItemDomainLogbook> items = null;
                ItemDomainLogbookHomeObject homeObject;
                if (et.getEntityTypeChildren().isEmpty()) {
                    items = itemDomainLogbookFacade.findByDomainNameAndEntityTypeOrderByLastModifiedDate(getDefaultDomainName(), et.getName(), limit);
                    homeObject = new ItemDomainLogbookHomeObject(et, items);
                } else {
                    homeObject = new ItemDomainLogbookHomeObject(et);
                }

                logbookHome.add(homeObject);
            }
        }

        return logbookHome;

    }

    public List<EntityType> getLogbookHomeTypeCandidateList() {
        if (logbookHomeTypeCandidateList == null) {
            logbookHomeTypeCandidateList = new ArrayList<>();
            List<EntityType> topLevelEntityTypes = getTopLevelEntityTypeList();

            for (EntityType et : topLevelEntityTypes) {
                logbookHomeTypeCandidateList.add(et);
                logbookHomeTypeCandidateList.addAll(et.getEntityTypeChildren());
            }
        }
        return logbookHomeTypeCandidateList;
    }

    public EntityType getLogbookHomeType1() {
        return logbookHomeType1;
    }

    public void setLogbookHomeType1(EntityType logbookHomeType1) {
        this.logbookHomeType1 = logbookHomeType1;
    }

    public EntityType getLogbookHomeType2() {
        return logbookHomeType2;
    }

    public void setLogbookHomeType2(EntityType logbookHomeType2) {
        this.logbookHomeType2 = logbookHomeType2;
    }

    public EntityType getLogbookHomeType3() {
        return logbookHomeType3;
    }

    public void setLogbookHomeType3(EntityType logbookHomeType3) {
        this.logbookHomeType3 = logbookHomeType3;
    }

    private void setLogbookHomeSettings() {
        settingObject.setDisplayHomeLogbookTypeId1(-1);
        settingObject.setDisplayHomeLogbookTypeId2(-1);
        settingObject.setDisplayHomeLogbookTypeId3(-1);

        if (logbookHomeType1 != null) {
            settingObject.setDisplayHomeLogbookTypeId1(logbookHomeType1.getId());
        }
        if (logbookHomeType2 != null) {
            settingObject.setDisplayHomeLogbookTypeId2(logbookHomeType2.getId());
        }
        if (logbookHomeType3 != null) {
            settingObject.setDisplayHomeLogbookTypeId3(logbookHomeType3.getId());
        }

    }

    private String homeRedirect() {
        return "home?faces-redirect=true";
    }

    public String resetLogbookHome() {
        UserInfo user = SessionUtility.getUser();
        settingObject.resetLogbookHomeSettings(user);

        settingObject.saveListSettingsForSessionSettingEntityActionListener(null);
        SettingController settingController = getSettingController();
        settingController.saveSettingListForSettingEntity();

        LoginController instance = LoginController.getInstance();
        instance.resetSession();

        return homeRedirect();
    }

    public String saveLogbookHome() {
        setLogbookHomeSettings();
        settingObject.saveListSettingsForSessionSettingEntityActionListener(null);

        SettingController settingController = getSettingController();
        settingController.saveSettingListForSettingEntity();

        return homeRedirect();
    }

    public String saveLogbookHomeForAll() {
        LoginController instance = LoginController.getInstance();
        if (!instance.isLoggedInAsAdmin()) {
            SessionUtility.addErrorMessage("Error", "Only admins can save defaults for all.");
            return null;
        }

        // Update currently shown home page for logged in admin. 
        setLogbookHomeSettings();

        String DisplayLogbookType1Key = ItemDomainLogbookSettings.DisplayLogbookTypeId1Key;
        String DisplayLogbookType2Key = ItemDomainLogbookSettings.DisplayLogbookTypeId2Key;
        String DisplayLogbookType3Key = ItemDomainLogbookSettings.DisplayLogbookTypeId3Key;

        SettingTypeControllerUtility stcu = new SettingTypeControllerUtility();
        List<SettingType> settingList = new ArrayList<>();

        updateLogbookSettingDefaultValue(stcu, DisplayLogbookType1Key, logbookHomeType1, settingList);
        updateLogbookSettingDefaultValue(stcu, DisplayLogbookType2Key, logbookHomeType2, settingList);
        updateLogbookSettingDefaultValue(stcu, DisplayLogbookType3Key, logbookHomeType3, settingList);

        UserInfo user = SessionUtility.getUser();
        try {
            stcu.updateList(settingList, user);
        } catch (CdbException ex) {
            SessionUtility.addErrorMessage("ERROR", ex.getErrorMessage());
        } catch (RuntimeException ex) {
            SessionUtility.addErrorMessage("ERROR", ex.getMessage());
        }

        return homeRedirect();
    }

    private void updateLogbookSettingDefaultValue(SettingTypeControllerUtility stcu, String settingKey, EntityType selectedSetting, List<SettingType> settingTypeList) {
        SettingType setting = stcu.findByName(settingKey);

        if (selectedSetting == null) {
            setting.setDefaultValue(null);
        } else {
            Integer id = selectedSetting.getId();
            setting.setDefaultValue(id + "");
        }

        settingTypeList.add(setting);
    }

    // </editor-fold>
    public final String getCurrentListPermalink() {
        if (fullListMode) {
            String redirect = String.format("%s/list?et=%d", getDomainPath(), FULL_LIST_ET_ID);
            return String.format("%s%s", contextRootPermanentUrl, redirect);
        }

        if (currentEntityType != null) {
            String redirect = getListRedirectForEntityType(currentEntityType, true, true);
            String viewPath = String.format("%s%s", contextRootPermanentUrl, redirect);
            return viewPath;
        }
        return null;
    }

    public List<EntityType> getTopLevelEntityTypeList() {
        if (topLevelEntityTypeList == null) {
            topLevelEntityTypeList = entityTypeFacade.findTopLevelByDomain(getDefaultDomain().getId());
        }

        return topLevelEntityTypeList;
    }

    public boolean isActivePage(Integer entityTypeId) {
        if (currentEntityType != null) {
            return Objects.equals(currentEntityType.getId(), entityTypeId);
        }
        return false;
    }

    public boolean isActiveParentPage(Integer parentEntityTypeId) {
        if (currentEntityType != null) {
            EntityType parentEntityType = currentEntityType.getParentEntityType();
            if (parentEntityType != null) {
                return Objects.equals(parentEntityType.getId(), parentEntityTypeId);
            }
        }
        return false;
    }

    public String getLogPermalink(int logId) {
        String currentEntityPermalink = getCurrentEntityPermalink();
        return currentEntityPermalink + "&logId=" + logId;
    }

    @Override
    public String prepareCreate() {
        generatedName = "";
        return super.prepareCreate();
    }

    // True while the item's owner group is still the one auto-applied from the current logbook.
    public boolean isOwnerGroupAutoSelectedForCurrent() {
        return ItemDomainLogbookControllerUtility.isOwnerUserGroupDefaultForLogbookType(
                getCurrent(), currentEntityType);
    }

    // Tooltip text for the auto-selected owner group indicator, or null if not auto-selected.
    public String getAutoSelectedOwnerGroupMessage() {
        if (!isOwnerGroupAutoSelectedForCurrent()) {
            return null;
        }

        String groupName = getCurrent().getEntityInfo().getOwnerUserGroup().getName();
        String logbookName = currentEntityType.getAvailableLongDisplayName();

        return String.format(
                "Owner group '%s' was automatically selected as the default group for logbook '%s'. You may change it.",
                groupName, logbookName);
    }

    @Override
    public String create() {
        if (!generatedName.isBlank()) {
            ItemDomainLogbook current = getCurrent();
            String name = current.getName();
            String strippedGeneratedName = generatedName.strip();
            String strippedName = name.strip();
            if (strippedGeneratedName.equals(strippedName)) {
                String errorMessage = String.format(
                        "Please specify more descriptive name beyond autogenerated one: '%s'.",
                        generatedName);
                SessionUtility.addErrorMessage("Change Name", errorMessage);
                return null;
            }
        }
        return super.create();
    }

    // <editor-fold defaultstate="collapsed" desc="Studies functionality.">        
    public String prepareCreateStudies() {
        String redirect = prepareCreate();

        LocalDateTime now = LocalDateTime.now();
        Integer hour = now.getHour();

        int year = now.getYear();
        int month = now.getMonthValue();
        int day = now.getDayOfMonth();
        int shift;

        if (hour < 8) { // Shift 1 0 - 8
            shift = 1;
        } else if (hour < 16) { // Shift 2 8-16
            shift = 2;
        } else { // Shift 3 16-24
            shift = 3;
        }

        // yyyy/mm/dd/shift
        String shiftName = String.format("[%d/%02d/%02d/%d] ", year, month, day, shift);

        ItemDomainLogbook current = getCurrent();
        generatedName = shiftName;
        current.setName(generatedName);

        return redirect;
    }

    // </editor-fold>
    // <editor-fold defaultstate="collapsed" desc="Advanced Search">    
    public List<SelectItem> getSearchLogbookTypeSelectItemList() {
        if (searchLogbookTypeSelectItemList == null) {
            searchLogbookTypeSelectItemList = new ArrayList<>();
            List<EntityType> topLevelEntityTypeList = getTopLevelEntityTypeList();

            for (EntityType et : topLevelEntityTypeList) {
                if (et.getEntityTypeChildren().isEmpty()) {
                    SelectItem si = createSelectItemFromEntityType(et);
                    searchLogbookTypeSelectItemList.add(0, si);
                } else {
                    String groupName = et.getAvailableLongDisplayName();
                    SelectItemGroup group = new SelectItemGroup(groupName);
                    SelectItem[] groupList = new SelectItem[et.getEntityTypeChildren().size()];
                    group.setSelectItems(groupList);

                    for (int i = 0; i < groupList.length; i++) {
                        EntityType childEt = et.getEntityTypeChildren().get(i);
                        SelectItem selectItemEt = createSelectItemFromEntityType(childEt);
                        groupList[i] = selectItemEt;
                    }
                    searchLogbookTypeSelectItemList.add(group);
                }
            }
        }
        return searchLogbookTypeSelectItemList;
    }

    private SelectItem createSelectItemFromEntityType(EntityType entityType) {
        return new SelectItem(entityType, entityType.getAvailableLongDisplayName());
    }

    public List<EntityType> getSearchLogbookTypeList() {
        return searchLogbookTypeList;
    }

    public void setSearchLogbookTypeList(List<EntityType> searchLogbookTypeList) {
        searchOpts = null;
        this.searchLogbookTypeList = searchLogbookTypeList;
    }

    public List<ItemType> getSearchSystemList() {
        return searchSystemList;
    }

    public void setSearchSystemList(List<ItemType> searchSystemList) {
        searchOpts = null;
        this.searchSystemList = searchSystemList;
    }

    public List<UserInfo> getSearchUserList() {
        return searchUserList;
    }

    public void setSearchUserList(List<UserInfo> searchUserList) {
        searchOpts = null;
        this.searchUserList = searchUserList;
    }

    public Date getSearchModifiedStartDate() {
        return searchModifiedStartDate;
    }

    public void setSearchModifiedStartDate(Date searchModifiedStartDate) {
        searchOpts = null;
        this.searchModifiedStartDate = searchModifiedStartDate;
    }

    public Date getSearchModifiedEndDate() {
        return searchModifiedEndDate;
    }

    public void setSearchModifiedEndDate(Date searchModifiedEndDate) {
        searchOpts = null;
        this.searchModifiedEndDate = searchModifiedEndDate;
    }

    public Date getSearchCreatedStartDate() {
        return searchCreatedStartDate;
    }

    public void setSearchCreatedStartDate(Date searchCreatedStartDate) {
        searchOpts = null;
        this.searchCreatedStartDate = searchCreatedStartDate;
    }

    public Date getSearchCreatedEndDate() {
        return searchCreatedEndDate;
    }

    public void setSearchCreatedEndDate(Date searchCreatedEndDate) {
        searchOpts = null;
        this.searchCreatedEndDate = searchCreatedEndDate;
    }

    // </editor-fold>
    // <editor-fold defaultstate="collapsed" desc="Operations functionality.">
    public void prepareCreateOperationsItem(String onSuccess) {
        prepareCreate();

        ItemDomainLogbook current = getCurrent();
        List<ItemDomainLogbook> templatesList = getTemplatesList();

        // Apply template
        for (ItemDomainLogbook template : templatesList) {
            if (template.getName().equals(OPS_TEMPLATE_NAME)) {
                templateToCreateNewItem = template;
                break;
            }
        }
        if (templateToCreateNewItem == null) {
            SessionUtility.addErrorMessage("Cannot proceed", "'" + OPS_TEMPLATE_NAME + "' template must be created before proceeding.");
            return;
        }
        completeSelectionOfTemplate();

        List<ItemDomainLogbook> logbookSections = current.getLogbookSections();

        if (logbookSections.size() != 6) {
            SessionUtility.addErrorMessage("Error", "Template'" + OPS_TEMPLATE_NAME + "' must have 6 sections.");
            return;
        }

        opsSectionCopyList = new ArrayList<>();
        opsSelectedCopyList = new ArrayList<>();
        initialOpsSelectionReset = true;

        for (int i : COPY_OPS_SHIFT_SECTIONS_INX) {
            ItemDomainLogbook section = logbookSections.get(i);

            opsSelectedCopyList.add(section.getName());
            opsSectionCopyList.add(section.getName());
        }

        // Generate shift name 
        generateShiftName(current);

        SessionUtility.executeRemoteCommand(onSuccess);
    }

    private void generateShifTimes(ItemDomainLogbook shiftItem) {
        LocalDateTime now = LocalDateTime.now();

        Integer shiftStart = null;
        Integer shiftEnd = null;

        DayOfWeek dayOfWeek = now.getDayOfWeek();
        Integer hour = now.getHour();

        if (hour < 5 || hour >= 17) {
            shiftStart = 18;
            shiftEnd = 6;
        } else { // if ( 5<= hour <= 16) {
            shiftStart = 6;
            shiftEnd = 18;
        }

        LocalDateTime timeStart = now.withHour(shiftStart);
        LocalDateTime timeEnd = now.withHour(shiftEnd);

        if (shiftStart > shiftEnd) {
            timeStart = now;
            timeEnd = null;

            if (hour < 5) {
                // Shift created on next day
                timeEnd = timeStart;
                timeStart = now.minusHours(24);
            } else { // if (hour >= 17)
                timeEnd = timeStart.plusHours(24);
            }

            // Set the start and end dates. 
            timeStart = timeStart.withHour(shiftStart);
            timeEnd = timeEnd.withHour(shiftEnd);
        }

        timeStart = timeStart.withMinute(0);
        timeEnd = timeEnd.withMinute(0);

        shiftItem.setOpsShiftStartTime(timeStart);
        shiftItem.setOpsShiftEndTime(timeEnd);
    }

    private String generateShiftName(ItemDomainLogbook shiftItem) {
        LocalDateTime timeStart = shiftItem.getOpsShiftStartTime();
        if (timeStart == null) {
            generateShifTimes(shiftItem);
            timeStart = shiftItem.getOpsShiftStartTime();
        }
        LocalDateTime timeEnd = shiftItem.getOpsShiftEndTime();

        String dayPart = "";
        String datePart = "";

        int startMonthDay = timeStart.getDayOfMonth();
        int endMonthDay = timeEnd.getDayOfMonth();

        if (startMonthDay != endMonthDay) {

            Month startMonth = timeStart.getMonth();
            Month endMonth = timeEnd.getMonth();

            dayPart = String.format("%s-%s", dayFormatter.format(timeStart), dayFormatter.format(timeEnd));

            if (startMonth == endMonth) {
                datePart = shortDateFormatter.format(timeStart);
                datePart = String.format("%s-%s", datePart, dayYearNumFormatter.format(timeEnd));
            } else {
                // Example: Sunday-Monday, December 31-January 1, 2024 [23:00-07:00] 
                datePart = shortDateFormatter.format(timeStart);
                datePart = String.format("%s-%s", datePart, dateFormatter.format(timeEnd));
            }
        } else {
            dayPart = dayFormatter.format(timeStart);
            datePart = dateFormatter.format(timeStart);
        }

        String shiftStart = timeFormatter.format(timeStart);
        String shiftEnd = timeFormatter.format(timeEnd);

        String shiftName = String.format("%s - %s [%s - %s]", dayPart, datePart, shiftStart, shiftEnd);
        shiftItem.setName(shiftName);
        return shiftName;

    }

    public void regenOpsShiftName() {
        ItemDomainLogbook current = getCurrent();
        generateShiftName(current);
    }

    public String createOperationsItem() {
        List<ItemDomainLogbook> opsLogDocuments = itemDomainLogbookFacade.findByDomainAndEntityTypeAndTopLevel(getDefaultDomainName(), OPS_ENTITY_TYPE_NAME);

        ItemDomainLogbook latestShiftDocument = null;
        for (int i = opsLogDocuments.size() - 1; i >= 0; i--) {
            ItemDomainLogbook logbook = opsLogDocuments.get(i);

            Item createdFromTemplate = logbook.getCreatedFromTemplate();
            if (createdFromTemplate == null) {
                continue;
            }
            if (createdFromTemplate.equals(templateToCreateNewItem)) {
                // Found latest shift log document. 
                latestShiftDocument = logbook;
                break;
            }
        }

        ItemDomainLogbook current = getCurrent();

        if (latestShiftDocument != null) {
            String name = current.getName();
            String latestName = latestShiftDocument.getName();

            if (name.equals(latestName)) {
                SessionUtility.addErrorMessage("Shift Exists", "Cannot create another shift since the current shift already exists.");
                return null;
            }
        }

        EntityInfo entityInfo = current.getEntityInfo();
        UserInfo createdByUser = entityInfo.getCreatedByUser();
        List<ItemDomainLogbook> logbookSections = current.getLogbookSections();
        List<ItemDomainLogbook> lastShiftSections = latestShiftDocument.getLogbookSections();

        // Get first section for personnel and shift type. 
        ItemDomainLogbook sectionOne = logbookSections.get(0);
        String opsPersonnel = current.getOpsPersonnel();
        String opsShiftType = current.getOpsShiftType();
        LocalDateTime opsShiftStartTime = current.getOpsShiftStartTime();
        LocalDateTime opsShiftEndTime = current.getOpsShiftEndTime();
        String shiftStartValue = DateTimeFormatter.ISO_DATE_TIME.format(opsShiftStartTime);
        String shiftEndValue = DateTimeFormatter.ISO_DATE_TIME.format(opsShiftEndTime);

        // Find shift length. 
        long minutes = ChronoUnit.MINUTES.between(opsShiftStartTime, opsShiftEndTime);
        double hours = minutes / 60.0;
        // Additional time that is defined in template.
        hours += getDocumentLockoutHours();
        setDocumentLockoutHours(hours);

        try {
            // Add properties
            addSystemPropertyValue(OPS_PERSONNEL_PROPERTY_TYPE_NAME, false, opsPersonnel);
            addSystemPropertyValue(OPS_SHIFT_TYPE_PROPERTY_TYPE_NAME, false, opsShiftType);
            addSystemPropertyValue(OPS_SHIFT_START_PROPERTY_TYPE_NAME, false, shiftStartValue);
            addSystemPropertyValue(OPS_SHIFT_END_PROPERTY_TYPE_NAME, false, shiftEndValue);
        } catch (CdbException ex) {
            SessionUtility.addErrorMessage("Error", ex.getErrorMessage());
            return null;
        }

        String sectionOneContents = String.format(OPS_GENERAL_FIRST_LOG_ENTRY, opsPersonnel, opsShiftType);
        sectionOne.addLogEntry(sectionOneContents, createdByUser);

        if (latestShiftDocument != null) {
            // Copy some sections to new shift log.
            for (int sectionIndex = 0; sectionIndex < logbookSections.size(); sectionIndex++) {
                ItemDomainLogbook newSection = logbookSections.get(sectionIndex);
                String name = newSection.getName();

                if (opsSelectedCopyList.contains(name)) {
                    ItemDomainLogbook lastSection = lastShiftSections.get(sectionIndex);
                    ItemDomainLogbookControllerUtility.copyLogs(lastSection, newSection);
                }
            }
        } else {
            SessionUtility.addInfoMessage("Info", "Created new shift, no previous shift found.");
        }

        return create();
    }

    public List<String> getOpsSectionCopyList() {
        return opsSectionCopyList;
    }

    public List<String> getOpsSelectedCopyList() {
        return opsSelectedCopyList;
    }

    public void setOpsSelectedCopyList(List<String> opsSelectedCopyList) {
        // UI will clear the default list on the initial update of widget. 
        if (opsSelectedCopyList.size() == 0 && initialOpsSelectionReset) {
            initialOpsSelectionReset = false;
            return;
        }
        this.opsSelectedCopyList = opsSelectedCopyList;
    }

    // </editor-fold>    
    // <editor-fold defaultstate="collapsed" desc="FacesConverter">
    @FacesConverter(forClass = ItemDomainLogbook.class)
    public static class ItemDomainLogbookControllerConverter implements Converter {

        @Override
        public Object getAsObject(FacesContext facesContext, UIComponent component, String value) {
            try {
                if (value == null || value.length() == 0) {
                    return null;
                }
                ItemDomainLogbookController controller = (ItemDomainLogbookController) facesContext.getApplication().getELResolver().
                        getValue(facesContext.getELContext(), null, controllerNamed);
                return controller.getEntity(getIntegerKey(value));
            } catch (Exception ex) {
                // we cannot get entity from a given key
                logger.warn("Value " + value + " cannot be converted to logbook domain item.");
                return null;
            }
        }

        Integer getIntegerKey(String value) {
            return Integer.valueOf(value);
        }

        String getStringKey(Integer value) {
            StringBuilder sb = new StringBuilder();
            sb.append(value);
            return sb.toString();
        }

        @Override
        public String getAsString(FacesContext facesContext, UIComponent component, Object object) {
            if (object == null) {
                return null;
            }
            if (object instanceof ItemDomainLogbook) {
                ItemDomainLogbook o = (ItemDomainLogbook) object;
                return getStringKey(o.getId());
            } else {
                throw new IllegalArgumentException("object " + object + " is of type " + object.getClass().getName() + "; expected type: " + ItemDomainLogbook.class.getName());
            }
        }

    }
// </editor-fold>
}
