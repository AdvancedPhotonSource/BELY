--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `log_topic` WRITE;
ALTER TABLE `log_topic` DISABLE KEYS;
INSERT INTO `log_topic` VALUES
(1,'General',NULL);
ALTER TABLE `log_topic` ENABLE KEYS;
UNLOCK TABLES;
