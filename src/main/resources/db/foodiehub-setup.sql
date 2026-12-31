CREATE DATABASE IF NOT EXISTS foodiehub CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'foodiehub'@'localhost' IDENTIFIED BY 'CHANGE_THIS_DATABASE_PASSWORD';
GRANT ALL PRIVILEGES ON foodiehub.* TO 'foodiehub'@'localhost';
FLUSH PRIVILEGES;

-- Spring Data JPA creates/updates the application tables on first start when
-- DB_DDL_AUTO=update. For production, use reviewed versioned migrations and
-- set DB_DDL_AUTO=validate after the schema is established.
-- Never use the example password in production.
