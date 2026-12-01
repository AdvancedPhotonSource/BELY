--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `allowed_property_metadata_value` WRITE;
ALTER TABLE `allowed_property_metadata_value` DISABLE KEYS;
ALTER TABLE `allowed_property_metadata_value` ENABLE KEYS;
UNLOCK TABLES;
