--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `user_group` WRITE;
ALTER TABLE `user_group` DISABLE KEYS;
INSERT INTO `user_group` VALUES
(1,'LOGR_ADMIN','System Admin Group'),
(2,'REG','');
ALTER TABLE `user_group` ENABLE KEYS;
UNLOCK TABLES;
