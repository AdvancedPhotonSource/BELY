#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

Attachments uploaded in the log entry dialog: images render inline, files link to a download.
"""
import uuid

from selenium.webdriver.common.by import By

from belySeleniumModules.logbook import Logbook
from tests.base import BelyPortalTestCase

IMAGE_FILE = 'AnlLogo.png'
TEXT_FILE = 'attachment.txt'


class LogAttachmentTest(BelyPortalTestCase):

    def setUp(self):
        super().setUp()
        self.logbook = Logbook(self.driver)
        self.document_id = self.logbook.create_document('Selenium attachments %s' % uuid.uuid4().hex[:8])

    def tearDown(self):
        try:
            self.logbook.delete_document(self.document_id)
        except Exception as ex:
            print('Cleanup: delete log document %s manually (%s)' % (self.document_id, ex))
        super().tearDown()

    def add_entry_with_attachment(self, text, sample_file_name):
        self.logbook.open_add_entry_dialog()
        self.logbook.set_entry_text(text)
        self.logbook.upload_entry_attachment(sample_file_name)
        return self.logbook.save_entry_dialog()

    def test_image_attachment_renders(self):
        log_id = self.add_entry_with_attachment('Selenium image entry', IMAGE_FILE)
        image = self.logbook.entry_content(log_id).find_element(By.XPATH, './/img[@alt="%s"]' % IMAGE_FILE)
        # naturalWidth is 0 when the image URL fails to load.
        self.logbook._wait_until(lambda driver: driver.execute_script(
            'return arguments[0].complete && arguments[0].naturalWidth > 0;', image))
        self.assertEqual(self.logbook.fetch_status(image.get_attribute('src')), 200)

    def test_file_attachment_download_link(self):
        log_id = self.add_entry_with_attachment('Selenium file entry', TEXT_FILE)
        link = self.logbook.entry_content(log_id).find_element(By.XPATH, './/a[normalize-space()="%s"]' % TEXT_FILE)
        self.assertIn('Selenium file entry', self.logbook.entry_text(log_id))
        self.assertEqual(self.logbook.fetch_status(link.get_attribute('href')), 200)
