-- liquibase formatted sql
--
-- Brings a database of the released 7.1.0 to 7.1.1. These changes were first written in update_db_workflow-7.0.2-7.1.0.sql, after
-- 7.1.0 was built: a database already at 7.1.0 never runs a script whose target is 7.1.0. Each changeset is guarded on the state of the
-- schema: a database that already has the change marks it as ran.
--
-- changeset workflow:update_db_workflow-7.1.0-7.1.1.sql-lock-date dbms:mariadb,mysql
-- preconditions onFail:MARK_RAN onError:HALT
-- precondition-sql-check expectedResult:1 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = database() AND LOWER(table_name) = 'workflow_resource_workflow' AND LOWER(column_name) = 'lock_date' AND is_nullable = 'NO'
-- comment: formerly update_db_workflow-7.0.2-7.1.0.sql-lock-date. With explicit_defaults_for_timestamp=OFF (default before MariaDB 10.10), lock_date was created NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(): every created or updated resource was seen as claimed by an action
-- comment: on MariaDB / MySQL the ALTER is committed at once. If a start is stopped between the two statements, the guard is false afterwards and the UPDATE would never run: with no action in progress, run UPDATE workflow_resource_workflow SET lock_date = NULL by hand, then declare the block resolved as the README of plugin-liquibase says
ALTER TABLE workflow_resource_workflow MODIFY COLUMN lock_date TIMESTAMP NULL DEFAULT NULL;
UPDATE workflow_resource_workflow SET lock_date = NULL;

-- changeset workflow:update_db_workflow-7.1.0-7.1.1.sql-postgresql dbms:postgresql
-- preconditions onFail:MARK_RAN onError:WARN
-- precondition-sql-check expectedResult:1 SELECT CASE WHEN COUNT(*) > 0 THEN 1 ELSE 0 END FROM information_schema.columns WHERE table_schema = current_schema() AND table_name = 'workflow_task_assignment_cf' AND ( ( column_name = 'subject' AND character_maximum_length < 255 ) OR ( column_name = 'message' AND data_type <> 'text' ) )
-- comment: guarded copy of update_db_workflow-7.0.2-7.1.0.sql-postgresql, which stays in its script and which the released 7.1.0 did not have: with liquibase.failOnError=false, a PostgreSQL database went from 7.0.2 to 7.1.0 without this change
ALTER TABLE workflow_task_assignment_cf ALTER COLUMN subject TYPE VARCHAR(255), ALTER COLUMN subject DROP DEFAULT, ALTER COLUMN subject DROP NOT NULL;
ALTER TABLE workflow_task_assignment_cf ALTER COLUMN message TYPE TEXT, ALTER COLUMN message DROP DEFAULT, ALTER COLUMN message DROP NOT NULL;
