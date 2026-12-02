#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

Modal vs non-modal dialogs. PF16 regressions in CDB: dialogs filling the whole viewport and
modal masks on non-modal dialogs (CDB c67bcb84b). Read-only.
"""
from selenium.webdriver.common.by import By

from belySeleniumModules import logbook
from belySeleniumModules.logbook import ENTRY_DIALOG, LIST_FORM, Logbook
from tests.base import BelyPortalTestCase

# db/sql/test: sandbox document "Sample log document".
SAMPLE_DOCUMENT_ID = 82
MASK_XPATH = '//div[contains(@class, "ui-widget-overlay")]'


class DialogTest(BelyPortalTestCase):

    def setUp(self):
        super().setUp()
        self.logbook = Logbook(self.driver)

    def visible_masks(self):
        return [m for m in self.driver.find_elements(By.XPATH, MASK_XPATH) if m.is_displayed()]

    def assert_inside_viewport(self, element):
        # PF16: the dialog id is on a full-viewport layer; the visible dialog is its .ui-dialog-box child.
        rect = self.driver.execute_script(
            'const box = arguments[0].querySelector(":scope > .ui-dialog-box") || arguments[0];'
            'const r = box.getBoundingClientRect();'
            'return {left: r.left, top: r.top, right: r.right, bottom: r.bottom,'
            ' width: r.width, height: r.height, vw: window.innerWidth, vh: window.innerHeight};', element)
        self.assertGreater(rect['width'], 0)
        self.assertLess(rect['width'], rect['vw'], msg='Dialog spans the full viewport width: %s' % rect)
        self.assertGreaterEqual(rect['left'], 0, msg=rect)
        self.assertLessEqual(rect['right'], rect['vw'], msg=rect)

    def test_modal_dialog_has_mask(self):
        self.logbook.open_document(SAMPLE_DOCUMENT_ID)
        self.logbook.open_add_entry_dialog()
        dialog = self.logbook._wait_for_visible_id(ENTRY_DIALOG)
        self.assert_inside_viewport(dialog)
        self.assertTrue(self.visible_masks(), msg='Modal entry dialog shows no mask')
        # Close without saving re-renders the document.
        self.logbook._wait_for_xpath_and_js_click(logbook.button_with_text_xpath('Close', '//*[@id="%s"]' % ENTRY_DIALOG))
        self.logbook._wait_until(lambda driver: not self.visible_masks())

    def test_non_modal_dialog_has_no_mask(self):
        self.logbook.open_list(logbook.SANDBOX_LIST)
        self.logbook._wait_for_id_and_js_click('%s:logbookCustomizeDisplayButton' % LIST_FORM)
        dialog = self.logbook._wait_for_visible_id('%s:logbookListCustomizeDisplayDialog' % LIST_FORM)
        self.assert_inside_viewport(dialog)
        self.assertFalse(self.visible_masks(), msg='Non-modal customize dialog shows a mask')
        # The full-viewport layer must let clicks through to the page (portal.css, CDB c67bcb84b).
        self.assertEqual(self.driver.execute_script(
            'return getComputedStyle(arguments[0]).pointerEvents;', dialog), 'none',
            msg='Non-modal dialog layer blocks clicks on the page')
        self.logbook._wait_for_id_and_js_click('%s:logbookListCustomizeDisplayDialogDone2Button' % LIST_FORM)
        self.logbook._wait_for_invisible_by_id('%s:logbookListCustomizeDisplayDialog' % LIST_FORM)
