"""Notification microservice - entry point.

Run:  uvicorn app.main:app --port 8084
  or: python -m app.main
Second instance (Windows PowerShell):  $env:PORT=8094; python -m app.main
Second instance (Linux / macOS):       PORT=8094 python -m app.main
"""
import os
from contextlib import asynccontextmanager

from fastapi import FastAPI

from app.routers import notification

# Port lu depuis une variable d'environnement -> plusieurs instances possibles
PORT = int(os.getenv("PORT", "8084"))
SERVICE_NAME = "notification"
SERVICE_VERSION = "1.0.0"

EUREKA_SERVER = os.getenv("EUREKA_SERVER", "http://localhost:8761/eureka")
EUREKA_ENABLED = os.getenv("EUREKA_ENABLED", "true").lower() != "false"
INSTANCE_HOST = os.getenv("INSTANCE_HOST", "localhost")


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Enregistrement dans Eureka au démarrage, désinscription à l'arrêt."""
    eureka_client = None
    if EUREKA_ENABLED:
        import py_eureka_client.eureka_client as eureka_client

        base_url = f"http://{INSTANCE_HOST}:{PORT}"
        # init_async = version asynchrone de eureka_client.init(...), mêmes paramètres
        await eureka_client.init_async(
            eureka_server=EUREKA_SERVER,
            app_name=SERVICE_NAME,                 # apparaît sous NOTIFICATION
            instance_id=f"{SERVICE_NAME}:{PORT}",  # unique par instance
            instance_host=INSTANCE_HOST,
            instance_ip="127.0.0.1",
            instance_port=PORT,
            home_page_url=f"{base_url}/",
            health_check_url=f"{base_url}/health",  # atelier Actuator, partie 5
            status_page_url=f"{base_url}/info",     # lien de l'instance dans le dashboard
        )
        print(f"Eureka: NOTIFICATION enregistré ({base_url}) sur {EUREKA_SERVER}")
    yield
    if eureka_client is not None:
        await eureka_client.stop_async()           # arrêt du client Eureka
        print("Eureka: NOTIFICATION désinscrit")


app = FastAPI(
    title="Notification Microservice API",
    version=SERVICE_VERSION,
    description=(
        "Notification microservice (Python / FastAPI, no database). "
        "Only the hello endpoint is implemented; the notification logic is to be developed by students."
    ),
    contact={"name": "Badia Abouhdid"},
    servers=[{"url": f"http://localhost:{PORT}", "description": "Local"}],
    # Same URLs as the other microservices of the project
    docs_url="/swagger-ui",       # Swagger UI
    openapi_url="/v3/api-docs",   # OpenAPI JSON
    redoc_url="/redoc",           # alternative documentation
    lifespan=lifespan,
)

app.include_router(notification.router)


# ---- Santé et informations (atelier Actuator, partie 5) ----
@app.get("/health", tags=["Monitoring"], summary="État de santé du service")
def health() -> dict:
    return {"status": "UP"}


@app.get("/info", tags=["Monitoring"], summary="Informations sur le service")
def info() -> dict:
    return {"app": {"name": SERVICE_NAME, "version": SERVICE_VERSION,
                    "description": "Microservice de notifications"}}


# TODO (students): if you add other routers, include them here.


if __name__ == "__main__":
    import uvicorn

    # reload désactivé : avec reload, le lifespan (donc Eureka) tourne dans un sous-processus relancé à chaque modif
    uvicorn.run("app.main:app", host="0.0.0.0", port=PORT)
