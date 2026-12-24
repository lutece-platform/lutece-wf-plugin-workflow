-- liquibase formatted sql
-- changeset workflow:update_db_workflow-7.0.2-7.1.0.sql dbms:mariadb,mysql
-- preconditions onFail:MARK_RAN onError:WARN
-- comment: assignment task, the subject and the message (HTML) accept what the configuration form allows
ALTER TABLE workflow_task_assignment_cf MODIFY COLUMN subject VARCHAR(255) DEFAULT NULL;
ALTER TABLE workflow_task_assignment_cf MODIFY COLUMN message LONG VARCHAR DEFAULT NULL;

-- changeset workflow:update_db_workflow-7.0.2-7.1.0.sql-postgresql dbms:postgresql
-- preconditions onFail:MARK_RAN onError:WARN
-- PostgreSQL twin of the block above (ALTER TABLE ... MODIFY is MySQL / MariaDB only)
-- comment: assignment task, the subject and the message (HTML) accept what the configuration form allows
ALTER TABLE workflow_task_assignment_cf ALTER COLUMN subject TYPE VARCHAR(255), ALTER COLUMN subject DROP DEFAULT, ALTER COLUMN subject DROP NOT NULL;
ALTER TABLE workflow_task_assignment_cf ALTER COLUMN message TYPE TEXT, ALTER COLUMN message DROP DEFAULT, ALTER COLUMN message DROP NOT NULL;

-- changeset workflow:update_db_workflow-7.0.2-7.1.0.sql-hsqldb dbms:hsqldb
-- preconditions onFail:MARK_RAN onError:WARN
-- HSQLDB twin of the MySQL / MariaDB block (ALTER TABLE ... MODIFY is MySQL / MariaDB only)
-- comment: assignment task, the subject and the message (HTML) accept what the configuration form allows
ALTER TABLE workflow_task_assignment_cf ALTER COLUMN subject SET DATA TYPE VARCHAR(255);
ALTER TABLE workflow_task_assignment_cf ALTER COLUMN subject DROP DEFAULT;
ALTER TABLE workflow_task_assignment_cf ALTER COLUMN subject SET NULL;
ALTER TABLE workflow_task_assignment_cf ALTER COLUMN message SET DATA TYPE LONGVARCHAR;
ALTER TABLE workflow_task_assignment_cf ALTER COLUMN message DROP DEFAULT;
ALTER TABLE workflow_task_assignment_cf ALTER COLUMN message SET NULL;

-- changeset workflow:update_db_workflow-7.0.2-7.1.0.sql-lock-date dbms:mariadb,mysql
-- preconditions onFail:MARK_RAN onError:WARN
-- precondition-sql-check expectedResult:1 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = database() AND LOWER(table_name) = 'workflow_resource_workflow' AND LOWER(column_name) = 'lock_date' AND is_nullable = 'NO'
-- comment: with explicit_defaults_for_timestamp=OFF (default before MariaDB 10.10), lock_date was created NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(): every created or updated resource was seen as claimed by an action
ALTER TABLE workflow_resource_workflow MODIFY COLUMN lock_date TIMESTAMP NULL DEFAULT NULL;
UPDATE workflow_resource_workflow SET lock_date = NULL;
