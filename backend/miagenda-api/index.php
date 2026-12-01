<?php
declare(strict_types=1);
// API REST para PHP 8 y MariaDB (XAMPP / LLXAMP).
// Compatible tanto con PDO MySQL como con MySQLi nativo.
header('Content-Type: application/json; charset=utf-8');
header('Cache-Control: no-store');

function respuesta(int $codigo, $datos = null): void {
    http_response_code($codigo);
    if ($datos !== null) echo json_encode($datos, JSON_UNESCAPED_UNICODE | JSON_THROW_ON_ERROR);
    exit;
}

function normalizar(array $fila): array {
    $fila['favorito'] = (bool) $fila['favorito'];
    return $fila;
}

class SimpleDb {
    private ?PDO $pdo = null;
    private ?mysqli $mysqli = null;

    public function __construct(array $config) {
        if (extension_loaded('pdo_mysql')) {
            $this->pdo = new PDO(
                'mysql:host='.$config['host'].';port='.$config['port'].';dbname='.$config['database'].';charset=utf8mb4',
                $config['user'], $config['password'],
                [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION, PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
                 PDO::ATTR_EMULATE_PREPARES => false, PDO::ATTR_TIMEOUT => 5]
            );
        } else {
            mysqli_report(MYSQLI_REPORT_ERROR | MYSQLI_REPORT_STRICT);
            $this->mysqli = new mysqli($config['host'], $config['user'], $config['password'], $config['database'], (int)$config['port']);
            $this->mysqli->set_charset('utf8mb4');
        }
    }

    public function queryAll(string $sql, array $params = []): array {
        if ($this->pdo) {
            $stmt = $this->pdo->prepare($sql);
            $stmt->execute($params);
            return $stmt->fetchAll();
        }
        $stmt = $this->mysqli->prepare($sql);
        if ($params) $stmt->execute($params); else $stmt->execute();
        return $stmt->get_result()->fetch_all(MYSQLI_ASSOC);
    }

    public function queryOne(string $sql, array $params = []): ?array {
        if ($this->pdo) {
            $stmt = $this->pdo->prepare($sql);
            $stmt->execute($params);
            $res = $stmt->fetch();
            return $res === false ? null : $res;
        }
        $stmt = $this->mysqli->prepare($sql);
        if ($params) $stmt->execute($params); else $stmt->execute();
        $res = $stmt->get_result()->fetch_assoc();
        return $res ?: null;
    }

    public function execute(string $sql, array $params = []): int {
        if ($this->pdo) {
            $stmt = $this->pdo->prepare($sql);
            $stmt->execute($params);
            return $stmt->rowCount();
        }
        $stmt = $this->mysqli->prepare($sql);
        if ($params) $stmt->execute($params); else $stmt->execute();
        return $stmt->affected_rows;
    }

    public function beginTransaction(): void {
        if ($this->pdo) $this->pdo->beginTransaction(); else $this->mysqli->begin_transaction();
    }

    public function commit(): void {
        if ($this->pdo) $this->pdo->commit(); else $this->mysqli->commit();
    }

    public function rollback(): void {
        if ($this->pdo) $this->pdo->rollBack(); else $this->mysqli->rollback();
    }
}

function leerContacto(SimpleDb $db, string $id): ?array {
    $fila = $db->queryOne('SELECT id,nombre,telefono,email,categoria,favorito,notas FROM contactos WHERE id = ?', [$id]);
    return $fila === null ? null : normalizar($fila);
}

function uuid(): string {
    $b = random_bytes(16);
    $b[6] = chr((ord($b[6]) & 0x0f) | 0x40);
    $b[8] = chr((ord($b[8]) & 0x3f) | 0x80);
    $h = bin2hex($b);
    return substr($h, 0, 8).'-'.substr($h, 8, 4).'-'.substr($h, 12, 4).'-'.substr($h, 16, 4).'-'.substr($h, 20);
}

