import io
import logging
from typing import Tuple, Optional
from PIL import Image
import numpy as np
import cv2
from fastapi import UploadFile, HTTPException
from app.config.config import Settings

logger = logging.getLogger(__name__)

def validate_image_file(file: UploadFile, settings: Settings) -> None:
    """Validate uploaded image file"""
    # Check file size
    if file.size > settings.MAX_UPLOAD_SIZE:
        raise HTTPException(
            status_code=413,
            detail=f"File too large. Maximum size is {settings.MAX_UPLOAD_SIZE / (1024 * 1024)}MB"
        )

    # Check content type
    if file.content_type not in settings.ALLOWED_IMAGE_TYPES:
        raise HTTPException(
            status_code=415,
            detail=f"Unsupported media type. Allowed types: {', '.join(settings.ALLOWED_IMAGE_TYPES)}"
        )

    # Check file extension
    file_extension = "." + file.filename.split(".")[-1].lower()
    if file_extension not in settings.ALLOWED_IMAGE_EXTENSIONS:
        raise HTTPException(
            status_code=415,
            detail=f"Unsupported file extension. Allowed extensions: {', '.join(settings.ALLOWED_IMAGE_EXTENSIONS)}"
        )

def read_image_file(file: UploadFile) -> np.ndarray:
    """Read image file and convert to numpy array"""
    try:
        # Read file content
        content = file.file.read()

        # Convert to PIL Image
        image = Image.open(io.BytesIO(content))

        # Convert to RGB if needed
        if image.mode != "RGB":
            image = image.convert("RGB")

        # Convert to numpy array
        return np.array(image)

    except Exception as e:
        logger.error(f"Error reading image file: {str(e)}")
        raise HTTPException(
            status_code=400,
            detail=f"Invalid or corrupted image: {str(e)}"
        )

def is_image_blurry(image: np.ndarray, threshold: float = 100.0) -> bool:
    """Check if image is blurry using Laplacian variance"""
    try:
        # Convert to grayscale
        gray = cv2.cvtColor(image, cv2.COLOR_RGB2GRAY)

        # Apply Laplacian filter
        laplacian = cv2.Laplacian(gray, cv2.CV_64F)

        # Calculate variance
        variance = laplacian.var()

        return variance < threshold

    except Exception as e:
        logger.error(f"Error checking image blur: {str(e)}")
        return False

def resize_image(image: np.ndarray, max_size: int = 1600) -> np.ndarray:
    """Resize image while maintaining aspect ratio"""
    height, width = image.shape[:2]

    # Calculate scaling factor
    scale = min(max_size / max(height, width), 1.0)

    if scale < 1.0:
        new_width = int(width * scale)
        new_height = int(height * scale)

        # Resize using OpenCV
        return cv2.resize(image, (new_width, new_height), interpolation=cv2.INTER_AREA)

    return image

def normalize_image(image: np.ndarray) -> np.ndarray:
    """Normalize image for face detection"""
    # Convert to float32
    image = image.astype(np.float32)

    # Normalize to [0, 1] range
    image /= 255.0

    # Convert from RGB to BGR (OpenCV format)
    return cv2.cvtColor(image, cv2.COLOR_RGB2BGR)