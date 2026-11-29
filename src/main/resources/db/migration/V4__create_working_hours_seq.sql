-- Crear secuencia para working_hours
CREATE SEQUENCE IF NOT EXISTS working_hours_seq
    START WITH 1
    INCREMENT BY 50
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;
