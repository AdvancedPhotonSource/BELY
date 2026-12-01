--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `notification_provider_config_key` WRITE;
ALTER TABLE `notification_provider_config_key` DISABLE KEYS;
ALTER TABLE `notification_provider_config_key` ENABLE KEYS;
UNLOCK TABLES;
