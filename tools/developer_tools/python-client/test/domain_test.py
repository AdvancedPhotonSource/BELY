from test.bely_test_base import BelyTestBase

# db/sql/test: one domain (Logbook, id 1) with 14 entity types and 12 systems (item types).
LOGBOOK_DOMAIN_NAME = "Logbook"


class DomainTests(BelyTestBase):

    def setUp(self):
        super().setUp()
        self.domain_api = self.factory.get_domain_api()

    def test_get_domain_list(self):
        names = [d.name for d in self.domain_api.get_domain_list()]
        self.assertEqual(names, [LOGBOOK_DOMAIN_NAME])

    def test_get_domain_by_id_and_name(self):
        by_id = self.domain_api.get_domain_by_id(self.factory.LOGBOOK_DOMAIN_ID)
        by_name = self.domain_api.get_domain_by_name(LOGBOOK_DOMAIN_NAME)
        self.assertEqual(by_id.id, by_name.id)
        self.assertEqual(by_id.item_type_label, "System")

    def test_get_domain_entity_types(self):
        entity_types = self.domain_api.get_allowed_entity_type_list(self.factory.LOGBOOK_DOMAIN_ID)
        self.assertEqual(len(entity_types), 14)
        self.assertIn("ops", [et.name for et in entity_types])

    def test_get_domain_types(self):
        item_types = self.domain_api.get_domain_type_list(self.factory.LOGBOOK_DOMAIN_ID)
        self.assertEqual(len(item_types), 12)
        item_type = self.domain_api.get_item_type_by_id(item_types[0].id)
        self.assertEqual(item_type.name, item_types[0].name)

    def test_get_unknown_domain_returns_nothing(self):
        self.assertIsNone(self.domain_api.get_domain_by_id(999))
