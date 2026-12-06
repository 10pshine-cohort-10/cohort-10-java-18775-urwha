-- Users who log in. A user registers with an email, a phone number, or both.
CREATE TABLE users (
    id            BIGINT IDENTITY(1,1) NOT NULL,
    first_name    NVARCHAR(50)  NOT NULL,
    last_name     NVARCHAR(50)  NOT NULL,
    email         NVARCHAR(254) NULL,
    phone         NVARCHAR(20)  NULL,
    password_hash NVARCHAR(100) NOT NULL,
    created_at    DATETIME2     NOT NULL,
    updated_at    DATETIME2     NOT NULL,
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT ck_users_email_or_phone CHECK (email IS NOT NULL OR phone IS NOT NULL)
);

-- Contacts belong to exactly one user. deleted_at is set on soft delete.
CREATE TABLE contacts (
    id         BIGINT IDENTITY(1,1) NOT NULL,
    user_id    BIGINT         NOT NULL,
    first_name NVARCHAR(50)   NOT NULL,
    last_name  NVARCHAR(50)   NULL,
    address    NVARCHAR(255)  NULL,
    notes      NVARCHAR(1000) NULL,
    deleted_at DATETIME2      NULL,
    created_at DATETIME2      NOT NULL,
    updated_at DATETIME2      NOT NULL,
    CONSTRAINT pk_contacts PRIMARY KEY (id),
    CONSTRAINT fk_contacts_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE INDEX ix_contacts_user_id ON contacts (user_id);

-- A contact's labeled email addresses
CREATE TABLE contact_emails (
    id         BIGINT IDENTITY(1,1) NOT NULL,
    contact_id BIGINT        NOT NULL,
    email      NVARCHAR(254) NOT NULL,
    label      NVARCHAR(20)  NOT NULL,
    CONSTRAINT pk_contact_emails PRIMARY KEY (id),
    CONSTRAINT fk_contact_emails_contact FOREIGN KEY (contact_id) REFERENCES contacts (id) ON DELETE CASCADE,
    CONSTRAINT ck_contact_emails_label CHECK (label IN ('WORK', 'HOME', 'PERSONAL', 'OTHER'))
);

CREATE INDEX ix_contact_emails_contact_id ON contact_emails (contact_id);

-- A contact's labeled phone numbers
CREATE TABLE contact_phones (
    id           BIGINT IDENTITY(1,1) NOT NULL,
    contact_id   BIGINT       NOT NULL,
    phone_number NVARCHAR(20) NOT NULL,
    label        NVARCHAR(20) NOT NULL,
    CONSTRAINT pk_contact_phones PRIMARY KEY (id),
    CONSTRAINT fk_contact_phones_contact FOREIGN KEY (contact_id) REFERENCES contacts (id) ON DELETE CASCADE,
    CONSTRAINT ck_contact_phones_label CHECK (label IN ('WORK', 'HOME', 'PERSONAL', 'OTHER'))
);

CREATE INDEX ix_contact_phones_contact_id ON contact_phones (contact_id);
