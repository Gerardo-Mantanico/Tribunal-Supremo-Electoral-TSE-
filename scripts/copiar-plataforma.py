#!/usr/bin/env python3
"""Copia el código técnico común (seguridad, trazas, mensajería, clientes HTTP) a cada servicio.

Los servicios no comparten una librería a propósito (ADR-01): cada uno compila y se despliega solo. La copia de
referencia está en el monolito y en empadronamiento-service (clientes HTTP). Uso: scripts/copiar-plataforma.py
"""
import pathlib
import shutil

ROOT = pathlib.Path(__file__).resolve().parent.parent
MONOLITH = (ROOT / "GT/src/main/java/TSE/GT/platform", "TSE.GT.platform")
ROLL = (ROOT / "empadronamiento-service/src/main/java/TSE/empadronamiento/platform", "TSE.empadronamiento.platform")
COMMON = ["messaging", "shared/trace", "shared/openapi", "shared/security", "shared/testing", "shared/web",
          "shared/config/ApiExceptionHandler.java", "shared/config/JwtAuthenticationFilter.java",
          "shared/config/SecurityConfiguration.java"]
CLIENTS = ["client"]


def copy(source, service, names):
    origin, origin_package = source
    target_package = f"TSE.{service}.platform"
    target = ROOT / f"{service}-service/src/main/java/TSE/{service}/platform"
    for name in names:
        path = origin / name
        for file in ([path] if path.is_file() else sorted(path.rglob("*.java"))):
            destination = target / file.relative_to(origin)
            destination.parent.mkdir(parents=True, exist_ok=True)
            destination.write_text(file.read_text().replace(origin_package, target_package))


for name in ("empadronamiento", "votacion", "notificaciones"):
    copy(MONOLITH, name, COMMON)
    resources = ROOT / f"{name}-service/src/main/resources/db/migration"
    resources.mkdir(parents=True, exist_ok=True)
    shutil.copy(ROOT / "GT/src/main/resources/db/migration/messaging/V1__create_messaging.sql",
                resources / "V0__messaging.sql")
copy(ROLL, "votacion", CLIENTS)
