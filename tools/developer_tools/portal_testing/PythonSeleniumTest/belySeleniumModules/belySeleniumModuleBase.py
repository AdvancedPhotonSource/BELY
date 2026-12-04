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
    NoSuchElementException, StaleElementReferenceException, TimeoutException, WebDriverException
from selenium.webdriver import ActionChains
from selenium.webdriver.common.by import By
from selenium.webdriver.support import expected_conditions as EC
from selenium.webdriver.support.ui import WebDriverWait as PlainWebDriverWait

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

# p:selectCheckboxMenu keeps its state in hidden checkboxes; panel items are index-aligned with them.
CHECKBOX_MENU_STATE_SCRIPT = """
const root = document.getElementById(arguments[0]);
if (!root) { return null; }
return Array.from(root.querySelectorAll(':scope > div.ui-helper-hidden > input[type=checkbox]'))
    .map(input => ({label: (input.nextElementSibling ? input.nextElementSibling.textContent : '').trim(),
                    checked: input.checked}));
"""

# Scroll only the items wrapper: scrolling the window hides connected overlays.
CHECKBOX_MENU_SCROLL_SCRIPT = """
const item = arguments[0];
const wrapper = item.closest('.ui-selectcheckboxmenu-items-wrapper');
if (wrapper) { wrapper.scrollTop = item.offsetTop - (wrapper.clientHeight - item.offsetHeight) / 2; }
"""

