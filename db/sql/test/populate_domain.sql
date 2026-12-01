--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `domain` WRITE;
ALTER TABLE `domain` DISABLE KEYS;
INSERT INTO `domain` VALUES
(1,'Logbook','Item domain to maintain logbooks.',NULL,'UID','System',NULL);
ALTER TABLE `domain` ENABLE KEYS;
UNLOCK TABLES;
