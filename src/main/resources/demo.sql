INSERT INTO account (id,cents) SELECT 'buyer',10000 WHERE NOT EXISTS (SELECT 1 FROM account WHERE id='buyer');
INSERT INTO account (id,cents) SELECT 'merchant',0 WHERE NOT EXISTS (SELECT 1 FROM account WHERE id='merchant');
