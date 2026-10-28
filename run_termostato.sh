#!/usr/bin/env bash
# ==============================================================================
# Script de compilación y ejecución para Termostato (DBA - Práctica 2)
# ==============================================================================

set -euo pipefail

# Colores para salida por terminal
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
CYAN='\033[0;36m'
NC='\033[0m' # No Color

# Localizar la raíz del repositorio
SOURCE="${BASH_SOURCE[0]}"
while [ -h "$SOURCE" ]; do
    DIR="$(cd -P "$(dirname "$SOURCE")" && pwd)"
    SOURCE="$(readlink "$SOURCE")"
    [[ $SOURCE != /* ]] && SOURCE="$DIR/$SOURCE"
done
CURRENT_DIR="$(cd -P "$(dirname "$SOURCE")" && pwd)"

if [ -f "$CURRENT_DIR/jade/lib/jade.jar" ]; then
    REPO_DIR="$CURRENT_DIR"
elif [ -f "$CURRENT_DIR/../jade/lib/jade.jar" ]; then
    REPO_DIR="$(cd "$CURRENT_DIR/.." && pwd)"
else
    REPO_DIR="$CURRENT_DIR"
fi

PROJECT_DIR="$REPO_DIR/P2/Termostato"
SRC_DIR="$PROJECT_DIR/src/main/java"
TARGET_CLASSES="$PROJECT_DIR/target/classes"
JADE_JAR="$REPO_DIR/jade/lib/jade.jar"

# ------------------------------------------------------------------------------
# 1. Detección de Java 21+
# ------------------------------------------------------------------------------
get_java_major_version() {
    local bin="$1"
    local ver_str
    ver_str="$("$bin" -version 2>&1 | awk -F '"' '/version/ {print $2}')"
    local major
    major="$(echo "$ver_str" | cut -d'.' -f1)"
    if [ "$major" = "1" ]; then
        major="$(echo "$ver_str" | cut -d'.' -f2)"
    fi
    echo "$major"
}

JAVA_BIN=""
JAVAC_BIN=""

# Comprobar candidatos
find_java21() {
    local candidates=()
    
    if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
        candidates+=("$JAVA_HOME/bin/java")
    fi

    if command -v java >/dev/null 2>&1; then
        candidates+=("$(command -v java)")
    fi

    # Rutas típicas en Linux/Debian/Ubuntu
    for p in /usr/lib/jvm/java-21*/bin/java /usr/lib/jvm/openjdk-21*/bin/java /usr/lib/jvm/jdk-21*/bin/java /opt/java/jdk-21*/bin/java; do
        if [ -x "$p" ]; then
            candidates+=("$p")
        fi
    done

    for cand in "${candidates[@]}"; do
        if [ -x "$cand" ]; then
            local maj
            maj="$(get_java_major_version "$cand" 2>/dev/null || echo 0)"
            if [ "$maj" -ge 21 ]; then
                JAVA_BIN="$cand"
                local cand_dir
                cand_dir="$(dirname "$cand")"
                if [ -x "$cand_dir/javac" ]; then
                    JAVAC_BIN="$cand_dir/javac"
                fi
                return 0
            fi
        fi
    done
    return 1
}

if ! find_java21; then
    echo -e "${RED}[ERROR] Se requiere Java JDK 21 o superior, pero no se encontró en el sistema.${NC}" >&2
    echo "Instálalo o define JAVA_HOME apuntando a un JDK 21+." >&2
    exit 1
fi

if [ -z "$JAVAC_BIN" ] && command -v javac >/dev/null 2>&1; then
    JAVAC_BIN="$(command -v javac)"
fi

# ------------------------------------------------------------------------------
# 2. Localizar dependencias (GSON y JADE)
# ------------------------------------------------------------------------------
if [ ! -f "$JADE_JAR" ]; then
    echo -e "${RED}[ERROR] No se encontró JADE en $JADE_JAR${NC}" >&2
    exit 1
fi

GSON_JAR=""
# Buscar en jade/lib, Termostato/lib, o ~/.m2
for candidate in \
    "$REPO_DIR/jade/lib"/gson*.jar \
    "$PROJECT_DIR/lib"/gson*.jar \
    "$HOME"/.m2/repository/com/google/code/gson/gson/*/*.jar
do
    if [ -f "$candidate" ]; then
        GSON_JAR="$candidate"
        break
    fi
done

if [ -z "$GSON_JAR" ]; then
    echo -e "${YELLOW}[INFO] Gson no encontrado localmente. Descargando gson-2.11.0.jar...${NC}"
    mkdir -p "$REPO_DIR/jade/lib"
    GSON_JAR="$REPO_DIR/jade/lib/gson-2.11.0.jar"
    GSON_URL="https://repo1.maven.org/maven2/com/google/code/gson/gson/2.11.0/gson-2.11.0.jar"
    if command -v curl >/dev/null 2>&1; then
        curl -fsSL -o "$GSON_JAR" "$GSON_URL"
    elif command -v wget >/dev/null 2>&1; then
        wget -q -O "$GSON_JAR" "$GSON_URL"
    else
        echo -e "${RED}[ERROR] Se necesita curl o wget para descargar gson.${NC}" >&2
        exit 1
    fi
fi

CLASSPATH="$TARGET_CLASSES:$JADE_JAR:$GSON_JAR"

# ------------------------------------------------------------------------------
# 3. Función de compilación
# ------------------------------------------------------------------------------
do_compile() {
    echo -e "${CYAN}[COMPILANDO] Compilando Termostato con $JAVAC_BIN...${NC}"
    mkdir -p "$TARGET_CLASSES"
    
    # Si existe mvn, podemos usarlo si se prefiere, pero javac directo es instantáneo
    # y no requiere tener maven instalado en el sistema.
    local CP_COMPILE="$JADE_JAR:$GSON_JAR"
    mapfile -t JAVA_FILES < <(find "$SRC_DIR" -name "*.java")
    
    if [ ${#JAVA_FILES[@]} -eq 0 ]; then
        echo -e "${RED}[ERROR] No se encontraron archivos .java en $SRC_DIR${NC}" >&2
        exit 1
    fi
    
    "$JAVAC_BIN" \
        -cp "$CP_COMPILE" \
        -d "$TARGET_CLASSES" \
        -encoding UTF-8 \
        "${JAVA_FILES[@]}"
    
    echo -e "${GREEN}[OK] Compilación exitosa en $TARGET_CLASSES${NC}"
}

needs_compilation() {
    local main_class="$TARGET_CLASSES/com/mycompany/termostato/Termostato.class"
    if [ ! -f "$main_class" ]; then
        return 0 # Falta compilar
    fi
    
    # Comprobar si algún fichero .java es más reciente que el .class
    local newer_files
    newer_files="$(find "$SRC_DIR" -name "*.java" -newer "$main_class" | wc -l)"
    if [ "$newer_files" -gt 0 ]; then
        return 0 # Hay cambios sin compilar
    fi
    
    return 1 # Ya está compilado y al día
}

# ------------------------------------------------------------------------------
# 4. Procesamiento de argumentos
# ------------------------------------------------------------------------------
FORCE_COMPILE=false
ONLY_COMPILE=false
APP_ARGS=()

while [[ $# -gt 0 ]]; do
    case "$1" in
        -c|--compile)
            FORCE_COMPILE=true
            shift
            ;;
        --only-compile)
            ONLY_COMPILE=true
            shift
            ;;
        --clean)
            echo -e "${YELLOW}[CLEAN] Limpiando clases compiladas...${NC}"
            rm -rf "$TARGET_CLASSES"
            echo -e "${GREEN}[OK] Directorio de clases limpiado.${NC}"
            exit 0
            ;;
        -h|--help)
            echo "Uso: $0 [opciones] [-- argumentos_para_la_app]"
            echo ""
            echo "Opciones:"
            echo "  -c, --compile       Fuerza la recompilación antes de ejecutar."
            echo "  --only-compile      Solo compila el proyecto sin ejecutarlo."
            echo "  --clean             Elimina las clases compiladas."
            echo "  -h, --help          Muestra esta ayuda."
            exit 0
            ;;
        --)
            shift
            APP_ARGS+=("$@")
            break
            ;;
        *)
            APP_ARGS+=("$1")
            shift
            ;;
    esac
done

# ------------------------------------------------------------------------------
# 5. Compilar si es necesario o si fue solicitado
# ------------------------------------------------------------------------------
if [ "$FORCE_COMPILE" = true ] || needs_compilation; then
    do_compile
else
    echo -e "${GREEN}[OK] Termostato ya está compilado y actualizado.${NC}"
fi

if [ "$ONLY_COMPILE" = true ]; then
    exit 0
fi

# ------------------------------------------------------------------------------
# 6. Ejecución
# ------------------------------------------------------------------------------
# Comprobación del archivo .env en P2
if [ ! -f "$REPO_DIR/P2/.env" ]; then
    echo -e "${YELLOW}[AVISO] No se encontró $REPO_DIR/P2/.env.${NC}"
    echo -e "${YELLOW}        Asegúrate de crearlo a partir de P2/.env.example si vas a conectar a DBA Lab.${NC}"
fi

echo -e "${BLUE}[EJECUTANDO] Iniciando com.mycompany.termostato.Termostato con Java: $JAVA_BIN...${NC}"
echo "----------------------------------------------------------------------"

# Nos posicionamos en P2/Termostato (donde DBALabClient encuentra ../.env y quedan los ficheros JADE)
cd "$PROJECT_DIR"

exec "$JAVA_BIN" \
    -cp "$CLASSPATH" \
    com.mycompany.termostato.Termostato \
    "${APP_ARGS[@]}"
