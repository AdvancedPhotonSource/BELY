from belyApi import OpenApiException

from BelyApiFactory import BelyApiFactory
from test.bely_test_base import BelyTestBase


class SystemLogTests(BelyTestBase):

    def setUp(self):
        super().setUp()
        self.system_log_api = self.factory.systemlog_api

    def test_logs_require_authentication(self):
        anonymous = BelyApiFactory(self.factory.bely_url).systemlog_api
        with self.assertRaises(OpenApiException):
            anonymous.get_successful_login_log()

    def test_non_admin_rejected(self):
        # Current behaviour: InvalidSession from checkSystemLogPrivilage() reaches the client as 500, not 403.
        self.login_as_user()
        with self.assertRaises(OpenApiException):
            self.system_log_api.get_successful_login_log()

    def test_login_logs(self):
        # Only portal (UI) logins are logged; REST logins through /api/auth/login are not.
        self.login_as_admin()
        succeeded = [log.text for log in self.system_log_api.get_successful_login_log()]
        self.assertTrue(succeeded)
        self.assertTrue(all(text.startswith("Authentication Succeeded: ") for text in succeeded), msg=succeeded[:5])
        failed = [log.text for log in self.system_log_api.get_unsuccessful_login_log()]
        self.assertTrue(all(text.startswith("Authentication Failed: ") for text in failed), msg=failed[:5])

    def test_entity_update_logs(self):
        self.login_as_admin()
        self.assertIsInstance(self.system_log_api.get_successful_entity_update_log(), list)
        self.assertIsInstance(self.system_log_api.get_unsuccessful_entity_update_log(), list)
