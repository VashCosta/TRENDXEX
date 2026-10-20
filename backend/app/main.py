from contextlib import asynccontextmanager
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.api.routes import router
from app.database.connection import init_db
from app.config import settings

@asynccontextmanager
async def lifespan(app: FastAPI):
    # Initialize DB tables on application launch
    init_db()
    yield

app = FastAPI(
    title="TRENDVEX API",
    description="Social Media Intelligence Engine — Decode the Trend. Dominate the Feed.",
    version="1.0.0",
    lifespan=lifespan
)

# CORS configuration allowing Next.js frontend communication
app.add_middleware(
    CORSMiddleware,
    allow_origins=[
        "http://localhost:3000",
        "http://127.0.0.1:3000",
        "http://localhost:3001",
        "http://127.0.0.1:3001"
    ],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(router)

@app.get("/")
def root():
    return {
        "name": "TRENDVEX API",
        "tagline": "Decode the Trend. Dominate the Feed.",
        "docs_url": "/docs",
        "health_check": "/api/health"
    }

if __name__ == "__main__":
    import uvicorn
    uvicorn.run("app.main:app", host=settings.HOST, port=settings.PORT, reload=settings.DEBUG)
