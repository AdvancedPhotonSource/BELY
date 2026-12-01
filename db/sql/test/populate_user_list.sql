--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `user_list` WRITE;
ALTER TABLE `user_list` DISABLE KEYS;
ALTER TABLE `user_list` ENABLE KEYS;
UNLOCK TABLES;
