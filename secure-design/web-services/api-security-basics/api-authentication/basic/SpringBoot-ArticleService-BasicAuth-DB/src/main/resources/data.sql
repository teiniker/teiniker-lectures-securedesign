-- Articles
INSERT INTO article (description, price) VALUES ('Design Patterns', 4295);
INSERT INTO article (description, price) VALUES ('Effective Java', 3336);

-- User credentials: the passwords are stored as BCrypt hashes
INSERT INTO user_account (username, password, role)

VALUES ('burns',
        '$2a$10$VklAal7VhCAQckGzQbM0B.qtXg/JUfLDOahUbpiFeBfkXGnqAIcNK',
        'ADMIN');

INSERT INTO user_account (username, password, role)
VALUES ('homer',
        '$2a$10$1gq03fpAuLWY.tEoXGow..lQaFdNk67yLs7qtHyLZkBpFqnAMPi9i',
        'USER');
