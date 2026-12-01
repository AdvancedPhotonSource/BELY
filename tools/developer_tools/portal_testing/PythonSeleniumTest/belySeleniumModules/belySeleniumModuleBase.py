#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

Generic page helpers shared by all BELY Selenium modules (ported from CDB cdbSeleniumModuleBase).
"""
import os
import time

from selenium import webdriver
from selenium.common.exceptions import ElementClickInterceptedException, ElementNotInteractableException, \
    NoSuchElementException, StaleElementReferenceException
from selenium.webdriver import ActionChains
from selenium.webdriver.common.by import By
from selenium.webdriver.support import expected_conditions as EC

from belySeleniumModules.belySeleniumModuleDecorators import add_stale_protection
from belySeleniumModules.config import PORTAL_URL
# Timeouts include page diagnostics (URL, messages, console errors) and save a screenshot.
from belySeleniumModules.diagnosticWait import DiagnosticWebDriverWait as WebDriverWait

GROWL_MESSAGE_CONTAINER = '//*[@id="messages_container"]/div/div'
GROWL_MESSAGE_CONTAINER_2 = '//*[@id="messages_container"]/div[2]/div'
GROWL_MESSAGE_CLOSE_BUTTON = GROWL_MESSAGE_CONTAINER + '/div[1]'
GROWL_MESSAGE_XPATH = "//*[contains(@class, 'ui-growl-message')]"
GROWL_ITEM_XPATH = '//*[@id="messages_container"]//*[contains(@class, "ui-growl-item-container")]'
# Portal growls use life="7000"; if closing fails they still expire within this.
GROWL_LIFE_TIMEOUT = 10

# th holds the resizer (&nbsp;) and filter widgets, so titles come from .ui-column-title.
READ_DATA_TABLE_SCRIPT = """
const head = document.getElementById(arguments[0] + '_head');
const data = document.getElementById(arguments[0] + '_data');
if (!head || !data || !head.rows.length) { return null; }
const titles = Array.from(head.rows[0].cells).map(th => {
    const title = th.querySelector('.ui-column-title');
    return (title ? title.innerText : th.innerText).trim();
});
return Array.from(data.rows)
    .filter(tr => !tr.classList.contains('ui-datatable-empty-message'))
    .map(tr => {
        const row = {};
        Array.from(tr.cells).forEach((td, i) => { if (i < titles.length) { row[titles[i]] = td.innerText.trim(); } });
        return row;
    });
