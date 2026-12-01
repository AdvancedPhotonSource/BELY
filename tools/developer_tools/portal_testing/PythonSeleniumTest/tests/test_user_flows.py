#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

Everyday work as the normal (non-admin) user: documents, entries, replies, reactions, sections,
per-entry templates, and what the user may not change. Each test creates and deletes its own document.
"""
import uuid

from selenium.webdriver.common.by import By

from belySeleniumModules.config import USER_PASSWORD, USER_USERNAME
from belySeleniumModules.logbook import Logbook
from tests.base import BelyPortalTestCase

# db/sql/test: template 2 starts every new entry with 'Per Entry Log'.
PER_ENTRY_TEMPLATE_NAME = 'Test Template Per Entry'
PER_ENTRY_TEMPLATE_TEXT = 'Per Entry Log'
# db/sql/test: sandbox document owned by logr that user may not edit.
ADMIN_ONLY_DOCUMENT_ID = 82


class UserFlowTest(BelyPortalTestCase):

    LOGIN_USERNAME = USER_USERNAME
    LOGIN_PASSWORD = USER_PASSWORD

    def setUp(self):
        super().setUp()
        self.logbook = Logbook(self.driver)
        self.document_id = None

    def tearDown(self):
        if self.document_id is not None:
            try:
                self.logbook.delete_document(self.document_id)
            except Exception as ex:
                print('Cleanup: delete log document %s manually (%s)' % (self.document_id, ex))
        super().tearDown()

    def create_document(self, label, **kwargs):
        name = 'Selenium user %s %s' % (label, uuid.uuid4().hex[:8])
        self.document_id = self.logbook.create_document(name, **kwargs)
        return name

    def delete_document(self):
        self.logbook.delete_current_document()
        self.document_id = None

    def test_document_lifecycle(self):
        name = self.create_document('doc')
        self.assertIn(name, self.logbook.document_headings())
        renamed = name + ' renamed'
        self.logbook.edit_current_document(new_name=renamed, new_description='Edited by user')
        self.assertIn(renamed, self.logbook.document_headings())
        self.delete_document()

    def test_entry_reply_and_reaction_lifecycle(self):
        self.create_document('entries')

        log_id = self.logbook.add_entry('User entry')
        self.logbook.edit_entry(log_id, 'User entry edited')
        self.assertIn('User entry edited', self.logbook.entry_text(log_id))

        reply_id = self.logbook.reply_to_entry(log_id, 'User reply')
        self.assertIn(reply_id, self.logbook.reply_ids(log_id))
        self.logbook.edit_entry(reply_id, 'User reply edited')
        self.assertIn('User reply edited', self.logbook.entry_text(reply_id))

        self.logbook.toggle_first_reaction(log_id)
        self.logbook._wait_until(lambda driver: '(1)' in self.logbook.reaction_link(log_id).text)
        # Same reaction again removes it.
        self.logbook.toggle_first_reaction(log_id)
        self.logbook._wait_until(lambda driver: '(1)' not in self.logbook.reaction_link(log_id).text)

        self.logbook.delete_entry(reply_id)
        self.assertEqual(self.logbook.reply_ids(log_id), [])
        self.logbook.delete_entry(log_id)
        self.assertEqual(self.logbook.entry_ids(), [])

        self.delete_document()

    def test_entry_in_section(self):
        self.create_document('sections')
        section_name = 'User section'
        self.logbook.add_section_to_current_document(section_name)
        log_id = self.logbook.add_entry_to_section(section_name, 'Entry in the user section')
        self.assertEqual(self.logbook.section_entry_ids(section_name), [log_id])
        self.delete_document()

    def test_per_entry_template(self):
        self.create_document('per entry', template_name=PER_ENTRY_TEMPLATE_NAME)
        self.logbook.open_add_entry_dialog()
        self.assertEqual(self.logbook.entry_dialog_text().strip(), PER_ENTRY_TEMPLATE_TEXT)
        self.logbook.set_entry_text(PER_ENTRY_TEMPLATE_TEXT + '\n\nFilled in by user')
        log_id = self.logbook.save_entry_dialog()
        self.assertIn('Filled in by user', self.logbook.entry_text(log_id))
        self.delete_document()

    def test_cannot_change_admin_document(self):
        self.logbook.open_document(ADMIN_ONLY_DOCUMENT_ID)
        self.assertFalse(self.logbook.can_add_entries(), msg='user can add entries to a logr-only document')
        self.assertFalse(self.logbook.can_edit_entries(), msg='user can edit entries of a logr-only document')
        self.assertEqual(self.logbook.document_actions_rendered(), [])

    def test_admin_pages_not_rendered(self):
        self.logbook._navigate_to_url('views/adminLog/browseSystemLogs')
        self.assertFalse(self.driver.find_elements(By.ID, 'systemLogForm'),
                         msg='System logs are shown to a non-admin user')
