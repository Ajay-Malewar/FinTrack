-- FinTrack databases — one per microservice
CREATE DATABASE IF NOT EXISTS fintrack_users;
CREATE DATABASE IF NOT EXISTS fintrack_accounts;
CREATE DATABASE IF NOT EXISTS fintrack_transactions;
CREATE DATABASE IF NOT EXISTS fintrack_notifications;
CREATE DATABASE IF NOT EXISTS fintrack_reports;

-- Grant access to root for all (local dev only)
GRANT ALL PRIVILEGES ON *.* TO 'root'@'%';
FLUSH PRIVILEGES;
