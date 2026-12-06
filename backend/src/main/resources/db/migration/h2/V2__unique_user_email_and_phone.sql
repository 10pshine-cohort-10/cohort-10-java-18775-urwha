-- H2 (tests only) equivalent of the SQL Server filtered unique indexes:
-- unique values, any number of NULLs.
CREATE UNIQUE NULLS DISTINCT INDEX ux_users_email ON users (email);
CREATE UNIQUE NULLS DISTINCT INDEX ux_users_phone ON users (phone);