CHECKBOX_MENU_DISPLAY_SCRIPT = """
const root = document.getElementById(arguments[0]);
if (!root) { return null; }
const tokens = root.querySelectorAll('.ui-selectcheckboxmenu-token-label');
if (root.querySelector('.ui-selectcheckboxmenu-multiple-container')) {
    return Array.from(tokens).map(t => t.textContent.trim());
}
const label = root.querySelector('.ui-selectcheckboxmenu-label');
return label ? [label.textContent.trim()] : [];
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

    # --- p:selectCheckboxMenu ---------------------------------------------

    def _checkbox_menu_state(self, menu_id):
        state = self.driver.execute_script(CHECKBOX_MENU_STATE_SCRIPT, menu_id)
        if state is None:
            raise NoSuchElementException('Checkbox menu %s not found' % menu_id)
        return state

    def _checkbox_menu_options(self, menu_id):
        return [option['label'] for option in self._checkbox_menu_state(menu_id)]

    def _checkbox_menu_selected(self, menu_id):
        return [option['label'] for option in self._checkbox_menu_state(menu_id) if option['checked']]

    def _checkbox_menu_display(self, menu_id):
        """Tokens in multiple mode, otherwise the label text as a one-item list."""
        return self.driver.execute_script(CHECKBOX_MENU_DISPLAY_SCRIPT, menu_id) or []

    def _checkbox_menu_panel(self, menu_id):
        return self._first_displayed('//*[@id="%s_panel"]' % menu_id, wait=False)

    def _checkbox_menu_open(self, menu_id):
        if self._checkbox_menu_panel(menu_id):
            return
        self._wait_for_ui_idle()
        trigger_xpath = '//*[@id="%s"]/*[contains(@class, "ui-selectcheckboxmenu-trigger")]' % menu_id
        trigger = self._wait_for_clickable_xpath(trigger_xpath)
        self._record_events(('mousedown', 'click'))
        attempts = []
        # A second click toggles the panel closed, so only retry once the panel is really not opening.
        for name, click in (('native click', lambda: trigger.click()),
                            ('JS click', lambda: self._click_using_javascript(trigger)),
                            ('widget show()', lambda: self.driver.execute_script(
                                "const w = PrimeFaces.getWidgetById && PrimeFaces.getWidgetById(arguments[0]);"
                                "if (w) { w.show(); }", menu_id))):
            try:
                click()
            except WebDriverException as ex:
                attempts.append('%s failed: %s' % (name, ex.msg))
                continue
            if self._wait_for_panel_shown(menu_id, 2):
                if attempts:
                    print('%s opened only by %s (%s)' % (menu_id, name, '; '.join(attempts)))
                self._wait_until(lambda driver: self._checkbox_menu_panel(menu_id))
                return
            attempts.append('%s: panel stayed hidden' % name)
        raise AssertionError('Could not open %s_panel: %s; events received: %s; aria-expanded=%s'
                             % (menu_id, '; '.join(attempts), self._recorded_events(),
                                self._find_by_id(menu_id).get_attribute('aria-expanded')))

    def _record_events(self, types):
        """Log targets of these document events (capture phase) for failure messages."""
        self.driver.execute_script(
            "window.__belyEvents = [];"
            "window.__belyListening = window.__belyListening || {};"
            "arguments[0].filter(type => !window.__belyListening[type]).forEach(type => {"
            "  window.__belyListening[type] = true;"
            "  document.addEventListener(type, e => window.__belyEvents.push("
            "    type + '@' + (e.target.id || e.target.tagName) + '.' + e.target.className), true);"
            "});", list(types))

    def _recorded_events(self):
        return self.driver.execute_script('return window.__belyEvents') or 'none'

    def _wait_for_panel_shown(self, menu_id, timeout):
        # Computed display, not is_displayed(): that stays false while the open transition fades in from opacity 0.
        script = ("const p = document.getElementById(arguments[0] + '_panel');"
                  "return !!p && getComputedStyle(p).display !== 'none';")
        try:
            PlainWebDriverWait(self.driver, timeout).until(lambda driver: driver.execute_script(script, menu_id))
            return True
        except TimeoutException:
            return False

    def _checkbox_menu_set(self, menu_id, label, checked):
        """Check or uncheck one option in the open panel; scrolls it into view first."""
        labels = self._checkbox_menu_options(menu_id)
        if label not in labels:
            raise AssertionError('Option %r not in %s: %s' % (label, menu_id, labels))
        index = labels.index(label)

        def is_set():
            return self._checkbox_menu_state(menu_id)[index]['checked'] == checked

        if is_set():
            return
        self._checkbox_menu_open(menu_id)
        items = self._checkbox_menu_panel(menu_id).find_elements(By.CSS_SELECTOR, 'li.ui-selectcheckboxmenu-item')
        item = items[index]
        self.driver.execute_script(CHECKBOX_MENU_SCROLL_SCRIPT, item)
        # The checkbox box: PF11 binds clicks only on it and the label, PF16 also on the whole row.
        self._click_like_user(item.find_element(By.CSS_SELECTOR, '.ui-chkbox-box'), is_set)
        self._wait_until(lambda driver: is_set())

    def _checkbox_menu_check_all(self, menu_id):
        """Check every option with the panel header's select-all checkbox."""
        def all_checked():
            return all(option['checked'] for option in self._checkbox_menu_state(menu_id))

        if all_checked():
            return
        self._checkbox_menu_open(menu_id)
        toggler = self._checkbox_menu_panel(menu_id).find_element(
            By.CSS_SELECTOR, '.ui-selectcheckboxmenu-header .ui-chkbox-box')
        self._click_like_user(toggler, all_checked)
        self._wait_until(lambda driver: all_checked())

    def _checkbox_menu_close_by_clicking_outside(self, menu_id, outside_xpath='//div[@class="pageTitle"]/h1'):
        """Close the panel the way a user does: mousedown outside it (PF hides on document mousedown)."""
        # Record what actually receives the mousedown, for the failure message.
        self.driver.execute_script(
            "window.__belyMousedown = [];"
            "document.addEventListener('mousedown', e => window.__belyMousedown.push("
            "  (e.target.id || e.target.tagName) + '.' + e.target.className), {capture: true, once: true});")
        outside = self._wait_for_visible_xpath(outside_xpath)
        native_error = None
        try:
            # Click near the left edge of the title text: element centers can be far right on wide blocks.
            ActionChains(self.driver).move_to_element_with_offset(
                outside, -outside.size['width'] // 2 + 5, 0).click().perform()
        except WebDriverException as ex:
            native_error = '%s: %s' % (type(ex).__name__, ex.msg)
        if self._wait_for_panel_closed(menu_id, 1):
            return
        native_targets = self.driver.execute_script('return window.__belyMousedown')
        # Native input is sometimes dropped on these pages (see _wait_for_and_js_click); send the same events from JS.
        self.driver.execute_script(
            "const el = arguments[0], r = el.getBoundingClientRect();"
            "const opts = {bubbles: true, cancelable: true, view: window, button: 0,"
            "              clientX: r.left + 5, clientY: r.top + r.height / 2};"
            "['mousedown', 'mouseup', 'click'].forEach(type => el.dispatchEvent(new MouseEvent(type, opts)));",
            outside)
        if self._wait_for_panel_closed(menu_id, 3):
            return
        raise AssertionError('Clicking outside (%s) did not close %s_panel; native click: %s, mousedown target: %s'
                             % (outside_xpath, menu_id, native_error or 'no error',
                                native_targets or 'none received'))

    def _wait_for_panel_closed(self, menu_id, timeout):
        try:
            PlainWebDriverWait(self.driver, timeout).until(lambda driver: not self._checkbox_menu_panel(menu_id))
            return True
        except TimeoutException:
            return False

    def _click_like_user(self, element, done):
        """Native click; JS click if it was swallowed (seen after login on these pages)."""
        try:
            element.click()
        except (ElementClickInterceptedException, ElementNotInteractableException):
            pass
        try:
            # Plain wait: a miss here is expected and must not save failure artifacts.
            PlainWebDriverWait(self.driver, 1).until(lambda driver: done())
        except TimeoutException:
            self._click_using_javascript(element)

    def fetch_status(self, url):
        """HTTP status of a portal URL fetched with the browser session (attachments, downloads)."""
        return self.driver.execute_async_script(
            "const done = arguments[arguments.length - 1];"
            "fetch(arguments[0], {credentials: 'same-origin'}).then(r => done(r.status)).catch(e => done(String(e)));",
            url)
