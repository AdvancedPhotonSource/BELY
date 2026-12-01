--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `item_project` WRITE;
ALTER TABLE `item_project` DISABLE KEYS;
INSERT INTO `item_project` VALUES
(1,'Sample',NULL);
ALTER TABLE `item_project` ENABLE KEYS;
UNLOCK TABLES;