"""

DATA_DIR = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'data')


def data_file_path(file_name):
    return os.path.join(DATA_DIR, file_name)


class BelySeleniumModuleBase:

    WAIT_FOR_ELEMENT_TIMEOUT = 10
    VISIBLE_ID_TIMEOUT = 10
    # Ceiling, not a fixed wait: inputs with ajax listeners send one request per keystroke, slow under parallel load.
    AJAX_IDLE_TIMEOUT = 30
    CLICK_RETRY_COUNT = 5
    CLICK_RETRY_DELAY = 0.1
    LOADING_DIALOG_ID = 'loadingDialog'

    def __init__(self, driver):
        self.driver = driver

        assert isinstance(self.driver, webdriver.Chrome)

    # --- Navigation -------------------------------------------------------

    def _navigate_to_url(self, portal_relative_path):
        """Open a view by path relative to the portal root, e.g. 'views/search/search.xhtml'."""
        self.driver.get('%s/%s' % (PORTAL_URL, portal_relative_path.lstrip('/')))
        self._wait_for_ui_idle()

    def _navigate_to_dropdown(self, dropdownId, buttonId, urlPartContains):
        dropdownElement = self._find_by_id(dropdownId)
        action = ActionChains(self.driver)
        action.move_to_element(dropdownElement)
        action.perform()

        time.sleep(0.5)
        self._wait_for_id_and_click(buttonId)

        self._wait_for_url_contains(urlPartContains)

    # --- Growl messages ---------------------------------------------------

    def _clear_notifications(self):
        growl_container = 0
        while growl_container is not None:
            time.sleep(0.5)
            try:
                growl_container = self._find_by_xpath(GROWL_MESSAGE_CONTAINER)
            except NoSuchElementException:
                growl_container = None
            try:
                next_growl = self._find_by_xpath(GROWL_MESSAGE_CONTAINER_2)
            except NoSuchElementException:
                next_growl = None

            if growl_container is not None:
                growl_close = self._find_by_xpath(GROWL_MESSAGE_CLOSE_BUTTON)
                action = ActionChains(self.driver)
                action.move_to_element(growl_container)
                action.perform()
                time.sleep(.1)
                try:
                    growl_close.click()
                except ElementNotInteractableException:
                    self._click_using_javascript(growl_close)
                time.sleep(0.5)

                growl_container = next_growl

        # Growls overlap the right end of the menubar (Logout); a fading one can swallow the next click.
        self._wait_until(lambda driver: not any(
            element.is_displayed() for element in driver.find_elements(By.XPATH, GROWL_ITEM_XPATH)),
            timeout=GROWL_LIFE_TIMEOUT)

    def _wait_for_growl_containing(self, text):
        return self._wait_for_visible_xpath("%s[contains(., '%s')]" % (GROWL_MESSAGE_XPATH, text))

    # --- Clicks and typing ------------------------------------------------

    def _click_using_javascript(self, element):
        self.driver.execute_script('arguments[0].click()', element)

    def _click_on_xpath(self, xpath):
        self._wait_for_ui_idle()
        element = self._find_by_xpath(xpath)
        element.click()

    def _click_on_id(self, id):
        self._wait_for_ui_idle()
        element = self._find_by_id(id)
        element.click()

    def _type_in_id(self, id, text):
        input = self._find_by_id(id)
        input.send_keys(text)

    def _replace_text_in_id(self, id, text):
        # send_keys input is sometimes lost on these pages after login (like native clicks), so set the value in JS.
        self._set_ajax_input_value(id, text, event='change')
        return self._find_by_id(id)

    def _set_ajax_input_value(self, id, text, event='keyup'):
        """Fill an input whose keyup/blur handler re-renders it; send_keys/clear would type into a replaced element."""
        for attempt in range(self.CLICK_RETRY_COUNT):
            self._wait_for_ui_idle()
            element = self._wait_for_visible_id(id)
            self._fire_value(element, text, event)
            self._wait_for_ui_idle()
            try:
                if self._find_by_id(id).get_attribute('value') == text:
                    return
            except StaleElementReferenceException:
                pass
        raise AssertionError('Input %s did not keep value %r' % (id, text))

    def _fire_value(self, element, text, event='keyup'):
        # For blur on a focused field, blur it for real: PF restores focus to re-rendered inputs, and a
        # synthetic blur would leave focus there, so every update would blur and post again (endless queue).
        self.driver.execute_script(
            "const el = arguments[0], type = arguments[2];"
            "el.value = arguments[1];"
            "el.dispatchEvent(new Event('input', {bubbles: true}));"
            "if (type === 'blur' && document.activeElement === el) { el.blur(); return; }"
            "el.dispatchEvent(type.startsWith('key') ? new KeyboardEvent(type, {bubbles: true}) : new Event(type, {bubbles: true}));",
            element, text, event)

    def _find_by_id(self, id):
        return self.driver.find_element(by=By.ID, value=id)

    def _find_by_xpath(self, xpath):
        return self.driver.find_element(by=By.XPATH, value=xpath)

    def _wait_for_id_and_click(self, id):
        self._wait_for_and_click(By.ID, id)

    def _wait_for_xpath_and_click(self, xpath):
        self._wait_for_and_click(By.XPATH, xpath)

    def _wait_for_id_and_js_click(self, id):
        self._wait_for_and_js_click(By.ID, id)

    def _wait_for_xpath_and_js_click(self, xpath):
        self._wait_for_and_js_click(By.XPATH, xpath)

    def _wait_for_and_js_click(self, by, identifier):
        # After login, native clicks on PrimeFaces command buttons are sometimes lost without an error; JS runs the same onclick.
        self._wait_for_ui_idle()
        self._click_using_javascript(self._wait_for_clickable(by, identifier))

    def _wait_for_and_click(self, by, identifier):
        for attempt in range(self.CLICK_RETRY_COUNT):
            try:
                self._wait_for_ui_idle()
                element = self._wait_for_clickable(by, identifier)
                element.click()
                return
            except (ElementClickInterceptedException, StaleElementReferenceException):
                if attempt < self.CLICK_RETRY_COUNT - 1:
                    time.sleep(self.CLICK_RETRY_DELAY)
                    continue
                raise

    # --- Waits ------------------------------------------------------------

    def _wait_for_visible_id(self, id):
        return self._wait_for_visible(By.ID, id)

    def _wait_for_invisible_loading_dialog(self, timeout=VISIBLE_ID_TIMEOUT):
        self._wait_for_invisible_by_id(self.LOADING_DIALOG_ID, timeout)

    def _wait_for_ui_idle(self):
        # PF16's modal loadingDialog root covers the viewport, so clicks during a request are intercepted.
        self._wait_for_page_load()
        self._wait_for_ajax_idle()
        self._wait_for_invisible_loading_dialog()

    def _wait_for_visible_xpath(self, xpath):
        return self._wait_for_visible(By.XPATH, xpath)

    def _wait_for_visible(self, by, identifier):
        return WebDriverWait(self.driver, BelySeleniumModuleBase.WAIT_FOR_ELEMENT_TIMEOUT).until(
            EC.visibility_of_element_located((by, identifier)))

    def _wait_for_invisible_by_id(self, identifier, timeout=VISIBLE_ID_TIMEOUT):
        return self._wait_for_invisible(By.ID, identifier, timeout)

    def _wait_for_invisible_by_xpath(self, xpath, timeout=VISIBLE_ID_TIMEOUT):
        return self._wait_for_invisible(By.XPATH, xpath, timeout)

    def _wait_for_invisible(self, by, identifier, timeout=VISIBLE_ID_TIMEOUT):
        return WebDriverWait(self.driver, timeout).until(
            EC.invisibility_of_element((by, identifier)))

    def _wait_for_clickable_id(self, id):
        return self._wait_for_clickable(By.ID, id)

    def _wait_for_clickable_xpath(self, xpath):
        return self._wait_for_clickable(By.XPATH, xpath)

    def _wait_for_clickable(self, by, identifier):
        return WebDriverWait(self.driver, BelySeleniumModuleBase.WAIT_FOR_ELEMENT_TIMEOUT).until(
            EC.element_to_be_clickable((by, identifier)))

    def _wait_for_id(self, id):
        return self._wait_for(By.ID, id)

    def _wait_for_css_selector(self, selector):
        return self._wait_for(By.CSS_SELECTOR, selector)

    def _wait_for_xpath(self, xpath):
        return self._wait_for(By.XPATH, xpath)

    def _wait_for(self, by, identifier):
        return WebDriverWait(self.driver, BelySeleniumModuleBase.WAIT_FOR_ELEMENT_TIMEOUT).until(
            EC.presence_of_element_located((by, identifier)))

    def _wait_for_url_contains(self, urlSubstring):
        WebDriverWait(self.driver, BelySeleniumModuleBase.WAIT_FOR_ELEMENT_TIMEOUT).until(
            EC.url_contains(urlSubstring))

    def _wait_for_text_in_id(self, id, text):
        WebDriverWait(self.driver, BelySeleniumModuleBase.WAIT_FOR_ELEMENT_TIMEOUT).until(
            EC.text_to_be_present_in_element((By.ID, id), text))

    def _wait_until(self, predicate, timeout=WAIT_FOR_ELEMENT_TIMEOUT):
        return WebDriverWait(self.driver, timeout).until(predicate)

    def _wait_until_enabled_by_xpath(self, xpath):
        # Raise (with diagnostics) on timeout; returning None surfaced later as an opaque null.click().
        # No visibility check: submenu items stay hidden and are clicked via JavaScript.
        def xpath_enabled(driver):
            try:
                for element in driver.find_elements(By.XPATH, xpath):
                    if 'ui-state-disabled' not in (element.get_attribute('class') or ''):
                        return element
            except StaleElementReferenceException:
                pass
            return False

        return WebDriverWait(self.driver, BelySeleniumModuleBase.WAIT_FOR_ELEMENT_TIMEOUT).until(xpath_enabled)

    def _wait_for_page_load(self):
        # After a redirect (e.g. login) clicks before onload race autoRun remote commands and get lost.
        WebDriverWait(self.driver, BelySeleniumModuleBase.AJAX_IDLE_TIMEOUT).until(
            lambda driver: driver.execute_script('return document.readyState') == 'complete')

    def _wait_for_ajax_idle(self):
        # Clicking while an update is in flight acts on DOM that the response is about to replace.
        def primefaces_ajax_queue_empty(driver):
            return driver.execute_script(
                'return !window.PrimeFaces || !PrimeFaces.ajax || PrimeFaces.ajax.Queue.isEmpty();')

        WebDriverWait(self.driver, BelySeleniumModuleBase.AJAX_IDLE_TIMEOUT).until(primefaces_ajax_queue_empty)

    @add_stale_protection
    def _wait_for_clickable_id_with_stale_protection(self, id):
        self._wait_for_visible_id(id)

    @add_stale_protection
    def _click_on_id_with_stale_protection(self, identifier):
        self._click_on_id(identifier)

    @add_stale_protection
    def _click_on_x_path_with_stale_protection(self, xpath):
        self._click_on_xpath(xpath)

    @add_stale_protection
    def _get_attribute_in_xpath_with_stale_protection(self, attribute, xpath):
        element = self._find_by_xpath(xpath)
        return element.get_attribute(attribute)

    # --- Data tables ------------------------------------------------------

    def _read_data_table(self, table_client_id):
        """Rows of a p:dataTable as dicts keyed by header text."""
        # Re-read when an ajax update or p:poll (e.g. the sessions page) replaces the table mid-read.
        for attempt in range(self.CLICK_RETRY_COUNT):
            try:
                return self._read_data_table_once(table_client_id)
            except StaleElementReferenceException:
                if attempt == self.CLICK_RETRY_COUNT - 1:
                    raise
                time.sleep(self.CLICK_RETRY_DELAY)
                self._wait_for_ajax_idle()

    def _read_data_table_once(self, table_client_id):
        self._wait_for_xpath('//*[@id="%s_head"]/tr' % table_client_id)
        # One script call: a consistent snapshot even with p:poll, and far faster than per-cell WebDriver calls.
        rows = self.driver.execute_script(READ_DATA_TABLE_SCRIPT, table_client_id)
        if rows is None:
            raise StaleElementReferenceException('Data table %s was replaced while reading' % table_client_id)
        return rows

    @staticmethod
    def _column_title(header_cell):
        # th also holds the resizer (&nbsp;) and filter widgets (select options), so read the title span.
        titles = header_cell.find_elements(By.CSS_SELECTOR, '.ui-column-title')
        return (titles[0] if titles else header_cell).text.strip()

    def _data_table_row_count(self, table_client_id):
        return len(self._read_data_table(table_client_id))

    def _export_list_to_xls(self, test, export_button_id, file_name):
        """List toolbar xls export (p:dataExporter); broke in CDB once on a POI mismatch."""
        self._wait_for_id_and_js_click(export_button_id)
        test.verify_file_downloaded(file_name)

    # --- Panels, dialogs, uploads ----------------------------------------

    def _expand_panel(self, panel_client_id):
        panel = self._wait_for_id(panel_client_id)
        content = panel.find_element(by=By.CSS_SELECTOR, value='.ui-panel-content')
        if not content.is_displayed():
            self._click_on_id('%s_toggler' % panel_client_id)
            self._wait_until(lambda driver: content.is_displayed())

    def _visible_dialog_xpath(self, id_part):
        return '//*[contains(@id, "%s") and contains(@class, "ui-dialog")]' % id_part

    def _send_file_to_upload(self, container_xpath, sample_file_name):
        upload_input = self._wait_for_xpath(container_xpath + '//input[@type="file"]')
        upload_input.send_keys(data_file_path(sample_file_name))

    def _click_upload_button(self, container_xpath):
        # Class-based: PF16 changed the button bar position inside the fileUpload.
        self._click_using_javascript(self._wait_for_visible_xpath(
            container_xpath + '//button[contains(@class, "ui-fileupload-upload")]'))

    # --- Misc -------------------------------------------------------------

    def _first_displayed(self, xpath, wait=True):
        def find(driver):
            for element in driver.find_elements(By.XPATH, xpath):
                try:
                    if element.is_displayed():
                        return element
                except StaleElementReferenceException:
                    continue
            return None

        if not wait:
            return find(self.driver)
        return self._wait_until(lambda driver: find(driver) or False)

    def _select_one_menu(self, menu_id, label):
        # The menu opens from its label (or trigger), not from the container.
        self._wait_for_id_and_js_click(menu_id + '_label')
        item_xpath = '//*[@id="%s_panel"]//li[@data-label="%s"]' % (menu_id, label)
        self._wait_for_xpath_and_js_click(item_xpath)
        self._wait_for_ui_idle()

    def fetch_status(self, url):
        """HTTP status of a portal URL fetched with the browser session (attachments, downloads)."""
        return self.driver.execute_async_script(
            "const done = arguments[arguments.length - 1];"
            "fetch(arguments[0], {credentials: 'same-origin'}).then(r => done(r.status)).catch(e => done(String(e)));",
            url)
