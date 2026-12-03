#!/usr/bin/env bash
# Decide si un cambio toca código (specs/nv-95). Lee rutas por stdin, una por línea, e imprime
# codigo=true o codigo=false. Solo documentación da false; ante la duda, true: sin rutas, o con
# cualquier ruta que no sea claramente documentación, corren todos los jobs.
#   uso: git diff --name-only HEAD^1 HEAD | bash scripts/ci/cambios.sh
set -uo pipefail

seen=false
while IFS= read -r path || [[ -n "${path:-}" ]]; do
	path="${path%$'\r'}"
	[[ -n "$path" ]] || continue
	seen=true
	case "$path" in
		.github/* | .semgrep/* | scripts/* | gradle/* | app/*)
			echo "codigo=true"
			exit 0
			;;
		docs/* | specs/* | .specify/* | .claude/*) ;;
		*.md) ;;
		*)
			echo "codigo=true"
			exit 0
			;;
	esac
done

if [[ "$seen" == "true" ]]; then
	echo "codigo=false"
else
	echo "codigo=true"
fi
