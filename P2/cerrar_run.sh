#!/usr/bin/env bash
# ==============================================================================
# Script para cerrar manualmente un run activo en DBA Lab (DBA - Práctica 2)
# Uso: ./cerrar_run.sh [runId]
# ==============================================================================

set -euo pipefail

RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
CYAN='\033[0;36m'
NC='\033[0m'

SCRIPT_DIR="$(cd -P "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# Buscar archivo .env
ENV_FILE=""
for candidato in "$SCRIPT_DIR/.env" "$SCRIPT_DIR/Practica2Modular/.env" "$SCRIPT_DIR/../.env"; do
    if [ -f "$candidato" ]; then
        ENV_FILE="$candidato"
        break
    fi
done

if [ -z "$ENV_FILE" ]; then
    echo -e "${RED}[ERROR] No se encontró el archivo .env en P2/.${NC}" >&2
    exit 1
fi

leer_env() {
    local clave="$1"
    local valor
    valor="$(grep -E "^[[:space:]]*${clave}=" "$ENV_FILE" | tail -n 1 | cut -d'=' -f2-)"
    valor="$(echo "$valor" | sed -e 's/^[[:space:]]*//' -e 's/[[:space:]]*$//' -e 's/^"//' -e 's/"$//' -e "s/^'//" -e "s/'$//")"
    echo "$valor"
}

DBA_LAB_URL="$(leer_env "DBA_LAB_URL")"
DBA_TOKEN="$(leer_env "DBA_TOKEN")"

if [ -z "$DBA_LAB_URL" ] || [ -z "$DBA_TOKEN" ]; then
    echo -e "${RED}[ERROR] Faltan DBA_LAB_URL o DBA_TOKEN en $ENV_FILE.${NC}" >&2
    exit 1
fi

# Normalizar URL para que termine en /api/v1
BASE_URL="${DBA_LAB_URL%/}"
if [[ "$BASE_URL" == */api/v1 ]]; then
    API_URL="$BASE_URL"
else
    API_URL="$BASE_URL/api/v1"
fi

RUN_ID="${1:-}"
if [ -z "$RUN_ID" ]; then
    read -r -p "Introduce el runId a cerrar: " RUN_ID
    RUN_ID="$(echo "$RUN_ID" | tr -d '[:space:]')"
fi

if [ -z "$RUN_ID" ]; then
    echo -e "${RED}[ERROR] El runId no puede estar vacío.${NC}" >&2
    exit 1
fi

if ! command -v curl >/dev/null 2>&1; then
    echo -e "${RED}[ERROR] Se necesita 'curl' instalado para ejecutar la petición.${NC}" >&2
    exit 1
fi

echo -e "${CYAN}[INFO] Cerrando run $RUN_ID en $API_URL...${NC}"

RESPUESTA="$(curl -sS -w "\n%{http_code}" -X POST \
    -H "Authorization: Bearer $DBA_TOKEN" \
    "$API_URL/runs/$RUN_ID/close")"

HTTP_CODE="$(echo "$RESPUESTA" | tail -n 1)"
BODY="$(echo "$RESPUESTA" | sed '$d')"

if [ "$HTTP_CODE" = "200" ] || [ "$HTTP_CODE" = "201" ]; then
    echo -e "${GREEN}[OK] Run $RUN_ID cerrado correctamente (HTTP $HTTP_CODE).${NC}"
    echo "$BODY"
else
    echo -e "${YELLOW}[AVISO] Respuesta del servidor (HTTP $HTTP_CODE):${NC}" >&2
    echo "$BODY" >&2
    exit 1
fi
