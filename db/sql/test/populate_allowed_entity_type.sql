--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `allowed_entity_type` WRITE;
ALTER TABLE `allowed_entity_type` DISABLE KEYS;
ALTER TABLE `allowed_entity_type` ENABLE KEYS;
UNLOCK TABLES;
