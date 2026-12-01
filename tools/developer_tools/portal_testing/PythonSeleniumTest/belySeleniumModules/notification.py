#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

Notification configurations on the user view page and the unsubscribe page.
"""
from selenium.webdriver.common.by import By

from belySeleniumModules.belySeleniumModuleBase import BelySeleniumModuleBase

UNSUBSCRIBE_VIEW = 'views/notificationConfiguration/unsubscribe'
USER_VIEW_FORM = 'viewUserInfoForm'
EDIT_DIALOG_XPATH = '//*[contains(@id, "notificationConfigurationEditDialog") and contains(@class, "ui-dialog")]'


def by_id_suffix(suffix):
    # The list lives inside an accordion tab with a generated naming container id.
    return '//*[substring(@id, string-length(@id) - %d) = ":%s"]' % (len(suffix), suffix)


class NotificationConfiguration(BelySeleniumModuleBase):

    def open_user_view(self, user_id):
        self._navigate_to_url('views/userInfo/view?id=%d' % user_id)
        self._wait_for_id(USER_VIEW_FORM)

    def config_names(self):
        table = self._wait_for_xpath(by_id_suffix('notificationConfigListDataTable'))
        return [row.get('Name', '').strip() for row in self._read_data_table(table.get_attribute('id'))]

    def add_email_configuration(self, name):
        self._wait_for_xpath_and_js_click(by_id_suffix('addEmailNotificationConfigButton'))
        self._wait_for_visible_xpath(EDIT_DIALOG_XPATH)
        name_input = self._wait_for_visible_xpath(by_id_suffix('notificationConfigName'))
        self._replace_text_in_id(name_input.get_attribute('id'), name)
        self._wait_for_xpath_and_js_click(by_id_suffix('notificationConfigSaveButton'))
        self._wait_for_invisible_by_xpath(EDIT_DIALOG_XPATH)
        self._wait_until(lambda driver: name in self.config_names())

    def edit_dialog_header(self):
        return self._find_by_xpath(EDIT_DIALOG_XPATH + '//span[contains(@class, "ui-dialog-title")]').text

    def config_row_xpath(self, name):
        table = self._wait_for_xpath(by_id_suffix('notificationConfigListDataTable'))
        return '//*[@id="%s_data"]/tr[td[normalize-space()="%s"]]' % (table.get_attribute('id'), name)

    def send_test_notification(self, name):
        self._wait_for_xpath_and_js_click(self.config_row_xpath(name) + '//a[contains(@class, "fa-paper-plane")]')
        self._wait_for_ui_idle()

    def delete_configuration(self, name):
        self._wait_for_xpath_and_js_click(self.config_row_xpath(name) + '//a[contains(@class, "fa-trash")]')
        self._wait_for_xpath_and_js_click(by_id_suffix('notificationConfigDeleteButton'))
        self._wait_until(lambda driver: name not in self.config_names())

    def open_unsubscribe(self, query=''):
        self._navigate_to_url(UNSUBSCRIBE_VIEW + query)
        return self._wait_for_id('unsubscribeForm').text
