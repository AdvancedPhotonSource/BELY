--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `allowed_property_domain` WRITE;
ALTER TABLE `allowed_property_domain` DISABLE KEYS;
INSERT INTO `allowed_property_domain` VALUES
(3,1);
ALTER TABLE `allowed_property_domain` ENABLE KEYS;
UNLOCK TABLES;