function datosValidados(): array {
    $raw = file_get_contents('php://input');
    if (strlen($raw) > 32768) respuesta(400, ['error' => 'Cuerpo demasiado grande']);
    try { $objeto = json_decode($raw, false, 32, JSON_THROW_ON_ERROR); }
    catch (JsonException $e) { respuesta(400, ['error' => 'JSON inválido']); }
    if (!is_object($objeto)) respuesta(400, ['error' => 'Se esperaba un objeto JSON']);
    $datos = (array) $objeto;
    foreach (['nombre','telefono','categoria','email','notas'] as $campo) {
        if (isset($datos[$campo]) && !is_string($datos[$campo])) respuesta(400, ['error' => 'Tipo inválido: '.$campo]);
    }
    $nombre = trim($datos['nombre'] ?? '');
    $telefono = trim($datos['telefono'] ?? '');
    $categoria = trim($datos['categoria'] ?? 'Otros');
    $email = trim($datos['email'] ?? '') ?: null;
    $notas = trim($datos['notas'] ?? '') ?: null;
    $favorito = $datos['favorito'] ?? false;
    $longitud = preg_match_all('/./us', $nombre);
    if ($nombre === '' || $longitud === false || $longitud > 100 || !preg_match('/^[0-9]{9}$/D', $telefono))
        respuesta(400, ['error' => 'Nombre obligatorio (máx. 100) y teléfono de 9 dígitos']);
    if ($email !== null && (strlen($email) > 254 || !filter_var($email, FILTER_VALIDATE_EMAIL)))
        respuesta(400, ['error' => 'Email inválido']);
    if (!in_array($categoria, ['Otros','Familia','Amigos','Trabajo'], true) || !is_bool($favorito))
        respuesta(400, ['error' => 'Categoría o favorito inválido']);
    if ($notas !== null && preg_match_all('/./us', $notas) > 5000)
        respuesta(400, ['error' => 'Notas demasiado largas']);
    return [$nombre, $telefono, $email, $categoria, (int)$favorito, $notas];
}

try {
    $config = require __DIR__.'/config.php';
    if (!hash_equals($config['api_key'], $_SERVER['HTTP_X_API_KEY'] ?? ''))
        respuesta(401, ['error' => 'No autorizado']);
    $ruta = trim($_SERVER['PATH_INFO'] ?? '', '/');
    if (!preg_match('#^contactos(?:/([a-f0-9-]{36}))?$#D', $ruta, $coincidencia))
        respuesta(404, ['error' => 'Ruta no encontrada']);
    $id = $coincidencia[1] ?? null;
    $metodo = $_SERVER['REQUEST_METHOD'];
    if (!(($metodo === 'GET') || ($metodo === 'POST' && $id === null) ||
          (in_array($metodo, ['PUT','DELETE'], true) && $id !== null)))
        respuesta(405, ['error' => 'Método no permitido']);
    $valores = in_array($metodo, ['POST','PUT'], true) ? datosValidados() : null;
    $db = new SimpleDb($config);

    if ($metodo === 'GET' && $id === null) {
        $q = $_GET['q'] ?? '';
        if (!is_string($q)) respuesta(400, ['error' => 'Búsqueda inválida']);
        $filas = $db->queryAll('SELECT id,nombre,telefono,email,categoria,favorito,notas FROM contactos WHERE LOCATE(?,nombre) > 0 ORDER BY nombre,id', [trim($q)]);
        respuesta(200, array_map('normalizar', $filas));
    }
    if ($metodo === 'GET') {
        $contacto = leerContacto($db, $id);
        if ($contacto === null) respuesta(404, ['error' => 'No existe']);
        respuesta(200, $contacto);
    }
    if ($metodo === 'POST') {
        $id = uuid();
        $db->execute('INSERT INTO contactos (nombre,telefono,email,categoria,favorito,notas,id) VALUES (?,?,?,?,?,?,?)', array_merge($valores, [$id]));
        respuesta(201, leerContacto($db, $id));
    }
    if ($metodo === 'PUT') {
        $db->beginTransaction();
        $existe = $db->queryOne('SELECT id FROM contactos WHERE id = ? FOR UPDATE', [$id]);
        if ($existe === null) {
            $db->rollback();
            respuesta(404, ['error' => 'No existe']);
        }
        $db->execute('UPDATE contactos SET nombre=?,telefono=?,email=?,categoria=?,favorito=?,notas=? WHERE id=?', array_merge($valores, [$id]));
        $contacto = leerContacto($db, $id);
        $db->commit();
        respuesta(200, $contacto);
    }
    if ($metodo === 'DELETE') {
        $afectados = $db->execute('DELETE FROM contactos WHERE id = ?', [$id]);
        if ($afectados === 0) respuesta(404, ['error' => 'No existe']);
        respuesta(204);
    }
} catch (Throwable $e) {
    error_log('MiAgenda API: '.$e->getMessage());
    respuesta(500, ['error' => 'Error de persistencia. Revisa MariaDB y config.php.']);
}
