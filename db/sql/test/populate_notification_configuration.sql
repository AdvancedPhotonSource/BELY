--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `notification_configuration` WRITE;
ALTER TABLE `notification_configuration` DISABLE KEYS;
ALTER TABLE `notification_configuration` ENABLE KEYS;
UNLOCK TABLES;
