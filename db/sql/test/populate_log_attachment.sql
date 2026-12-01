--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `log_attachment` WRITE;
ALTER TABLE `log_attachment` DISABLE KEYS;
ALTER TABLE `log_attachment` ENABLE KEYS;
UNLOCK TABLES;
