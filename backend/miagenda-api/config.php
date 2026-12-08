<?php
// Configuración de laboratorio. Las credenciales de MariaDB nunca van en el APK.
// En local (XAMPP) se usan los valores por defecto; en Docker y en la integración
// continua se sobrescriben con variables de entorno (ver docker-compose.yml).
return [
    'host' => getenv('DB_HOST') ?: '127.0.0.1',
    'port' => (int) (getenv('DB_PORT') ?: 13306),
    'database' => getenv('DB_NAME') ?: 'miagenda',
    'user' => getenv('DB_USER') ?: 'root',
    'password' => getenv('DB_PASSWORD') ?: 'root',
    'api_key' => getenv('API_KEY') ?: 'miagenda-clase-local-2026',
];
