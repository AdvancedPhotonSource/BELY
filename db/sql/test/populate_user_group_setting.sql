--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `user_group_setting` WRITE;
ALTER TABLE `user_group_setting` DISABLE KEYS;
ALTER TABLE `user_group_setting` ENABLE KEYS;
UNLOCK TABLES;
