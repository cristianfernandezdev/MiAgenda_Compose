# Imagen de la API REST de MiAgenda: PHP 8 + Apache con la extensión pdo_mysql.
FROM php:8.3-apache

RUN docker-php-ext-install pdo_mysql

# La API queda en http://<host>/miagenda-api/index.php, la misma ruta que usa la app.
COPY miagenda-api/ /var/www/html/miagenda-api/
