--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `user_group_list` WRITE;
ALTER TABLE `user_group_list` DISABLE KEYS;
ALTER TABLE `user_group_list` ENABLE KEYS;
UNLOCK TABLES;
