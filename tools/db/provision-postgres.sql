DO $provisioning$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'egfs_erp') THEN
        CREATE ROLE egfs_erp LOGIN PASSWORD :'EGFS_PASSWORD';
    ELSE
        ALTER ROLE egfs_erp WITH LOGIN PASSWORD :'EGFS_PASSWORD';
    END IF;
END
$provisioning$;

SELECT 'CREATE DATABASE egfs_erp OWNER egfs_erp'
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'egfs_erp') \gexec

ALTER DATABASE egfs_erp OWNER TO egfs_erp;
GRANT ALL PRIVILEGES ON DATABASE egfs_erp TO egfs_erp;
