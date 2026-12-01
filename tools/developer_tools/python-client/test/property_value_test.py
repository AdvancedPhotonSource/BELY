from test.bely_test_base import BelyTestBase

# db/sql/test: property type 3 "Logbook Document Settings" holds per-document settings as metadata.
LOGBOOK_SETTINGS_PROPERTY_TYPE_ID = 3
SETTINGS_PROPERTY_VALUE_ID = 1


class PropertyValueTests(BelyTestBase):

    def setUp(self):
        super().setUp()
        self.property_value_api = self.factory.get_property_value_api()

    def test_get_property_value(self):
        value = self.property_value_api.get_property_value(SETTINGS_PROPERTY_VALUE_ID)
        self.assertEqual(value.id, SETTINGS_PROPERTY_VALUE_ID)

    def test_get_property_values_by_type(self):
        values = self.property_value_api.get_property_values_by_property_type_id(LOGBOOK_SETTINGS_PROPERTY_TYPE_ID)
        self.assertIn(SETTINGS_PROPERTY_VALUE_ID, [v.id for v in values])

    def test_get_property_value_metadata(self):
        metadata = self.property_value_api.get_property_value_metadata(SETTINGS_PROPERTY_VALUE_ID)
        self.assertIn("docLockout", [m.metadata_key for m in metadata])

    def test_get_property_value_history(self):
        self.assertEqual(self.property_value_api.get_property_value_history(SETTINGS_PROPERTY_VALUE_ID), [])

    def test_get_unknown_property_value_returns_nothing(self):
        self.assertIsNone(self.property_value_api.get_property_value(99999))
