import os
from pydantic_settings import BaseSettings
from pydantic import Field
from typing import List

class Settings(BaseSettings):
    """Application configuration settings"""

    # Application settings
    APP_NAME: str = "Face Recognition Service"
    APP_VERSION: str = "1.0.0"
    DEBUG: bool = False

    # Server settings
    HOST: str = "0.0.0.0"
    PORT: int = 8000

    # File upload settings
    MAX_UPLOAD_SIZE: int = 5 * 1024 * 1024  # 5MB
    ALLOWED_IMAGE_TYPES: List[str] = Field(
        default=["image/jpeg", "image/png", "image/jpg", "image/webp"]
    )
    ALLOWED_IMAGE_EXTENSIONS: List[str] = Field(
        default=[".jpg", ".jpeg", ".png", ".webp"]
    )

    # Face detection settings
    MIN_FACE_SIZE: int = 20
    CONFIDENCE_THRESHOLD: float = 0.5
    BLUR_THRESHOLD: float = 100.0  # Laplacian variance threshold

    # Face matching settings
    SIMILARITY_THRESHOLD: float = 0.6  # Cosine similarity threshold
    MAX_FACES_PER_IMAGE: int = 10

    # Model settings
    INSIGHTFACE_MODEL: str = "buffalo_l"
    MODEL_PATH: str = "models"
    ONNX_PROVIDERS: List[str] = Field(default=["CPUExecutionProvider"])

    # Logging settings
    LOG_LEVEL: str = "INFO"
    LOG_FORMAT: str = "%(asctime)s - %(name)s - %(levelname)s - %(message)s"
    LOG_FILE: str = "face_recognition.log"

    class Config:
        env_file = ".env"
        env_file_encoding = "utf-8"

        @classmethod
        def customise_sources(cls, init_settings, env_settings, file_secret_settings):
            return (
                init_settings,
                env_settings,
                file_secret_settings,
            )

def get_settings() -> Settings:
    """Get application settings"""
    return Settings()