-- DevSphere V2 seed data for the dedicated devsphere_v2 database.
-- FOR MANUAL REVIEW ONLY: this script has not been executed against any database.
-- Do not run it against the V1 "devsphere" database; it only targets devsphere_v2.
-- If approved, run from the repository root:
--   mysql -u <user> -p < database/seed.sql
-- Create the material files referenced by project_files with:
--   powershell -File database/create-seed-files.ps1
-- All seeded accounts use the password: DevSphere2026!

CREATE DATABASE IF NOT EXISTS devsphere_v2 CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE devsphere_v2;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(150) NOT NULL,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(254) NOT NULL UNIQUE,
    password_hash VARCHAR(60) NOT NULL,
    skills TEXT NULL,
    professional_headline VARCHAR(180) NULL,
    biography TEXT NULL,
    github_url VARCHAR(500) NULL,
    linkedin_url VARCHAR(500) NULL,
    portfolio_url VARCHAR(500) NULL,
    profile_visibility ENUM('PUBLIC', 'PRIVATE') NOT NULL DEFAULT 'PRIVATE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS projects (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    description TEXT NULL,
    category VARCHAR(100) NULL,
    technologies TEXT NULL,
    github_url VARCHAR(500) NULL,
    owner_id BIGINT NOT NULL,
    status ENUM('PLANNING', 'ACTIVE', 'COMPLETED', 'ON_HOLD') NOT NULL DEFAULT 'PLANNING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_projects_owner FOREIGN KEY (owner_id) REFERENCES users(id),
    INDEX idx_projects_owner (owner_id),
    INDEX idx_projects_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS project_members (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role ENUM('OWNER', 'MEMBER') NOT NULL DEFAULT 'MEMBER',
    joined_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_project_member UNIQUE (project_id, user_id),
    CONSTRAINT fk_project_members_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_project_members_user FOREIGN KEY (user_id) REFERENCES users(id),
    INDEX idx_project_members_user (user_id),
    INDEX idx_project_members_project (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS project_files (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    original_name VARCHAR(255) NOT NULL,
    stored_name VARCHAR(255) NOT NULL UNIQUE,
    relative_path VARCHAR(700) NOT NULL,
    file_size BIGINT NOT NULL,
    file_extension VARCHAR(20) NULL,
    description VARCHAR(1000) NULL,
    uploaded_by BIGINT NOT NULL,
    uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_project_files_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_project_files_user FOREIGN KEY (uploaded_by) REFERENCES users(id),
    INDEX idx_project_files_project (project_id),
    INDEX idx_project_files_uploader (uploaded_by)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS issues (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT NULL,
    issue_type ENUM('BUG', 'TASK', 'FEATURE') NOT NULL,
    priority ENUM('LOW', 'MEDIUM', 'HIGH', 'CRITICAL') NOT NULL DEFAULT 'MEDIUM',
    status ENUM('OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED') NOT NULL DEFAULT 'OPEN',
    reporter_id BIGINT NOT NULL,
    assignee_id BIGINT NULL,
    due_date DATE NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_issues_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_issues_reporter FOREIGN KEY (reporter_id) REFERENCES users(id),
    CONSTRAINT fk_issues_assignee FOREIGN KEY (assignee_id) REFERENCES users(id),
    INDEX idx_issues_project (project_id), INDEX idx_issues_status (status),
    INDEX idx_issues_priority (priority), INDEX idx_issues_assignee (assignee_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS issue_comments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    issue_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    comment TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_issue_comments_issue FOREIGN KEY (issue_id) REFERENCES issues(id) ON DELETE CASCADE,
    CONSTRAINT fk_issue_comments_user FOREIGN KEY (user_id) REFERENCES users(id),
    INDEX idx_issue_comments_issue (issue_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS issue_activity (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    issue_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    action_type VARCHAR(50) NOT NULL,
    old_value VARCHAR(500) NULL,
    new_value VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_issue_activity_issue FOREIGN KEY (issue_id) REFERENCES issues(id) ON DELETE CASCADE,
    CONSTRAINT fk_issue_activity_user FOREIGN KEY (user_id) REFERENCES users(id),
    INDEX idx_issue_activity_issue (issue_id), INDEX idx_issue_activity_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS contribution_activities (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    project_id BIGINT NULL,
    issue_id BIGINT NULL,
    activity_type VARCHAR(50) NOT NULL,
    points INT NOT NULL,
    event_key VARCHAR(180) NOT NULL UNIQUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_contribution_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_contribution_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_contribution_issue FOREIGN KEY (issue_id) REFERENCES issues(id) ON DELETE CASCADE,
    INDEX idx_contribution_user_date (user_id, created_at),
    INDEX idx_contribution_project_date (project_id, created_at),
    INDEX idx_contribution_date (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO users
    (id, full_name, username, email, password_hash, skills, professional_headline, biography,
     github_url, linkedin_url, portfolio_url, profile_visibility, created_at)
VALUES
    (1, 'Alex Morgan', 'alexmorgan', 'alex.morgan@devsphere.app',
     '$2a$10$LQeIypltW9FIu.VqE/wKrOw3DAtloUPaxqD9X3ZfOxp85ZIcBfBAi',
     'Java, Spring Boot, React, MySQL, Design systems', 'Senior full-stack engineer',
     'I build developer tools with a focus on accessibility, clear APIs, and teams that ship small changes often.',
     'https://github.com/alexmorgan', 'https://www.linkedin.com/in/alexmorgan', 'https://alexmorgan.dev', 'PUBLIC', '2024-03-12 09:15:00'),
    (2, 'Jamie Lee', 'jamielee', 'jamie.lee@devsphere.app',
     '$2a$10$LQeIypltW9FIu.VqE/wKrOw3DAtloUPaxqD9X3ZfOxp85ZIcBfBAi',
     'TypeScript, React, Testing, Accessibility', 'Frontend engineer',
     'Frontend engineer who cares about keyboard navigation, fast interfaces, and pragmatic tests.',
     'https://github.com/jamielee', 'https://www.linkedin.com/in/jamielee', 'https://jamielee.dev', 'PUBLIC', '2024-06-04 11:20:00'),
    (3, 'Sam Kim', 'samkim', 'sam.kim@devsphere.app',
     '$2a$10$LQeIypltW9FIu.VqE/wKrOw3DAtloUPaxqD9X3ZfOxp85ZIcBfBAi',
     'Node.js, PostgreSQL, Redis, AWS', 'Backend engineer',
     'Backend engineer working on data pipelines, observability, and dependable services.',
     'https://github.com/samkim', 'https://www.linkedin.com/in/samkim', 'https://samkim.dev', 'PUBLIC', '2024-09-18 08:40:00'),
    (4, 'Riley West', 'rileywest', 'riley.west@devsphere.app',
     '$2a$10$LQeIypltW9FIu.VqE/wKrOw3DAtloUPaxqD9X3ZfOxp85ZIcBfBAi',
     'Product design, Figma, Research', 'Product designer',
     'Designer turning messy research into interfaces people can actually use.',
     'https://github.com/rileywest', 'https://www.linkedin.com/in/rileywest', 'https://rileywest.design', 'PUBLIC', '2025-01-09 13:05:00'),
    (5, 'Morgan Taylor', 'morgantaylor', 'morgan.taylor@devsphere.app',
     '$2a$10$LQeIypltW9FIu.VqE/wKrOw3DAtloUPaxqD9X3ZfOxp85ZIcBfBAi',
     'Documentation, Technical writing, Python', 'Developer experience writer',
     'I write the guides and references that help new contributors get productive quickly.',
     'https://github.com/morgantaylor', 'https://www.linkedin.com/in/morgantaylor', 'https://morgantaylor.io', 'PUBLIC', '2025-04-22 10:30:00');

INSERT IGNORE INTO projects
    (id, name, description, category, technologies, github_url, owner_id, status, created_at, updated_at)
VALUES
    (1, 'Orbit UI', 'A component library and design system for product teams that ship often.',
     'Developer tools', 'Java, React, TypeScript, Storybook', 'https://github.com/devsphere/orbit-ui',
     1, 'ACTIVE', '2025-11-04 10:00:00', '2026-11-28 16:40:00'),
    (2, 'Fieldnotes', 'A calm writing space for research notes, drafts, and shared reading lists.',
     'Productivity', 'Spring Boot, Next.js, MySQL', 'https://github.com/devsphere/fieldnotes',
     1, 'ACTIVE', '2026-01-18 09:30:00', '2026-11-27 18:10:00'),
    (3, 'Relay', 'Small webhook automations that keep distributed teams in sync.',
     'Productivity', 'Java, Redis, Docker', 'https://github.com/devsphere/relay',
     2, 'PLANNING', '2026-09-02 14:15:00', '2026-11-20 12:05:00'),
    (4, 'Atlas Docs', 'Documentation and API reference for the DevSphere platform.',
     'Documentation', 'Astro, MDX, CSS', 'https://github.com/devsphere/atlas-docs',
     1, 'COMPLETED', '2025-06-11 08:45:00', '2026-08-30 15:20:00');

INSERT IGNORE INTO project_members (project_id, user_id, role, joined_at) VALUES
    (1, 1, 'OWNER', '2025-11-04 10:00:00'), (1, 2, 'MEMBER', '2025-11-06 09:00:00'),
    (1, 3, 'MEMBER', '2025-12-02 12:30:00'), (1, 4, 'MEMBER', '2026-02-14 11:00:00'),
    (2, 1, 'OWNER', '2026-01-18 09:30:00'), (2, 3, 'MEMBER', '2026-01-22 10:00:00'),
    (2, 5, 'MEMBER', '2026-03-05 16:20:00'),
    (3, 2, 'OWNER', '2026-09-02 14:15:00'), (3, 1, 'MEMBER', '2026-09-04 08:00:00'),
    (3, 4, 'MEMBER', '2026-09-11 13:45:00'),
    (4, 1, 'OWNER', '2025-06-11 08:45:00'), (4, 5, 'MEMBER', '2025-06-20 09:10:00');

INSERT IGNORE INTO issues
    (id, project_id, title, description, issue_type, priority, status, reporter_id, assignee_id, due_date, created_at, updated_at)
VALUES
    (101, 1, 'Add keyboard navigation to the command palette',
     'Support arrow keys, Enter to select, and Escape to close. Focus should return to the trigger when the palette closes.',
     'BUG', 'HIGH', 'IN_PROGRESS', 1, 2, '2026-12-04', '2026-11-26 09:10:00', '2026-11-28 17:20:00'),
    (102, 1, 'Document empty states for data tables',
     'Add concise guidance and one example each for empty, loading, and error states.',
     'TASK', 'MEDIUM', 'OPEN', 2, 3, '2026-12-12', '2026-11-24 11:00:00', '2026-11-24 11:00:00'),
    (103, 1, 'Focus ring contrast fails WCAG AA',
     'The current violet focus ring does not have enough contrast against the neutral surface palette.',
     'BUG', 'CRITICAL', 'OPEN', 4, 1, '2026-12-01', '2026-11-25 15:30:00', '2026-11-25 15:30:00'),
    (104, 1, 'Write installation guide',
     'Cover package setup, peer dependencies, and the supported theming options.',
     'TASK', 'MEDIUM', 'RESOLVED', 1, 2, NULL, '2026-11-10 10:00:00', '2026-11-22 14:05:00'),
    (105, 1, 'Publish design tokens as a package',
     'Expose colour, spacing, and radius tokens as a versioned package with generated types.',
     'FEATURE', 'LOW', 'CLOSED', 3, 4, NULL, '2026-10-02 08:20:00', '2026-10-28 16:00:00'),
    (106, 2, 'Editor loses cursor position after save',
     'Background saves reset the caret to the beginning of the document. Preserve selection across autosave.',
     'BUG', 'CRITICAL', 'IN_PROGRESS', 3, 3, '2026-12-02', '2026-11-27 13:45:00', '2026-11-29 09:15:00'),
    (107, 2, 'Add RSS feed to the notes archive',
     'Expose recently published notes as an RSS feed so readers can follow new writing.',
     'FEATURE', 'LOW', 'RESOLVED', 1, 1, NULL, '2026-11-12 09:00:00', '2026-11-19 11:40:00'),
    (108, 2, 'Search should include note summaries',
     'Include the short summary field in full-text search results and highlight the match.',
     'FEATURE', 'MEDIUM', 'OPEN', 5, 5, '2026-12-18', '2026-11-21 10:30:00', '2026-11-21 10:30:00'),
    (109, 3, 'Define webhook retry policy',
     'Agree on retry counts, backoff intervals, and dead-letter handling before implementation.',
     'TASK', 'HIGH', 'OPEN', 2, 4, '2026-12-09', '2026-11-18 14:00:00', '2026-11-18 14:00:00'),
    (110, 3, 'Fix narrow-screen toolbar overflow',
     'The formatting toolbar wraps awkwardly below 640px. Allow horizontal scrolling and keep the focus ring visible.',
     'BUG', 'HIGH', 'RESOLVED', 4, 2, NULL, '2026-11-05 12:10:00', '2026-11-15 10:25:00'),
    (111, 4, 'Migrate docs to a static generator',
     'Replace the legacy wiki export with a versioned static site.',
     'TASK', 'MEDIUM', 'CLOSED', 5, 5, NULL, '2026-08-20 09:00:00', '2026-08-28 15:30:00'),
    (112, 4, 'Add API reference examples',
     'Include a request and response example for every public endpoint.',
     'TASK', 'LOW', 'RESOLVED', 1, 1, NULL, '2026-08-14 11:00:00', '2026-08-26 16:45:00');

INSERT IGNORE INTO issue_comments (id, issue_id, user_id, comment, created_at) VALUES
    (301, 101, 2, 'The focus loop is working locally. I am adding the shortcut hints next.', '2026-11-27 10:12:00'),
    (302, 101, 1, 'Please keep Escape consistent with the other overlays.', '2026-11-28 09:40:00'),
    (303, 102, 1, 'One example per state is enough. Keep the copy short.', '2026-11-25 08:55:00'),
    (304, 106, 3, 'Reproduced with a 400-word draft. The caret jumps on every background save.', '2026-11-28 16:05:00');

INSERT IGNORE INTO issue_activity (id, issue_id, user_id, action_type, old_value, new_value, created_at) VALUES
    (401, 101, 1, 'CREATED', NULL, 'Add keyboard navigation to the command palette', '2026-11-26 09:10:00'),
    (402, 101, 1, 'ASSIGNED', NULL, 'jamielee', '2026-11-26 09:15:00'),
    (403, 101, 2, 'STATUS_CHANGED', 'OPEN', 'IN_PROGRESS', '2026-11-28 17:20:00'),
    (404, 106, 3, 'STATUS_CHANGED', 'OPEN', 'IN_PROGRESS', '2026-11-28 12:30:00');

INSERT IGNORE INTO project_files
    (id, project_id, original_name, stored_name, relative_path, file_size, file_extension, description, uploaded_by, uploaded_at)
VALUES
    (501, 1, 'Product brief.md', 'seed-product-brief.md', 'projects/1/uploaded-files/seed-product-brief.md',
     113, 'md', 'Product direction and ownership', 1, '2026-11-20 09:00:00'),
    (502, 1, 'Design tokens.json', 'seed-design-tokens.json', 'projects/1/uploaded-files/seed-design-tokens.json',
     56, 'json', 'Colour and radius tokens', 4, '2026-11-18 14:20:00'),
    (503, 1, 'Architecture notes.md', 'seed-architecture-notes.md', 'projects/1/uploaded-files/seed-architecture-notes.md',
     131, 'md', 'Package structure decisions', 3, '2026-11-14 11:35:00'),
    (504, 2, 'Editor wireframes.md', 'seed-editor-wireframes.md', 'projects/2/uploaded-files/seed-editor-wireframes.md',
     84, 'md', 'First pass at the editor layout', 4, '2026-11-23 10:10:00'),
    (505, 4, 'API reference.md', 'seed-api-reference.md', 'projects/4/uploaded-files/seed-api-reference.md',
     91, 'md', 'Authentication notes for the public API', 5, '2026-08-25 13:00:00');

INSERT IGNORE INTO contribution_activities
    (user_id, project_id, activity_type, points, event_key, created_at)
VALUES
    (1, 1, 'PROJECT_CREATED', 15, 'project-created:1', '2025-11-04 10:00:00'),
    (1, 2, 'PROJECT_CREATED', 15, 'project-created:2', '2026-01-18 09:30:00'),
    (2, 3, 'PROJECT_CREATED', 15, 'project-created:3', '2026-09-02 14:15:00'),
    (1, 4, 'PROJECT_CREATED', 15, 'project-created:4', '2025-06-11 08:45:00'),
    (1, 1, 'PROJECT_COMPLETED', 20, 'project-completed:4', '2026-08-30 15:20:00'),
    (1, 1, 'ISSUE_CREATED', 5, 'issue-created:101', '2026-11-26 09:10:00'),
    (1, 2, 'ISSUE_CREATED', 5, 'issue-created:107', '2026-11-12 09:00:00'),
    (2, 1, 'ISSUE_CREATED', 5, 'issue-created:102', '2026-11-24 11:00:00'),
    (4, 1, 'ISSUE_CREATED', 5, 'issue-created:103', '2026-11-25 15:30:00'),
    (3, 2, 'ISSUE_CREATED', 5, 'issue-created:106', '2026-11-27 13:45:00'),
    (2, 1, 'ISSUE_STATUS_CHANGED', 2, 'issue-status:101:IN_PROGRESS', '2026-11-28 17:20:00'),
    (3, 2, 'ISSUE_STATUS_CHANGED', 2, 'issue-status:106:IN_PROGRESS', '2026-11-28 12:30:00'),
    (1, 1, 'ISSUE_RESOLVED', 15, 'issue-resolved:104', '2026-11-22 14:05:00'),
    (1, 2, 'ISSUE_RESOLVED', 15, 'issue-resolved:107', '2026-11-19 11:40:00'),
    (3, 3, 'ISSUE_RESOLVED', 15, 'issue-resolved:110', '2026-11-15 10:25:00'),
    (2, 1, 'COMMENT_ADDED', 2, 'comment:301', '2026-11-27 10:12:00'),
    (1, 1, 'COMMENT_ADDED', 2, 'comment:302', '2026-11-28 09:40:00'),
    (1, 1, 'COMMENT_ADDED', 2, 'comment:303', '2026-11-25 08:55:00'),
    (3, 2, 'COMMENT_ADDED', 2, 'comment:304', '2026-11-28 16:05:00');

INSERT IGNORE INTO contribution_activities
    (user_id, project_id, activity_type, points, event_key, created_at)
WITH RECURSIVE days AS (
    SELECT 0 AS n
    UNION ALL SELECT n + 1 FROM days WHERE n < 364
), slots AS (
    SELECT 0 AS k
    UNION ALL SELECT k + 1 FROM slots WHERE k < 1
), people AS (
    SELECT 1 AS uid, 1 AS gap, 1 AS pid
    UNION ALL SELECT 2, 3, 2
    UNION ALL SELECT 3, 4, 1
    UNION ALL SELECT 4, 5, 2
    UNION ALL SELECT 5, 7, 3
)
SELECT
    p.uid,
    p.pid,
    CASE MOD(d.n + p.uid + s.k, 5)
        WHEN 0 THEN 'ISSUE_CREATED'
        WHEN 1 THEN 'COMMENT_ADDED'
        WHEN 2 THEN 'ISSUE_STATUS_CHANGED'
        WHEN 3 THEN 'ISSUE_RESOLVED'
        ELSE 'ISSUE_CLOSED'
    END,
    CASE MOD(d.n + p.uid + s.k, 5)
        WHEN 0 THEN 5 WHEN 1 THEN 2 WHEN 2 THEN 2 WHEN 3 THEN 15 ELSE 5
    END,
    CONCAT('seed-activity-', p.uid, '-', d.n, '-', s.k),
    DATE_SUB(CURDATE(), INTERVAL (364 - d.n) DAY) + INTERVAL (8 + s.k * 4) HOUR
FROM people p
JOIN days d ON MOD(d.n + p.uid * 2, p.gap) = 0
JOIN slots s ON s.k < CASE WHEN MOD(d.n + p.uid, 3) = 0 THEN 1 ELSE 2 END;
