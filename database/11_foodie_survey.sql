CREATE TABLE IF NOT EXISTS user_onboarding_profiles (
  user_id BIGINT UNSIGNED NOT NULL PRIMARY KEY,
  persona VARCHAR(40) NOT NULL DEFAULT 'local_explorer',
  meal_schedule VARCHAR(60) NOT NULL DEFAULT 'evening_night',
  preferred_budget VARCHAR(24) NOT NULL DEFAULT 'all',
  preferred_district VARCHAR(80) NOT NULL DEFAULT 'Đà Nẵng',
  spice_level VARCHAR(24) NOT NULL DEFAULT 'medium',
  weekly_goal INT UNSIGNED NOT NULL DEFAULT 4,
  smart_reminders TINYINT(1) NOT NULL DEFAULT 1,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_onboarding_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
