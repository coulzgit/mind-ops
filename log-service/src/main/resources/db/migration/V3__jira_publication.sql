CREATE TABLE jira_publications (
    instance_host VARCHAR(255) NOT NULL,
    project_key VARCHAR(64) NOT NULL,
    event_id UUID NOT NULL,
    marker VARCHAR(64) NOT NULL UNIQUE,
    issue_key VARCHAR(128),
    PRIMARY KEY (instance_host, project_key, event_id)
);
