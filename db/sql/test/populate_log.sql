--
-- Copyright (c) UChicago Argonne, LLC. All rights reserved.
-- See LICENSE file.
--

LOCK TABLES `log` WRITE;
ALTER TABLE `log` DISABLE KEYS;
INSERT INTO `log` VALUES
(10,'Sample Init Log','2024-08-23 09:19:40','2024-08-23 09:19:40',1,1,'2024-08-23 09:19:40',NULL,NULL,NULL),
(13,'Per Entry Log','2024-08-23 09:20:17','2024-08-23 09:20:17',1,1,'2024-08-23 09:20:17',NULL,NULL,NULL),
(14,'Another test entry','2024-08-29 14:46:20','2024-08-29 14:46:20',1,1,'2024-08-29 14:46:20',NULL,NULL,NULL),
(15,'A third one as well','2024-08-29 14:46:27','2024-08-29 14:46:27',1,1,'2024-08-29 14:46:27',NULL,NULL,NULL),
(16,'How \r\n\r\nAbout \r\n\r\nMultiple \r\n\r\nLines','2024-08-29 14:46:40','2024-08-29 14:46:40',1,1,'2024-08-29 14:46:40',NULL,NULL,NULL),
(17,'User: logr | Created: Test Template Sections [Item Id: 78]','2024-08-29 14:47:22','2024-08-29 14:47:22',1,1,NULL,NULL,NULL,NULL),
(18,'User: logr | Updated: Test Template Sections [Item Id: 78]','2024-08-29 14:47:33','2024-08-29 14:47:33',1,1,NULL,NULL,NULL,NULL),
(19,'Section 1 Entry','2024-08-29 14:47:34','2024-08-29 14:47:34',1,1,'2024-08-29 14:47:34',NULL,NULL,NULL),
(20,'User: logr | Updated: Test Template Sections [Item Id: 78]','2024-08-29 14:47:50','2024-08-29 14:47:50',1,1,NULL,NULL,NULL,NULL),
(21,'User: logr | Updated: Test Template Sections [Item Id: 78]','2024-08-29 14:48:01','2024-08-29 14:48:01',1,1,NULL,NULL,NULL,NULL),
(22,'Section 3 Entry','2024-08-29 14:48:09','2024-08-29 14:48:09',1,1,'2024-08-29 14:48:09',NULL,NULL,NULL),
(23,'User: logr | Updated: Test Template Sections + Copy [Item Id: 78]','2024-08-29 14:48:30','2024-08-29 14:48:30',1,1,NULL,NULL,NULL,NULL),
(24,'User: logr | Updated: Test Template Sections + Copy [Item Id: 78]','2024-08-29 14:48:30','2024-08-29 14:48:30',1,1,NULL,NULL,NULL,NULL),
(25,'User: logr | Created: Sample log document [Item Id: 82]','2024-08-29 14:56:36','2024-08-29 14:56:36',1,1,NULL,NULL,NULL,NULL),
(26,'User: logr | Created: Log Document With Entries [Item Id: 83]','2025-02-14 08:37:06','2025-02-14 08:37:06',1,1,NULL,NULL,NULL,NULL),
(27,'Top level entry with reactions and replies','2025-02-14 08:37:23','2025-02-14 08:37:23',1,1,'2025-02-14 08:37:23',NULL,NULL,NULL),
(28,'Reply','2025-02-14 08:38:00','2025-02-14 08:38:00',1,1,'2025-02-14 08:38:00',NULL,27,NULL),
(29,'Reply with reaction','2025-02-14 08:38:09','2025-02-14 08:38:09',1,1,'2025-02-14 08:38:09',NULL,27,NULL),
(30,'Entry with reactions','2025-02-14 08:38:21','2025-02-14 08:38:21',1,1,'2025-02-14 08:38:21',NULL,NULL,NULL),
(31,'Entry with reply','2025-02-14 08:38:46','2025-02-14 08:38:46',1,1,'2025-02-14 08:38:46',NULL,NULL,NULL),
(32,'Reply','2025-02-14 08:39:01','2025-02-14 08:39:01',1,1,'2025-02-14 08:39:01',NULL,31,NULL),
(33,'Authentication Succeeded: logr','2026-12-01 12:50:11','2026-12-01 12:50:11',1,1,NULL,NULL,NULL,NULL),
(34,'User: logr | Created: Operations Shift [Item Id: 84]','2026-12-01 12:50:22','2026-12-01 12:50:22',1,1,NULL,NULL,NULL,NULL),
(35,'User: logr | Updated: Operations Shift [Item Id: 84]','2026-12-01 12:50:41','2026-12-01 12:50:41',1,1,NULL,NULL,NULL,NULL),
(36,'User: logr | Updated: Operations Shift [Item Id: 84]','2026-12-01 12:50:41','2026-12-01 12:50:41',1,1,NULL,NULL,NULL,NULL),
(37,'User: logr | Updated: Operations Shift [Item Id: 84]','2026-12-01 12:50:41','2026-12-01 12:50:41',1,1,NULL,NULL,NULL,NULL),
(38,'User: logr | Updated: Operations Shift [Item Id: 84]','2026-12-01 12:50:41','2026-12-01 12:50:41',1,1,NULL,NULL,NULL,NULL),
(39,'User: logr | Updated: Operations Shift [Item Id: 84]','2026-12-01 12:50:41','2026-12-01 12:50:41',1,1,NULL,NULL,NULL,NULL),
(40,'User: logr | Updated: Operations Shift [Item Id: 84]','2026-12-01 12:50:41','2026-12-01 12:50:41',1,1,NULL,NULL,NULL,NULL),
(41,'User: logr | Created: Monday - January 1, 2024 [07:00 - 15:00] [Item Id: 96]','2026-12-01 12:50:59','2026-12-01 12:50:59',1,1,NULL,NULL,NULL,NULL),
(42,'Carried over from the previous shift: check vacuum gauge VG-1.','2026-12-01 12:51:18','2026-12-01 12:51:18',1,1,'2026-12-01 12:51:18',NULL,NULL,NULL),
(43,'Authentication Succeeded: logr','2026-12-01 13:10:07','2026-12-01 13:10:07',1,1,NULL,NULL,NULL,NULL),
(44,'Authentication Succeeded: logr','2026-12-01 13:11:58','2026-12-01 13:11:58',1,1,NULL,NULL,NULL,NULL),
(45,'User: logr | Updated: Operations Shift [Item Id: 84]','2026-12-01 13:12:14','2026-12-01 13:12:14',1,1,NULL,NULL,NULL,NULL);
ALTER TABLE `log` ENABLE KEYS;
UNLOCK TABLES;
