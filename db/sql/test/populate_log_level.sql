--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `log_level` WRITE;
ALTER TABLE `log_level` DISABLE KEYS;
INSERT INTO `log_level` VALUES
(1,'Spares Warning',NULL),
(2,'loginWarning',NULL),
(3,'loginInfo',NULL),
(4,'cdbEntityInfo',NULL);
ALTER TABLE `log_level` ENABLE KEYS;
UNLOCK TABLES;
