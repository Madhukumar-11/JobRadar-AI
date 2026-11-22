CREATE DATABASE IF NOT EXISTS job_intelligence_platform;
USE job_intelligence_platform;

CREATE TABLE `jobs`
(
    `id` int NOT NULL AUTO_INCREMENT,
    `title` varchar(200) NOT NULL,
    `company` varchar(200) NOT NULL,
    `location` varchar(200) DEFAULT NULL,
    `skills` varchar(200) DEFAULT NULL,
    `description` text,
    `experience` varchar(100) DEFAULT NULL,
    `salary` varchar(100) DEFAULT NULL,
    `apply_url` varchar(500) DEFAULT NULL,
     PRIMARY KEY (`id`)
);

CREATE TABLE `users`
(
    `id`       int          NOT NULL AUTO_INCREMENT,
    `username` varchar(100) NOT NULL,
    `password` varchar(255) NOT NULL,
    `role`     varchar(20)  NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `username` (`username`)
);
