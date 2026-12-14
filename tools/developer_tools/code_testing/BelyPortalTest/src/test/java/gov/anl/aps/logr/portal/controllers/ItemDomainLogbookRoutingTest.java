/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.portal.controllers;

import gov.anl.aps.logr.portal.constants.EntityTypeName;
import gov.anl.aps.logr.portal.controllers.settings.ItemDomainLogbookSettings;
import gov.anl.aps.logr.portal.model.ItemDomainLogbookLazyDataModel;
import gov.anl.aps.logr.portal.model.db.beans.EntityTypeFacade;
import gov.anl.aps.logr.portal.model.db.entities.Domain;
import gov.anl.aps.logr.portal.model.db.entities.EntityType;
import gov.anl.aps.logr.portal.model.db.entities.ItemDomainLogbook;
import jakarta.faces.component.UIViewRoot;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.ExternalContextWrapper;
import jakarta.faces.context.FacesContextWrapper;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public class ItemDomainLogbookRoutingTest {

    private static final String LOGBOOK = "/views/itemDomainLogbook";
    private static final String STANDARD_LIST = LOGBOOK + "/list";
    private static final String PLUGIN_LIST = "/views/plugins/pages/exampleLogbookCreate/list.xhtml";

    private TestFacesContext faces;
    private TestController controller;

    @Before
    public void setUp() {
        faces = new TestFacesContext();
        controller = new TestController();
    }

    @After
    public void tearDown() {
        TestFacesContext.clear();
    }

    @Test
    public void standardListSelectsRequestedType() {
        controller.putType(5, "sandbox", "");
        controller.processPreRenderList();

        assertTrue(controller.isActivePage(5));
        assertFalse(controller.isFullListMode());
        assertTrue(controller.getCurrentListPermalink().endsWith(STANDARD_LIST + "?et=5"));
    }

    @Test
    public void legacyCustomListsStillRouteToBuiltInViews() {
        controller.putType(4, "ops", "opsList");
        controller.putType(7, "studies-sr", "studiesList");
        for (var route : Map.of("4", "opsList", "7", "studiesList").entrySet()) {
            faces.typeId = route.getKey();
            controller.processPreRenderList();

            assertEquals("/bely" + LOGBOOK + "/" + route.getValue(), faces.redirect);
            assertTrue(controller.isActivePage(Integer.valueOf(route.getKey())));
        }
    }

    @Test
    public void allDocumentsSentinelStillRoutesToFullList() {
        faces.typeId = "-1";
        controller.processPreRenderList();

        assertEquals("/bely" + LOGBOOK + "/fullList", faces.redirect);
        assertNull(controller.lookedUpTypeId);
    }

    @Test
    public void malformedAndUnknownIdsReportAnInvalidRequest() {
        controller.putType(5, "sandbox", "");
        controller.processPreRenderList();
        faces.redirect = null;
        for (String invalidId : List.of("bad", "2147483647")) {
            faces.typeId = invalidId;
            controller.invalidRequest = null;
            controller.processPreRenderList();

            assertEquals("Invalid logbook type.", controller.invalidRequest);
            assertNull(faces.redirect);
        }
    }

    @Test
    public void deployedPluginListReceivesExplicitTypeId() {
        controller.putType(5, "sandbox", "plugin:exampleLogbookCreate");
        faces.deployedView = PLUGIN_LIST;
        controller.processPreRenderList();

        assertEquals("/bely" + PLUGIN_LIST + "?et=5", faces.redirect);
        assertTrue(controller.getCurrentListPermalink().endsWith(STANDARD_LIST + "?et=5"));
    }

    @Test
    public void missingOrMalformedPluginListRendersStandardListWithoutRedirect() {
        for (String customList : List.of("plugin:exampleLogbookCreate", "plugin:../exampleLogbookCreate")) {
            controller.putType(5, "sandbox", customList);
            controller.processPreRenderList();

            assertTrue(controller.isActivePage(5));
            assertNull(faces.redirect);
            assertNull(controller.invalidRequest);
        }
    }

    @Test
    public void documentViewSectionShowsOnlyForTheAssignedPlugin() {
        openDocument("plugin:exampleLogbookCreate");

        assertTrue(controller.isPluginDocumentView("exampleLogbookCreate"));
        assertFalse(controller.isPluginDocumentView("otherPlugin"));
        assertFalse(controller.isPluginDocumentView(null));
    }

    @Test
    public void documentViewSectionHiddenForUnassignedTypes() {
        for (String customList : Arrays.asList(null, "", "opsList", "studiesList", "plugin:", "exampleLogbookCreate")) {
            openDocument(customList);
            assertFalse(customList, controller.isPluginDocumentView("exampleLogbookCreate"));
        }
        controller.setCurrent(null);
        assertFalse(controller.isPluginDocumentView("exampleLogbookCreate"));
    }

    @Test
    public void documentViewSectionHiddenForTemplatesParentAndForeignTypes() {
        ItemDomainLogbook document = openDocument("plugin:exampleLogbookCreate");
        EntityType primary = document.getEntityTypeList().get(0);
        document.setEntityTypeListFromApi(List.of(primary, new EntityType(9, EntityTypeName.template.getValue())));
        assertFalse(controller.isPluginDocumentView("exampleLogbookCreate"));

        document = openDocument("plugin:exampleLogbookCreate");
        document.getEntityTypeList().get(0).setEntityTypeChildren(List.of(new EntityType(9, "child")));
        assertFalse(controller.isPluginDocumentView("exampleLogbookCreate"));

        document = openDocument("plugin:exampleLogbookCreate");
        document.getEntityTypeList().get(0).setAllowedDomainList(List.of());
        assertFalse(controller.isPluginDocumentView("exampleLogbookCreate"));
    }

    private ItemDomainLogbook openDocument(String customList) {
        controller.putType(6, "documentType", customList);
        ItemDomainLogbook document = new ItemDomainLogbook();
        document.setId(42);
        document.setEntityTypeListFromApi(List.of(controller.types.get(6)));
        controller.setCurrent(document);
        return document;
    }

    private static final class TestController extends ItemDomainLogbookController {
        private final Map<Integer, EntityType> types = new HashMap<>();
        private ItemDomainLogbook currentDocument;
        private final Domain logbookDomain = new Domain();
        private Integer lookedUpTypeId;
        private String invalidRequest;

        TestController() {
            logbookDomain.setId(1);
            itemProjectController = new ItemProjectController();
            entityTypeFacade = new EntityTypeFacade() {
                @Override
                public EntityType find(Object id) {
                    lookedUpTypeId = (Integer) id;
                    return types.get(id);
                }
            };
        }

        void putType(int id, String name, String customList) {
            EntityType type = new EntityType(id, name);
            type.setCustomListUrl(customList);
            type.setEntityTypeChildren(List.of());
            type.setAllowedDomainList(List.of(logbookDomain));
            types.put(id, type);
        }

        @Override
        protected ItemDomainLogbookSettings createNewSettingObject() {
            return new ItemDomainLogbookSettings(this) {
                @Override
                public boolean updateSettings() {
                    return false;
                }
            };
        }

        @Override
        public String getDomainPath() {
            return LOGBOOK;
        }

        @Override
        public ItemDomainLogbook getCurrent() {
            return currentDocument;
        }

        @Override
        public void setCurrent(ItemDomainLogbook current) {
            currentDocument = current;
        }

        @Override
        public Integer getDomainId() {
            return logbookDomain.getId();
        }

        @Override
        public ItemDomainLogbookLazyDataModel createItemLazyDataModel() {
            return new ItemDomainLogbookLazyDataModel(null, logbookDomain, settingObject);
        }

        @Override
        public void handleInvalidSessionRequest(String message) {
            invalidRequest = message;
        }
    }

    private static final class TestFacesContext extends FacesContextWrapper {
        private String typeId = "5";
        private String redirect;
        private String deployedView;
        private final Map<Object, Object> attributes = new HashMap<>();
        private final UIViewRoot root;
        private final ExternalContext external = new ExternalContextWrapper(null) {
            private final Map<String, Object> application = new HashMap<>();

            @Override
            public Map<String, Object> getApplicationMap() {
                return application;
            }

            @Override
            public Map<String, String> getRequestParameterMap() {
                return Map.of("et", typeId);
            }

            @Override
            public String getRequestContextPath() {
                return "/bely";
            }

            @Override
            public void redirect(String url) {
                redirect = url;
            }

            @Override
            public URL getResource(String path) throws MalformedURLException {
                return path.equals(deployedView) ? URI.create("file:" + path).toURL() : null;
            }
        };

        TestFacesContext() {
            super(null);
            setCurrentInstance(this);
            root = new UIViewRoot();
            root.setViewId(STANDARD_LIST + ".xhtml");
        }

        @Override
        public UIViewRoot getViewRoot() {
            return root;
        }

        @Override
        public ExternalContext getExternalContext() {
            return external;
        }

        @Override
        public Map<Object, Object> getAttributes() {
            return attributes;
        }

        static void clear() {
            setCurrentInstance(null);
        }
    }
}
