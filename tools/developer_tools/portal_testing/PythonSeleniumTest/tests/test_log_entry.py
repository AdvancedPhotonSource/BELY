#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

Log entries on a fresh sandbox document: add (markdown), preview, edit, reply, react, delete.
"""
import uuid

from selenium.webdriver.common.by import By

from belySeleniumModules.logbook import Logbook
from tests.base import BelyPortalTestCase

MARKDOWN_TEXT = '\n'.join([
    '# Selenium heading',
    '',
    '- first item',
    '- second item',
    '',
    '| Column A | Column B |',
    '|---|---|',
    '| cell 1 | cell 2 |',
])


class LogEntryTest(BelyPortalTestCase):

    def setUp(self):
        super().setUp()
        self.logbook = Logbook(self.driver)
        self.document_id = self.logbook.create_document('Selenium entries %s' % uuid.uuid4().hex[:8])

    def tearDown(self):
        try:
            self.logbook.delete_document(self.document_id)
        except Exception as ex:
            print('Cleanup: delete log document %s manually (%s)' % (self.document_id, ex))
        super().tearDown()

    def test_add_markdown_entry(self):
        log_id = self.logbook.add_entry(MARKDOWN_TEXT)
        content = self.logbook.entry_content(log_id)
        self.assertEqual(content.find_element(By.TAG_NAME, 'h1').text, 'Selenium heading')
        self.assertEqual([li.text for li in content.find_elements(By.TAG_NAME, 'li')],
                         ['first item', 'second item'])
        self.assertIn('cell 2', content.find_element(By.TAG_NAME, 'table').text)

    def test_markdown_preview_and_help(self):
        self.logbook.open_add_entry_dialog()
        self.logbook.set_entry_text(MARKDOWN_TEXT)
        preview = self.logbook.show_markdown_preview()
        self.logbook._wait_until(lambda driver: preview.find_elements(By.TAG_NAME, 'h1'))
        self.assertEqual(preview.find_element(By.TAG_NAME, 'h1').text, 'Selenium heading')

        help_dialog = self.logbook.open_markdown_help()
        self.assertTrue(help_dialog.is_displayed())
        self.logbook.close_markdown_help()

    def test_edit_entry(self):
        log_id = self.logbook.add_entry('Original selenium text')
        self.logbook.edit_entry(log_id, 'Edited selenium text')
        self.assertIn('Edited selenium text', self.logbook.entry_text(log_id))
        self.assertNotIn('Original selenium text', self.logbook.entry_text(log_id))

    def test_reply_to_entry(self):
        log_id = self.logbook.add_entry('Parent selenium entry')
        reply_id = self.logbook.reply_to_entry(log_id, 'Selenium reply')
        self.assertIn(reply_id, self.logbook.reply_ids(log_id))
        self.assertIn('Selenium reply', self.logbook.entry_text(reply_id))

    def test_react_to_entry(self):
        log_id = self.logbook.add_entry('Selenium entry to react to')
        self.assertNotIn('(1)', self.logbook.reaction_link(log_id).text)
        self.logbook.toggle_first_reaction(log_id)
        self.logbook._wait_until(lambda driver: '(1)' in self.logbook.reaction_link(log_id).text)

    def test_delete_entry(self):
        kept_id = self.logbook.add_entry('Selenium entry kept')
        deleted_id = self.logbook.add_entry('Selenium entry deleted')
        self.logbook.delete_entry(deleted_id)
        self.assertEqual(self.logbook.entry_ids(), [kept_id])
