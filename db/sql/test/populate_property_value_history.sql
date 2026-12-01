--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `property_value_history` WRITE;
ALTER TABLE `property_value_history` DISABLE KEYS;
INSERT INTO `property_value_history` VALUES
(1,3,NULL,'',NULL,NULL,'2024-08-29 14:47:33',1,'2024-08-29 14:47:33',NULL,NULL,NULL);
ALTER TABLE `property_value_history` ENABLE KEYS;
UNLOCK TABLES;
