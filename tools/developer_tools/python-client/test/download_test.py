import hashlib
import json
import os

from belyApi import OpenApiException
from test.bely_test_base import BelyTestBase

TEST_IMAGE = os.path.join(os.path.dirname(__file__), "..", "data", "AnlLogo.png")


class DownloadTests(BelyTestBase):

    def setUp(self):
        super().setUp()
        self.download_api = self.factory.get_download_api()

    def upload_image(self):
        self.login_as_admin()
        entry = self.logbook_api.get_log_entry_template(self.DOC_SAMPLE_ID)
        entry.log_entry = "download test %s" % self._gen_unique_name()
        new_entry = self.logbook_api.add_update_log_entry(entry)
        attachment = self.logbook_api.upload_attachment(
            log_document_id=self.DOC_SAMPLE_ID, log_id=new_entry.log_id, body=TEST_IMAGE, file_name="AnlLogo.png")
        return new_entry.log_id, attachment

    def test_attachment_checksum(self):
        log_id, attachment = self.upload_image()
        try:
            # The generated client has no model for this response; read the JSON directly.
            response = self.download_api.get_attachment_checksum_without_preload_content(attachment.stored_filename)
            result = json.loads(response.data)
        finally:
            # Not addCleanup: cleanups run after tearDown has logged out.
            self.logbook_api.delete_log_entry(self.DOC_SAMPLE_ID, log_id)
        with open(TEST_IMAGE, "rb") as image_file:
            expected = hashlib.md5(image_file.read()).hexdigest()
        self.assertEqual(result.get("checksum") or result.get("md5"), expected, msg=result)
        self.assertEqual(result.get("originalFilename"), "AnlLogo.png")

    def test_missing_attachment(self):
        # Current behaviour: download answers 500 (FileNotFoundException), md5 answers 404.
        with self.assertRaises(OpenApiException):
            self.download_api.get_attachment("selenium-missing.png")
        with self.assertRaises(OpenApiException):
            self.download_api.get_attachment_checksum("selenium-missing.png")
