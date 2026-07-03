import logging
from fastapi import APIRouter, Depends
from fastapi.responses import JSONResponse
from app.models.schemas import HealthResponse
from app.config.config import Settings

router = APIRouter(prefix="/health", tags=["Health"])
logger = logging.getLogger(__name__)

@router.get("", response_model=HealthResponse)
async def health_check(settings: Settings = Depends(lambda: Settings())):
    """
    Health check endpoint

    Returns:
        Service health status and version information
    """
    logger.info("Health check requested")

    return HealthResponse(
        status="healthy",
        version=settings.APP_VERSION,
        message="Face recognition service is running"
    )