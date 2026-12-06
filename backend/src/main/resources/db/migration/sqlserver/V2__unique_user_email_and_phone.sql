-- Email and phone are each unique, but optional.
-- A plain UNIQUE constraint in SQL Server allows only ONE NULL, so filtered indexes are used.
CREATE UNIQUE INDEX ux_users_email ON users (email) WHERE email IS NOT NULL;
CREATE UNIQUE INDEX ux_users_phone ON users (phone) WHERE phone IS NOT NULL;
