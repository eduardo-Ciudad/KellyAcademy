ALTER TABLE usuarios
    ADD COLUMN google_sub VARCHAR(255);

ALTER TABLE usuarios
    ADD CONSTRAINT uk_usuarios_google_sub UNIQUE (google_sub);