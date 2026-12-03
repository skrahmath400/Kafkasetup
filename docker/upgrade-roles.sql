-- Run once on a database created before roles came from the role master.
-- The old check rule allows only fixed role names, and Hibernate's ddl-auto never removes it.
alter table testing.test_user drop constraint if exists test_user_role_check;
