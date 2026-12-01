#!/usr/bin/env python

"""
Copyright (c) UChicago Argonne, LLC. All rights reserved.
See LICENSE file.

PDF export of a whole log document and of a single entry (flexmark/openhtmltopdf). Read-only.
"""

from belySeleniumModules.logbook import Logbook
from tests.base import BelyPortalTestCase

# db/sql/test: document 83 "Log Document With Entries"; its first entry is log 27.
DOCUMENT_ID = 83
DOCUMENT_PDF = 'Log-Document-With-Entries-83.pdf'
ENTRY_ID = 27
ENTRY_PDF = 'log-entry-27.pdf'


class PdfExportTest(BelyPortalTestCase):

    def setUp(self):
        super().setUp()
        self.logbook = Logbook(self.driver)
        self.logbook.open_document(DOCUMENT_ID)

    def assert_pdf(self, path):
        with open(path, 'rb') as pdf_file:
            self.assertEqual(pdf_file.read(5), b'%PDF-', msg='%s is not a PDF' % path)

    def test_document_pdf(self):
        self.logbook.download_document_pdf()
        self.assert_pdf(self.verify_file_downloaded(DOCUMENT_PDF))

    def test_entry_pdf(self):
        self.logbook.download_entry_pdf(ENTRY_ID)
        self.assert_pdf(self.verify_file_downloaded(ENTRY_PDF))
