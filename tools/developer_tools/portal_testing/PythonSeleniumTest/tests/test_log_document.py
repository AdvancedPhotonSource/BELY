#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

Log document create (blank, from template, ops shift), edit, sections and delete.
Each test creates a uniquely named document and deletes it again.
"""
import uuid

from selenium.webdriver.common.by import By

from belySeleniumModules import logbook
from belySeleniumModules.logbook import Logbook
from tests.base import BelyPortalTestCase

# db/sql/test: template item 1 has 4 log entries.
COPY_TEMPLATE_NAME = 'Test Template Copy'
COPY_TEMPLATE_ENTRY_COUNT = 4
OPS_SECTIONS = ['General', 'Machine Status', 'Operations', 'Problems', 'Notes', 'Carried Over Notes']
OPS_CARRIED_OVER_TEXT = 'check vacuum gauge VG-1'


class LogDocumentTest(BelyPortalTestCase):

    def setUp(self):
        super().setUp()
        self.logbook = Logbook(self.driver)
        self.created_document_id = None

    def tearDown(self):
        # Best effort so a failed assertion doesn't leave documents behind (ops counts matter to API tests).
        if self.created_document_id is not None:
            try:
                self.logbook.delete_document(self.created_document_id)
            except Exception as ex:
                print('Cleanup: delete log document %s manually (%s)' % (self.created_document_id, ex))
        super().tearDown()

    def unique_name(self, label):
        return 'Selenium %s %s' % (label, uuid.uuid4().hex[:8])

    def delete_created_document(self):
        self.logbook.delete_current_document()
        self.created_document_id = None

    def test_create_edit_delete_document(self):
        name = self.unique_name('doc')
        self.created_document_id = self.logbook.create_document(name)
        self.assertIn(name, self.logbook.document_headings())

        renamed = name + ' edited'
        document_id = self.logbook.edit_current_document(new_name=renamed, new_description='Edited by Selenium')
        self.assertEqual(document_id, self.created_document_id)
        self.assertIn(renamed, self.logbook.document_headings())

        self.delete_created_document()
        self.logbook.open_list(logbook.SANDBOX_LIST)
        self.assertEqual(self.logbook.filter_by_name(renamed), [])

    def test_create_document_from_template(self):
        name = self.unique_name('template doc')
        self.created_document_id = self.logbook.create_document(name, template_name=COPY_TEMPLATE_NAME)
        self.assertIn(name, self.logbook.document_headings())
        self.assertEqual(len(self.logbook.entry_ids()), COPY_TEMPLATE_ENTRY_COUNT,
                         msg='Entries of template "%s" were not copied' % COPY_TEMPLATE_NAME)
        self.delete_created_document()

    def test_create_ops_shift(self):
        # db/sql/test: template 'Operations Shift' (6 sections) and an earlier shift created from it.
        # Create Shift needs the earlier shift: createOperationsItem() reads its sections before the null check.
        self.created_document_id, shift_name = self.logbook.create_ops_shift()
        headings = self.logbook.document_headings()
        self.assertTrue(any(shift_name in heading for heading in headings),
                        msg='Shift %s not shown in %s' % (shift_name, headings))
        for section in OPS_SECTIONS:
            self.assertIn(section, headings)
        # The last section is copied from the earlier shift.
        self.assertIn(OPS_CARRIED_OVER_TEXT, self.logbook.driver.find_element(By.ID, 'logbookViewForm').text)
        self.delete_created_document()

    def test_add_section(self):
        name = self.unique_name('sections doc')
        self.created_document_id = self.logbook.create_document(name)
        section_name = 'Selenium section'
        self.logbook.add_section_to_current_document(section_name)
        headings = self.logbook.document_headings()
        self.assertIn(name, headings)
        self.assertIn(section_name, headings)
        self.delete_created_document()
