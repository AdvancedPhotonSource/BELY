--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `user_role` WRITE;
ALTER TABLE `user_role` DISABLE KEYS;
ALTER TABLE `user_role` ENABLE KEYS;
UNLOCK TABLES;
