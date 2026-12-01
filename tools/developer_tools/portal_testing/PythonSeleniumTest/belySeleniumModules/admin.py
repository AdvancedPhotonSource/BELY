#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

Admin pages: users, property types, system logs and sessions.
"""
from selenium.webdriver.common.by import By

from belySeleniumModules.belySeleniumModuleBase import BelySeleniumModuleBase

USER_LIST_FORM = 'viewUserInfoListForm'
USER_LIST_TABLE = USER_LIST_FORM + ':userInfoListDataTable'
USER_VIEW_FORM = 'viewUserInfoForm'
USER_EDIT_FORM = 'editUserInfoForm'

PROPERTY_TYPE_LIST_FORM = 'viewPropertyTypeListForm'
PROPERTY_TYPE_LIST_TABLE = PROPERTY_TYPE_LIST_FORM + ':propertyTypeListDataTable'
PROPERTY_TYPE_NAME_FILTER = PROPERTY_TYPE_LIST_TABLE + ':propertyTypeNameFilter:filter'
PROPERTY_TYPE_CREATE_FORM = 'addPropertyTypeForm'
PROPERTY_TYPE_VIEW_FORM = 'viewPropertyTypeForm'

SYSTEM_LOG_FORM = 'systemLogForm'
SYSTEM_LOG_TABLE = SYSTEM_LOG_FORM + ':systemLogDataTable'
SYSTEM_SESSIONS_TABLE = 'systemSessionsForm:systemSessionsDataTable'


class Admin(BelySeleniumModuleBase):

    def page_title(self):
        return self._wait_for_visible_xpath('//div[@class="pageTitle"]/h1').text.strip()

    # --- Users ------------------------------------------------------------

    def open_user_list(self):
        self._navigate_to_url('views/userInfo/list')
        self._wait_for_id(USER_LIST_TABLE)

    def user_list_usernames(self):
        return [row.get('Username', '').strip() for row in self._read_data_table(USER_LIST_TABLE)]

    def open_user_from_list(self, username):
        link_xpath = '//*[@id="%s_data"]//a[normalize-space()="%s"]' % (USER_LIST_TABLE, username)
        self._wait_for_xpath_and_js_click(link_xpath)
        self._wait_for_url_contains('userInfo/view')
        self._wait_for_id(USER_VIEW_FORM)

    def user_settings_headers(self):
        table = self._wait_for_xpath('//*[substring(@id, string-length(@id) - 24) = ":userSettingListDataTable"]')
        header = self._wait_for_xpath('//*[@id="%s_head"]/tr' % table.get_attribute('id'))
        return [self._column_title(cell) for cell in header.find_elements(By.TAG_NAME, 'th')]

    def edit_current_user_and_return(self):
        self._wait_for_id_and_js_click('%s:userInfoViewEditButton' % USER_VIEW_FORM)
        self._wait_for_url_contains('userInfo/edit')
        self._wait_for_xpath('//*[substring(@id, string-length(@id) - 28) = ":userSettingEditListDataTable"]')
        self._wait_for_id_and_js_click('%s:userInfoEditViewButton' % USER_EDIT_FORM)
        self._wait_for_url_contains('userInfo/view')
        self._wait_for_id(USER_VIEW_FORM)

    # --- Property types ---------------------------------------------------

    def open_property_type_list(self):
        self._navigate_to_url('views/propertyType/list')
        self._wait_for_id(PROPERTY_TYPE_LIST_TABLE)

    def property_type_names(self):
        return [row.get('Name', '').strip() for row in self._read_data_table(PROPERTY_TYPE_LIST_TABLE)]

    def create_property_type(self, name, category='Documentation'):
        self.open_property_type_list()
        self._wait_for_id_and_js_click('%s:propertyTypeAddButton' % PROPERTY_TYPE_LIST_FORM)
        self._wait_for_url_contains('propertyType/create')
        self._select_one_menu('%s:category' % PROPERTY_TYPE_CREATE_FORM, category)
        self._replace_text_in_id('%s:name' % PROPERTY_TYPE_CREATE_FORM, name)
        self._replace_text_in_id('%s:description' % PROPERTY_TYPE_CREATE_FORM, 'Created by Selenium')
        self._wait_for_id_and_js_click('%s:propertyTypeCreateSaveButton' % PROPERTY_TYPE_CREATE_FORM)
        self._wait_for_url_contains('propertyType/view')
        return self._wait_for_id('%s:name' % PROPERTY_TYPE_VIEW_FORM).text.strip()

    def delete_current_property_type(self):
        self._wait_for_id_and_js_click('%s:propertyTypeViewDeleteButton' % PROPERTY_TYPE_VIEW_FORM)
        self._wait_for_id_and_js_click('%s:confirmDestroyPropertyType' % PROPERTY_TYPE_VIEW_FORM)
        self._wait_for_url_contains('propertyType/list')
        self._wait_for_ui_idle()

    def filter_property_types(self, text):
        def filtered(driver):
            name_filter = driver.find_element(By.ID, PROPERTY_TYPE_NAME_FILTER)
            if (name_filter.get_attribute('value') or '') != text:
                self._fire_value(name_filter, text)
                return False
            self._wait_for_ajax_idle()
            return all(text.lower() in name.lower() for name in self.property_type_names())

        self._wait_until(filtered, timeout=self.AJAX_IDLE_TIMEOUT)
        return self.property_type_names()

    # --- System logs and sessions ----------------------------------------

    def open_system_logs(self):
        self._navigate_to_url('views/adminLog/browseSystemLogs')
        self._wait_for_id(SYSTEM_LOG_TABLE)

    def select_log_level(self, level_name):
        item_xpath = ('//*[@id="%s:filterViewItemCategorySelection"]//li[normalize-space()="%s"]'
                      % (SYSTEM_LOG_FORM, level_name))
        self._wait_for_xpath_and_js_click(item_xpath)
        # onchange re-renders the panel grid that holds the table.
        self._wait_until(lambda driver: self.system_log_rows())

    def system_log_rows(self):
        return self._read_data_table(SYSTEM_LOG_TABLE)

    def filter_system_logs(self, column_title, text):
        filter_xpath = ('//*[@id="%s_head"]//th[.//span[contains(@class, "ui-column-title") and normalize-space()="%s"]]'
                        '//input' % (SYSTEM_LOG_TABLE, column_title))

        def filtered(driver):
            column_filter = driver.find_element(By.XPATH, filter_xpath)
            if (column_filter.get_attribute('value') or '') != text:
                self._fire_value(column_filter, text)
                return False
            self._wait_for_ajax_idle()
            rows = self.system_log_rows()
            return rows and all(text.lower() in row.get(column_title, '').lower() for row in rows)

        self._wait_until(filtered, timeout=self.AJAX_IDLE_TIMEOUT)
        return self.system_log_rows()

    def open_system_sessions(self):
        self._navigate_to_url('views/system/browseSystemSessions')
        self._wait_for_id(SYSTEM_SESSIONS_TABLE)

    def system_session_rows(self):
        return self._read_data_table(SYSTEM_SESSIONS_TABLE)
