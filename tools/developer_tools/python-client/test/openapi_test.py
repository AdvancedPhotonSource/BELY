import json
import unittest
import urllib.request

BELY_URL = "http://127.0.0.1:8080/bely"
KEY_PATHS = [
    "/api/auth/login",
    "/api/Logbook/LogDocuments/{logbookTypeId}/{limit}",
    "/api/Logbook/AddUpdateLogEntry",
    "/api/Search/{searchText}",
    "/api/Users/all",
    "/api/NotificationConfiguration/all",
]


class OpenApiTests(unittest.TestCase):

    def test_spec_lists_key_paths(self):
        # The generated python client is built from this spec (generatePyClient.sh).
        with urllib.request.urlopen(BELY_URL + "/api/openapi.json") as response:
            spec = json.load(response)
        self.assertTrue(spec["openapi"].startswith("3."))
        for path in KEY_PATHS:
            self.assertIn(path, spec["paths"])

    def test_yaml_spec_available(self):
        with urllib.request.urlopen(BELY_URL + "/api/openapi.yaml") as response:
            self.assertIn(b"openapi:", response.read(200))
