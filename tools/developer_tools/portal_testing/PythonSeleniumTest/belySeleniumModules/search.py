#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

Search page (views/search/search) and the menubar quick search.
"""
from urllib.parse import quote

from selenium.webdriver.common.by import By
from selenium.webdriver.support import expected_conditions as EC

from belySeleniumModules.belySeleniumModuleBase import BelySeleniumModuleBase

SEARCH_VIEW = 'views/search/search'
SEARCH_FORM = 'searchForm'
SEARCH_INPUT = SEARCH_FORM + ':searchString'
SEARCH_BUTTON = SEARCH_FORM + ':searchButton'
ADVANCED_TOGGLE = SEARCH_FORM + ':advancedToggle'
DOCUMENT_RESULTS_TABLE = SEARCH_FORM + ':logbookSearchDataTable'
ENTRY_RESULTS_TABLE = SEARCH_FORM + ':LogsSearchDataTable'
SYSTEM_MENU = SEARCH_FORM + ':systemSelection'
MENUBAR_SEARCH_INPUT = 'menuBarSearchInput'
MENUBAR_SEARCH_COMMAND = 'menuBarSearchInputCommand'
RESULTS_HEADING_XPATH = '//form[@id="%s"]//h2[normalize-space()="Search Results"]' % SEARCH_FORM


class Search(BelySeleniumModuleBase):

    SEARCH_TIMEOUT = 30

    def search_by_url(self, text):
        # searchString in the URL starts the search on load (prepareSearch -> performSearch -> completeSearch).
        self._navigate_to_url('%s?searchString=%s' % (SEARCH_VIEW, quote(text)))
        self._wait_for_results()

    def search_from_form(self, text):
        self._set_ajax_input_value(SEARCH_INPUT, text, event='change')
        previous_results = self.driver.find_elements(By.XPATH, RESULTS_HEADING_XPATH)
        self._wait_for_id_and_js_click(SEARCH_BUTTON)
        if previous_results:
            # Earlier results stay until the form re-renders; don't read them as the new ones.
            self._wait_until(EC.staleness_of(previous_results[0]), timeout=self.SEARCH_TIMEOUT)
        self._wait_for_results()

    def quick_search(self, text):
        self._set_ajax_input_value(MENUBAR_SEARCH_INPUT, text, event='change')
        # Hidden command button that the menubar default command (Enter) triggers.
        self._click_using_javascript(self._wait_for_id(MENUBAR_SEARCH_COMMAND))
        self._wait_for_url_contains(SEARCH_VIEW)
        self._wait_for_results()

    def _wait_for_results(self):
        # Chained remote commands; results render only once the loading heading is replaced.
        self._wait_until(lambda driver: driver.find_elements(By.XPATH, RESULTS_HEADING_XPATH),
                         timeout=self.SEARCH_TIMEOUT)
        self._wait_for_ui_idle()

    def document_result_names(self):
        return self._result_names(DOCUMENT_RESULTS_TABLE)

    def entry_result_names(self):
        return self._result_names(ENTRY_RESULTS_TABLE)

    def _result_names(self, table_id):
        if not self.driver.find_elements(By.ID, table_id):
            return []
        return [row.get('Name', '').strip() for row in self._read_data_table(table_id)]

    def result_panel_titles(self):
        return [e.text.strip() for e in self.driver.find_elements(
            By.XPATH, '//form[@id="%s"]//span[contains(@class, "ui-panel-title")]' % SEARCH_FORM)]

    def toggle_advanced(self):
        self._wait_for_xpath_and_js_click('//*[@id="%s"]//div[contains(@class, "ui-chkbox-box")]' % ADVANCED_TOGGLE)
        self._wait_for_ui_idle()

    def open_advanced(self, text='zzz-selenium-no-match*'):
        """Search page with the advanced filters (logbook, system, user, dates) shown."""
        self.search_by_url(text)
        if not self.advanced_filters_displayed():
            self.toggle_advanced()
        self._wait_for_visible_id(SYSTEM_MENU)

    def advanced_filters_displayed(self):
        return bool(self.driver.find_elements(By.ID, SEARCH_FORM + ':logbookSelection'))
