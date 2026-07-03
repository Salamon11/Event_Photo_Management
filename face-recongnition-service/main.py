import os
import logging
from fastapi import FastAPI, UploadFile, File, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from app.api.health import router as health_router
from app.api.face_validation import router as face_validation_router
from app.api.face_registration import router as face_registration_router
from app.api.face_matching import router as face_matching_router
from app.api.face_comparison import router as face_comparison_router
from app.services.face_service import FaceService
from app.config.config import Settings
from app.utils.logger import setup_logging
from contextlib import asynccontextmanager
from typing import AsyncGenerator

# Initialize logging
setup_logging()

@asynccontextmanager
async def lifespan(app: FastAPI) -> AsyncGenerator[None, None]:
    """Initialize face service on startup and cleanup on shutdown"""
    # Load configuration
    settings = Settings()

    # Initialize face service with model loading
    face_service = FaceService(
        model_name=settings.INSIGHTFACE_MODEL,
        model_path=settings.MODEL_PATH,
        providers=settings.ONNX_PROVIDERS
    )

    # Store face service in app state
    app.state.face_service = face_service
    app.state.settings = settings

    logging.info("Face recognition service initialized successfully")
    yield

    # Cleanup on shutdown
    logging.info("Shutting down face recognition service")

app = FastAPI(
    title="Face Recognition Service",
    description="Microservice for face detection, validation, registration, and matching",
    version="1.0.0",
    lifespan=lifespan
)

# Configure CORS
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Include API routers
app.include_router(health_router)
app.include_router(face_validation_router)
app.include_router(face_registration_router)
app.include_router(face_matching_router)
app.include_router(face_comparison_router)

if __name__ == "__main__":
    import uvicorn
    uvicorn.run(
        "main:app",
        host="0.0.0.0",
        port=8000,
        reload=True,
        log_config=None
    )