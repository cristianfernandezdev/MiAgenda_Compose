#!/usr/bin/env bash
# Pruebas de la API REST de MiAgenda: crear y eliminar un contacto.
# Se ejecutan contra la API real (PHP + MariaDB) levantada con docker compose:
#   docker compose run --rm api-tests
# Sale con código 1 si falla alguna comprobación, para que la integración continua se ponga en rojo.
set -uo pipefail

API_URL="${API_URL:-http://localhost:8080/miagenda-api/index.php}"
API_KEY="${API_KEY:-miagenda-clase-local-2026}"

pasadas=0
fallidas=0
CODIGO=""
CUERPO=""

ok()    { echo "  ✔ $1"; pasadas=$((pasadas + 1)); }
fallo() { echo "  ✘ $1"; fallidas=$((fallidas + 1)); }

# Comprueba que dos valores son iguales: comprobar "descripción" "esperado" "obtenido"
comprobar() {
    if [[ "$2" == "$3" ]]; then ok "$1"; else fallo "$1 (esperado: '$2', obtenido: '$3')"; fi
}

# Hace una petición y deja el código HTTP en CODIGO y la respuesta en CUERPO.
# Uso: peticion METODO RUTA [JSON] ; con SIN_CLAVE=1 no envía la x-api-key.
peticion() {
    local metodo="$1" ruta="$2" datos="${3:-}"
    local args=(-s -o /tmp/respuesta -w "%{http_code}" -X "$metodo" -H "Accept: application/json")
    if [[ "${SIN_CLAVE:-0}" != "1" ]]; then args+=(-H "x-api-key: $API_KEY"); fi
    if [[ -n "$datos" ]]; then args+=(-H "Content-Type: application/json; charset=UTF-8" --data "$datos"); fi
    # curl no crea el fichero si la respuesta no tiene cuerpo (204): se borra antes para no leer uno viejo
    rm -f /tmp/respuesta
    CODIGO=$(curl "${args[@]}" "$API_URL$ruta")
    CUERPO=$(cat /tmp/respuesta 2>/dev/null || true)
}

echo "Esperando a la API en $API_URL ..."
for _ in $(seq 1 60); do
    peticion GET "/contactos"
    [[ "$CODIGO" == "200" ]] && break
    sleep 2
done
if [[ "$CODIGO" != "200" ]]; then
    echo "La API no responde (último código: $CODIGO, respuesta: $CUERPO)"
    exit 1
fi

# Nombre único para que la prueba no choque con datos que ya existan
NOMBRE="Contacto CI $(date +%s)-$RANDOM"

echo
echo "Seguridad"
SIN_CLAVE=1 peticion GET "/contactos"
comprobar "Sin x-api-key la API responde 401" "401" "$CODIGO"

echo
echo "Crear un contacto"
peticion POST "/contactos" "{\"nombre\":\"$NOMBRE\",\"telefono\":\"600111222\",\"email\":\"ci@miagenda.test\",\"categoria\":\"Trabajo\",\"favorito\":true,\"notas\":\"Creado por la integración continua\"}"
comprobar "POST /contactos responde 201" "201" "$CODIGO"
ID=$(echo "$CUERPO" | jq -r '.id // empty')
if [[ "$ID" =~ ^[a-f0-9]{8}-[a-f0-9]{4}-4[a-f0-9]{3}-[89ab][a-f0-9]{3}-[a-f0-9]{12}$ ]]; then
    ok "El servidor asigna un id UUID ($ID)"
else
    fallo "El servidor asigna un id UUID (obtenido: '$ID')"
    echo "Respuesta: $CUERPO"
    echo; echo "Resultado: $pasadas pasadas, $fallidas fallidas"
    exit 1
fi
comprobar "Devuelve el nombre enviado" "$NOMBRE" "$(echo "$CUERPO" | jq -r '.nombre')"
comprobar "Devuelve favorito como booleano" "true" "$(echo "$CUERPO" | jq -r '.favorito')"

peticion GET "/contactos/$ID"
comprobar "GET /contactos/{id} encuentra el contacto creado" "200" "$CODIGO"
comprobar "El contacto guardado tiene el teléfono enviado" "600111222" "$(echo "$CUERPO" | jq -r '.telefono')"

peticion GET "/contactos?q=$(jq -rn --arg v "$NOMBRE" '$v|@uri')"
comprobar "La búsqueda por nombre devuelve el contacto" "$ID" "$(echo "$CUERPO" | jq -r '.[0].id // empty')"

peticion POST "/contactos" "{\"nombre\":\"$NOMBRE inválido\",\"telefono\":\"123\",\"categoria\":\"Otros\",\"favorito\":false}"
comprobar "No crea un contacto con teléfono inválido (400)" "400" "$CODIGO"
peticion GET "/contactos?q=$(jq -rn --arg v "$NOMBRE inválido" '$v|@uri')"
comprobar "El contacto inválido no se ha guardado" "0" "$(echo "$CUERPO" | jq 'length')"

echo
echo "Eliminar un contacto"
peticion DELETE "/contactos/$ID"
comprobar "DELETE /contactos/{id} responde 204" "204" "$CODIGO"

peticion GET "/contactos/$ID"
comprobar "Después de eliminarlo, GET /contactos/{id} responde 404" "404" "$CODIGO"

peticion GET "/contactos?q=$(jq -rn --arg v "$NOMBRE" '$v|@uri')"
comprobar "Ya no aparece en la búsqueda" "0" "$(echo "$CUERPO" | jq 'length')"

peticion DELETE "/contactos/$ID"
comprobar "Eliminar otra vez el mismo contacto responde 404" "404" "$CODIGO"

echo
echo "Resultado: $pasadas pasadas, $fallidas fallidas"
[[ "$fallidas" -eq 0 ]]
