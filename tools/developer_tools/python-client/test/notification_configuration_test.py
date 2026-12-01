from test.bely_test_base import BelyTestBase

# db/sql/static + test: one provider (apprise), six handler keys, no configurations.
PROVIDER_NAME = "apprise"
HANDLER_KEYS = ["entry_updates", "entry_replies", "new_entries", "document_replies", "reactions", "own_entry_edits"]


class NotificationConfigurationTests(BelyTestBase):

    def setUp(self):
        super().setUp()
        self.notification_api = self.factory.get_notification_configuration_api()

    def test_providers(self):
        providers = self.notification_api.get_all_providers()
        self.assertEqual([p.name for p in providers], [PROVIDER_NAME])
        provider = self.notification_api.get_provider_by_name(PROVIDER_NAME)
        self.assertEqual(self.notification_api.get_provider_by_id(provider.id).name, PROVIDER_NAME)
        self.assertIsInstance(self.notification_api.get_provider_config_keys(provider.id), list)

    def test_handler_config_keys(self):
        keys = [k.config_key for k in self.notification_api.get_handler_config_keys()]
        self.assertEqual(sorted(keys), sorted(HANDLER_KEYS))

    def test_configurations_empty_in_test_data(self):
        self.assertEqual(self.notification_api.get_all(), [])
        self.assertEqual(self.notification_api.get_by_username(self.ADMIN_USERNAME), [])
        self.assertEqual(self.notification_api.get_by_name("selenium-no-such-config"), [])
        self.assertIsNone(self.notification_api.get_by_id(999))
