CREATE TABLE IF NOT EXISTS task
(
    id          serial PRIMARY KEY,
    title       varchar(100) NOT NULL,
    description text         NULL,
    status      varchar(15)  NOT NULL,
    created_at  timestamp    NOT NULL,
    updated_at  timestamp
);

CREATE INDEX idx_task_created_at_desc ON task (created_at DESC);
CREATE INDEX idx_task_status ON task (status);
