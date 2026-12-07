CREATE TABLE IF NOT EXISTS eventos (
    id UUID PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    starts_at TIMESTAMP WITH TIME ZONE NOT NULL,
    venue_id VARCHAR(40) NOT NULL,
    requested_capacity INTEGER NOT NULL,
    venue_capacity INTEGER NOT NULL,
    CHECK (venue_capacity > 0),
    CHECK (requested_capacity BETWEEN 1 AND venue_capacity)
);
