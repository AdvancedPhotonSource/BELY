import json
import urllib.request

from test.bely_test_base import BelyTestBase


def get_all_users(users_api):
    # The generator suffixes clashing operation ids (UsersRoute/NotificationConfigurationRoute both use getAll).
    return (getattr(users_api, "get_all", None) or users_api.get_all1)()


class UsersTests(BelyTestBase):

    def setUp(self):
        super().setUp()
        self.users_api = self.factory.get_users_api()

    def test_get_all_users(self):
        usernames = [u.username for u in get_all_users(self.users_api)]
        self.assertIn(self.ADMIN_USERNAME, usernames)
        self.assertIn(self.TEST_USER_USERNAME, usernames)

    def test_user_json_has_no_password(self):
        # Current behaviour: the users list is readable without a token, so it must never expose passwords.
        with urllib.request.urlopen(self.factory.bely_url + "/api/Users/all") as response:
            users = json.load(response)
        self.assertTrue(users)
        for user in users:
            self.assertNotIn("password", {key.lower() for key in user})

    def test_get_user_by_username(self):
        user = self.users_api.get_user_by_username(self.ADMIN_USERNAME)
        self.assertEqual(user.username, self.ADMIN_USERNAME)
        self.assertIn("LOGR_ADMIN", [g.name for g in user.user_group_list])

    def test_get_unknown_user_returns_nothing(self):
        # 204 No Content today, which the client returns as None.
        self.assertIsNone(self.users_api.get_user_by_username("selenium-no-such-user"))

    def test_get_groups(self):
        names = [g.name for g in self.users_api.get_all_groups()]
        self.assertIn("LOGR_ADMIN", names)
        self.assertIn("REG", names)
        group = self.users_api.get_group_by_name("LOGR_ADMIN")
        self.assertEqual(group.name, "LOGR_ADMIN")
