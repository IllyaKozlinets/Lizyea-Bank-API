CREATE TABLE users (
    id       BINARY(16)   NOT NULL PRIMARY KEY,
    email    VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role     VARCHAR(50)  NOT NULL
);

CREATE TABLE `account` (
    id       BINARY(16)     NOT NULL PRIMARY KEY,
    user_id  BINARY(16)     NOT NULL,
    balance  DECIMAL(19, 2) NOT NULL,
    currency VARCHAR(3)     NOT NULL,
    CONSTRAINT fk_account_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE `transaction` (
    id              BINARY(16)     NOT NULL PRIMARY KEY,
    from_account_id BINARY(16)     NOT NULL,
    to_account_id   BINARY(16)     NOT NULL,
    amount          DECIMAL(19, 2) NOT NULL,
    status          VARCHAR(20)    NOT NULL,
    created_at      DATETIME(6)    NOT NULL
);