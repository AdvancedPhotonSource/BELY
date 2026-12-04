#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

Logbook lists, log documents and log entries (views/itemDomainLogbook).
"""
import re

from selenium.common.exceptions import StaleElementReferenceException
from selenium.webdriver.common.by import By

from belySeleniumModules.belySeleniumModuleBase import BelySeleniumModuleBase, data_file_path

LOGBOOK_VIEWS = 'views/itemDomainLogbook'

# Entity type ids from db/sql/test/populate_entity_type.sql.
SANDBOX_ET_ID = 5
SR_STUDIES_ET_ID = 7

SANDBOX_LIST = '%s/list?et=%d' % (LOGBOOK_VIEWS, SANDBOX_ET_ID)
OPS_LIST = '%s/opsList' % LOGBOOK_VIEWS
SR_STUDIES_LIST = '%s/list?et=%d' % (LOGBOOK_VIEWS, SR_STUDIES_ET_ID)
FULL_LIST = '%s/fullList' % LOGBOOK_VIEWS
TEMPLATE_LIST = '%s/templateList' % LOGBOOK_VIEWS

LIST_FORM = 'logbookListForm'
LIST_TABLE = LIST_FORM + ':logbookListDataTable'
LIST_ADD_BUTTON = LIST_FORM + ':logbookAddButton'
NAME_COLUMN = LIST_TABLE + ':logbookListObjectNameColumn'
NAME_FILTER = NAME_COLUMN + ':filter'
PAGE_TITLE_XPATH = '//div[@class="pageTitle"]/h1'

CREATE_FORM = 'addComponentForm'
EDIT_FORM = 'logbookEditForm'
VIEW_FORM = 'logbookViewForm'

ENTRY_DIALOG = VIEW_FORM + ':logbookLogbookLogAddDialog'
ENTRY_TEXTAREA = VIEW_FORM + ':logEntryEditTabView:logbookLogEntryValue'
ENTRY_SAVE_BUTTON = VIEW_FORM + ':logbookSaveLogbookLogButton'
ENTRY_ATTACHMENTS = VIEW_FORM + ':logbookLogAttachmentsValue'
ENTRY_PREVIEW = VIEW_FORM + ':logEntryEditTabView:logEntryMarkdownPreview'


def entry_xpath(log_id):
    return '//div[@id="log-%d"]' % log_id


def entry_footer_xpath(log_id):
    # Direct child only: replies nest their own footers inside the parent entry.
    return entry_xpath(log_id) + '/div[@class="logFooter"]'


def button_with_text_xpath(text, container_xpath=''):
    return '%s//button[.//span[normalize-space()="%s"]]' % (container_xpath, text)


class Logbook(BelySeleniumModuleBase):

    # --- Lists ------------------------------------------------------------

    def open_list(self, list_path):
        self._navigate_to_url(list_path)
        self._wait_for_id(LIST_TABLE)

    def page_title(self):
        return self._wait_for_visible_xpath(PAGE_TITLE_XPATH).text.strip()

    def list_column_headers(self):
        header = self._wait_for_xpath('//*[@id="%s_head"]/tr' % LIST_TABLE)
        return [self._column_title(cell) for cell in header.find_elements(By.TAG_NAME, 'th')]

    def list_names(self):
        # Re-read on stale rows: filter/sort/page responses replace the table body.
        for attempt in range(self.CLICK_RETRY_COUNT):
            try:
                return [row.get('Name', '').strip() for row in self._read_data_table(LIST_TABLE)]
            except StaleElementReferenceException:
                if attempt == self.CLICK_RETRY_COUNT - 1:
                    raise

    def filter_by_name(self, text):
        def filtered(driver):
            name_filter = driver.find_element(By.ID, NAME_FILTER)
            # Re-apply if a list refresh re-rendered the header and dropped the value.
            if (name_filter.get_attribute('value') or '') != text:
                self._fire_value(name_filter, text)
                return False
            return self._names_match_filter(text)

        self._wait_for_ui_idle()
        self._wait_until(lambda driver: self._ignore_stale(filtered, driver), timeout=self.AJAX_IDLE_TIMEOUT)
        return self.list_names()

    @staticmethod
    def _ignore_stale(predicate, driver):
        try:
            return predicate(driver)
        except StaleElementReferenceException:
            return False

    def _names_match_filter(self, text):
        self._wait_for_ajax_idle()
        try:
            names = self.list_names()
        except StaleElementReferenceException:
            return False
        return all(text.lower() in name.lower() for name in names)

    def sort_by_name(self):
        before = self.list_names()
        self._wait_for_id_and_js_click(NAME_COLUMN)
        self._wait_until(lambda driver: self._list_changed(before))
        return self.list_names()

    def go_to_page(self, page_number):
        before = self.list_names()
        # PF15+ renders paginator pages as <button>, PF11 as <a>.
        page_xpath = ('//*[@id="%s_paginator_top"]//*[contains(@class, "ui-paginator-page") and normalize-space()="%d"]'
                      % (LIST_TABLE, page_number))
        self._wait_for_xpath_and_js_click(page_xpath)
        self._wait_until(lambda driver: self._list_changed(before))
        return self.list_names()

    def active_page(self):
        return self._find_by_xpath('//*[@id="%s_paginator_top"]//*[contains(@class, "ui-paginator-page") and contains(@class, "ui-state-active")]'
                                   % LIST_TABLE).text.strip()

    def _list_changed(self, before):
        self._wait_for_ajax_idle()
        try:
            return self.list_names() != before
        except StaleElementReferenceException:
            return False

    def open_document_from_list(self, name):
        link_xpath = '//*[@id="%s_data"]//a[normalize-space()="%s"]' % (LIST_TABLE, name)
        self._click_using_javascript(self._wait_for_xpath(link_xpath))
        self._wait_for_view_page()

    # --- Document create / edit / delete ---------------------------------

    def create_document(self, name, list_path=SANDBOX_LIST, template_name=None):
        """Create a log document through the list Add button; returns its id."""
        self.open_create_page(list_path)

        if template_name is not None:
            # Template first: selecting it re-applies template values to the new document.
            self._select_one_menu('%s:templateTitleOutputText' % CREATE_FORM, template_name)

        self.set_create_page_name(name)
        self._wait_for_id_and_js_click('%s:logbookCreateSaveButton' % CREATE_FORM)
        return self._wait_for_view_page()

    def open_create_page(self, list_path=SANDBOX_LIST):
        self.open_list(list_path)
        self._wait_for_id_and_js_click(LIST_ADD_BUTTON)
        self._wait_for_url_contains('%s/create' % LOGBOOK_VIEWS)
        self._wait_for_ui_idle()

    def set_create_page_name(self, name):
        self._set_ajax_input_value('%s:nameInputText' % CREATE_FORM, name)

    def create_page_system_menu_id(self):
        """Client id of the System (item type) p:selectCheckboxMenu on the create page."""
        return self._wait_for_css_selector(
            '#%s div.ui-selectcheckboxmenu[id$="itemTypeSelectCB"]' % CREATE_FORM).get_attribute('id')

    def open_document_details(self):
        """Edit/Delete and the Elements panel live in the document info overlay."""
        overlay_button = '%s:logbookViewEditButton' % VIEW_FORM
        if not self._find_by_id(overlay_button).is_displayed():
            self._wait_for_id_and_js_click('%s:showDetailsButton' % VIEW_FORM)
            self._wait_for_visible_id(overlay_button)

    def edit_current_document(self, new_name=None, new_description=None):
        self.open_document_details()
        self._wait_for_id_and_js_click('%s:logbookViewEditButton' % VIEW_FORM)
        self._wait_for_url_contains('%s/edit' % LOGBOOK_VIEWS)
        if new_name is not None:
            self._set_ajax_input_value('%s:nameInputText' % EDIT_FORM, new_name)
        if new_description is not None:
            self._replace_text_in_id('%s:descriptionITA' % EDIT_FORM, new_description)
        self._wait_for_id_and_js_click('%s:logbookEditSaveButton' % EDIT_FORM)
        return self._wait_for_view_page()

    def delete_current_document(self):
        self.open_document_details()
        self._wait_for_id_and_js_click('%s:logbookViewDeleteButton' % VIEW_FORM)
        self._wait_for_visible_id('%s:logbookDestroyDialog' % VIEW_FORM)
        self._wait_for_id_and_js_click('%s:logbookDestroyDialogYesConfirmButton' % VIEW_FORM)
        # Redirects to list, which may redirect again to a custom list (e.g. opsList).
        self._wait_until(lambda driver: '%s/view' % LOGBOOK_VIEWS not in driver.current_url)
        self._wait_for_ui_idle()

    def delete_document(self, document_id):
        self.open_document(document_id)
        self.delete_current_document()

    def create_ops_shift(self):
        """Create Shift on the operations list; returns (document id, generated shift name)."""
        self.open_list(OPS_LIST)
        self._wait_for_xpath_and_js_click(button_with_text_xpath('Create Shift'))
        dialog_id = '%s:operationsCreateDialog' % LIST_FORM
        self._wait_for_visible_id(dialog_id)
        shift_name_id = '%s:shiftNameOutputText' % LIST_FORM
        self._wait_until(lambda driver: driver.find_element(By.ID, shift_name_id).text.strip() != '')
        shift_name = self._find_by_id(shift_name_id).text.strip()
        self._wait_for_xpath_and_js_click(button_with_text_xpath('Create', '//*[@id="%s"]' % dialog_id))
        return self._wait_for_view_page(), shift_name

    def add_section_to_current_document(self, section_name):
        # Sections are added from the Elements panel inside the document info overlay.
        self.open_document_details()
        elements_panel = '//*[@id="%s:logbookViewElementsPanel"]' % VIEW_FORM
        self._wait_for_xpath_and_js_click(button_with_text_xpath('Add', elements_panel))
        dialog_id = '%s:createLogbookSectionDialog' % VIEW_FORM
        self._wait_for_visible_id(dialog_id)
        self._set_ajax_input_value('%s:nameInputTextcreateSectionDialog' % VIEW_FORM, section_name)
        self._wait_for_xpath_and_js_click(button_with_text_xpath('Save', '//*[@id="%s"]' % dialog_id))
        self._wait_until(lambda driver: section_name in self.document_headings())

    # --- Document view ----------------------------------------------------

    def open_document(self, document_id):
        self._navigate_to_url('%s/view?id=%d' % (LOGBOOK_VIEWS, document_id))
        self._wait_for_id(VIEW_FORM)
        self._wait_for_entries_rendered()

    def _wait_for_view_page(self):
        self._wait_for_url_contains('%s/view' % LOGBOOK_VIEWS)
        self._wait_for_ui_idle()
        self._wait_for_entries_rendered()
        return self.current_document_id()

    def _wait_for_entries_rendered(self):
        # renderLogs() (autoRun remote command) moves the hidden HTML into each .logEntry.
        self._wait_until(lambda driver: driver.execute_script(
            "return Array.from(document.querySelectorAll('.logEntry'))"
            ".every(e => !e.firstElementChild || e.firstElementChild.style.display !== 'none');"))

    def current_document_id(self):
        match = re.search(r'[?&]id=(\d+)', self.driver.current_url)
        return int(match.group(1)) if match else None

    def document_headings(self):
        return [e.text.strip() for e in self.driver.find_elements(
            By.XPATH, '//form[@id="%s"]//h1 | //form[@id="%s"]//h2' % (VIEW_FORM, VIEW_FORM))]

    def entry_ids(self):
        ids = self.driver.execute_script(
            "return Array.from(document.querySelectorAll('div[id^=\"log-\"]')).map(e => e.id);")
        return [int(i.split('-', 1)[1]) for i in ids if re.match(r'^log-\d+$', i)]

    def entry_content(self, log_id):
        return self._wait_for_xpath(entry_xpath(log_id) + '/div[contains(@class, "logEntry")]')

    def entry_text(self, log_id):
        return self.entry_content(log_id).text

    def reply_ids(self, log_id):
        replies = self.driver.find_elements(By.XPATH, entry_xpath(log_id) + '//div[starts-with(@id, "log-")]')
        return [int(e.get_attribute('id').split('-', 1)[1]) for e in replies]

    # --- Entries ----------------------------------------------------------

    def open_add_entry_dialog(self):
        # The button renders above or below the entries depending on sort order; take the visible one.
        button = self._first_displayed(button_with_text_xpath('Add Log Entry'))
        self._click_using_javascript(button)
        return self._wait_for_entry_dialog()

    def _wait_for_entry_dialog(self):
        self._wait_for_visible_id(ENTRY_DIALOG)
        self._wait_for_ui_idle()
        return self._wait_for_visible_id(ENTRY_TEXTAREA)

    def set_entry_text(self, text):
        # onblur posts the text and re-renders the textarea; clear()/send_keys would blur mid-way and lose input.
        self._set_ajax_input_value(ENTRY_TEXTAREA, text, event='blur')

    def entry_dialog_text(self):
        return self._wait_for_visible_id(ENTRY_TEXTAREA).get_attribute('value')

    def add_entry_to_section(self, section_name, text):
        """Add an entry with the Add Log Entry button that belongs to a section heading."""
        button_xpath = ('//form[@id="%s"]//h2[normalize-space()="%s"]/following::button[.//span[normalize-space()="Add Log Entry"]][1]'
                        % (VIEW_FORM, section_name))
        self._wait_for_xpath_and_js_click(button_xpath)
        self._wait_for_entry_dialog()
        self.set_entry_text(text)
        return self.save_entry_dialog()

    def section_entry_ids(self, section_name):
        section_xpath = ('//form[@id="%s"]//h2[normalize-space()="%s"]/following-sibling::div[contains(@class, "logbookSection")][1]'
                         % (VIEW_FORM, section_name))
        entries = self.driver.find_elements(By.XPATH, section_xpath + '//div[starts-with(@id, "log-")]')
        return [int(e.get_attribute('id').split('-', 1)[1]) for e in entries]

    def can_add_entries(self):
        return bool(self.driver.find_elements(By.XPATH, button_with_text_xpath('Add Log Entry')))

    def can_edit_entries(self):
        return bool(self.driver.find_elements(By.CSS_SELECTOR, 'a.logEditButton'))

    def document_actions_rendered(self):
        """Edit/Delete are only rendered when the user may change the document."""
        return [name for name in ('Edit', 'Delete')
                if self.driver.find_elements(By.ID, '%s:logbookView%sButton' % (VIEW_FORM, name))]

    def save_entry_dialog(self, expect_new_entry=True):
        before = set(self.entry_ids())
        self._wait_for_id_and_js_click(ENTRY_SAVE_BUTTON)
        self._wait_for_view_page()
        if not expect_new_entry:
            return None
        self._wait_until(lambda driver: set(self.entry_ids()) - before)
        new_ids = set(self.entry_ids()) - before
        return max(new_ids)

    def add_entry(self, text):
        self.open_add_entry_dialog()
        self.set_entry_text(text)
        return self.save_entry_dialog()

    def edit_entry(self, log_id, new_text):
        edit_link = self._wait_for_xpath(entry_footer_xpath(log_id) + '/a[contains(@class, "logEditButton")]')
        self._click_using_javascript(edit_link)
        self._wait_for_entry_dialog()
        self.set_entry_text(new_text)
        self.save_entry_dialog(expect_new_entry=False)

    def reply_to_entry(self, log_id, text):
        reply_link = self._wait_for_xpath(entry_footer_xpath(log_id) + '/a[contains(@class, "fa-mail-reply")]')
        self._click_using_javascript(reply_link)
        self._wait_for_entry_dialog()
        self.set_entry_text(text)
        return self.save_entry_dialog()

    def reaction_link(self, log_id):
        return self._wait_for_xpath(entry_footer_xpath(log_id) + '/a[contains(@id, "logReactionCommandLink")]')

    def toggle_first_reaction(self, log_id):
        self._click_using_javascript(self.reaction_link(log_id))
        # Dynamic overlay: its content loads by ajax when shown.
        reaction_xpath = '//div[contains(@class, "ui-overlaypanel")]//div[contains(@class, "reactionButton")]'
        self._wait_until(lambda driver: self._first_displayed(reaction_xpath, wait=False) is not None)
        self._click_using_javascript(self._first_displayed(reaction_xpath))
        self._wait_for_ui_idle()

    def delete_entry(self, log_id):
        destroy_link = self._wait_for_xpath(entry_footer_xpath(log_id) + '/a[contains(@id, "LogDestroyButton")]')
        self._click_using_javascript(destroy_link)
        confirm_xpath = entry_footer_xpath(log_id) + '//button[contains(@id, "confirmYesDestroyLogEntryButton")]'
        self._click_using_javascript(self._wait_for_visible_xpath(confirm_xpath))
        self._wait_until(lambda driver: log_id not in self.entry_ids())
        self._wait_for_ui_idle()

    def open_markdown_help(self):
        self._click_using_javascript(self._wait_for_visible_xpath(
            '//*[@id="%s"]//a[normalize-space()="Markdown Help"]' % ENTRY_DIALOG))
        return self._wait_for_visible_id('%s:markdownExampleDialog' % VIEW_FORM)

    def close_markdown_help(self):
        dialog_id = '%s:markdownExampleDialog' % VIEW_FORM
        self._wait_for_xpath_and_js_click(button_with_text_xpath('Close', '//*[@id="%s"]' % dialog_id))
        self._wait_for_invisible_by_id(dialog_id)

    def show_markdown_preview(self):
        self._click_using_javascript(self._wait_for_visible_xpath(
            '//*[@id="%s:logEntryEditTabView"]//a[normalize-space()="Preview"]' % VIEW_FORM))
        self._wait_for_ui_idle()
        return self._wait_for_visible_id(ENTRY_PREVIEW)

    def upload_entry_attachment(self, sample_file_name):
        container = '//*[@id="%s"]' % ENTRY_ATTACHMENTS
        self._send_file_to_upload(container, sample_file_name)
        self._click_upload_button(container)
        # The listener appends a markdown reference to the entry text and re-renders the dialog.
        self._wait_until(lambda driver: sample_file_name in (
            driver.find_element(By.ID, ENTRY_TEXTAREA).get_attribute('value') or ''))
        self._wait_for_ui_idle()

    # --- PDF export -------------------------------------------------------

    def download_document_pdf(self):
        self._wait_for_id_and_js_click('%s:downloadDocumentPdf' % VIEW_FORM)

    def download_entry_pdf(self, log_id):
        self._click_using_javascript(self._wait_for_xpath(
            entry_footer_xpath(log_id) + '/a[contains(@id, "LogPdfDownload")]'))


def sample_file_contents(sample_file_name):
    with open(data_file_path(sample_file_name), 'rb') as sample_file:
        return sample_file.read()
