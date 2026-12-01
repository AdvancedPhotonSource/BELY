--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `property_type_metadata` WRITE;
ALTER TABLE `property_type_metadata` DISABLE KEYS;
ALTER TABLE `property_type_metadata` ENABLE KEYS;
UNLOCK TABLES;
