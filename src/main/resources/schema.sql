CREATE TABLE IF NOT EXISTS account (
 id varchar(64) PRIMARY KEY, cents bigint NOT NULL CHECK(cents >= 0)
);
CREATE TABLE IF NOT EXISTS transfer (
 id varchar(64) PRIMARY KEY, debit varchar(64) NOT NULL REFERENCES account,
 credit varchar(64) NOT NULL REFERENCES account, cents bigint NOT NULL CHECK(cents>0),
 published boolean NOT NULL DEFAULT false, CHECK(debit <> credit)
);
CREATE INDEX IF NOT EXISTS transfer_dispatch ON transfer(published,id);
