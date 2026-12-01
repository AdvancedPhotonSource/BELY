--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `relationship_type_handler` WRITE;
ALTER TABLE `relationship_type_handler` DISABLE KEYS;
ALTER TABLE `relationship_type_handler` ENABLE KEYS;
UNLOCK TABLES;
