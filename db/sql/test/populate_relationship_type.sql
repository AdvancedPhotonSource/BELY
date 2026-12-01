--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `relationship_type` WRITE;
ALTER TABLE `relationship_type` DISABLE KEYS;
INSERT INTO `relationship_type` VALUES
(1,'Created From Template','',NULL);
ALTER TABLE `relationship_type` ENABLE KEYS;
UNLOCK TABLES;
