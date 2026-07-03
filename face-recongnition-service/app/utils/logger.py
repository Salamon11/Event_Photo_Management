import logging
import os
from logging.handlers import RotatingFileHandler
from app.config.config import Settings

def setup_logging() -> None:
    """Configure logging for the application"""
    settings = Settings()

    # Create logs directory if it doesn't exist
    os.makedirs("logs", exist_ok=True)

    # Configure logging format
    log_format = logging.Formatter(settings.LOG_FORMAT)

    # Create file handler
    file_handler = RotatingFileHandler(
        filename=os.path.join("logs", settings.LOG_FILE),
        maxBytes=5 * 1024 * 1024,  # 5MB
        backupCount=5,
        encoding="utf-8"
    )
    file_handler.setFormatter(log_format)

    # Create console handler
    console_handler = logging.StreamHandler()
    console_handler.setFormatter(log_format)

    # Get root logger
    logger = logging.getLogger()
    logger.setLevel(getattr(logging, settings.LOG_LEVEL.upper()))

    # Add handlers
    logger.addHandler(file_handler)
    logger.addHandler(console_handler)

    # Prevent duplicate logs
    logger.propagate = False

    # Suppress some noisy loggers
    logging.getLogger("uvicorn").setLevel(logging.WARNING)
    logging.getLogger("uvicorn.access").setLevel(logging.WARNING)

def get_logger(name: str) -> logging.Logger:
    """Get a named logger"""
    return logging.getLogger(name)