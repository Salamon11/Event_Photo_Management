import logging
from fastapi import APIRouter, UploadFile, File, Depends, HTTPException, Request
from app.models.schemas import FaceComparisonResponse
from app.services.face_service import FaceService
from app.config.config import Settings
from app.utils.image_utils import validate_image_file, read_image_file

router = APIRouter(prefix="/compare", tags=["Face Comparison"])
logger = logging.getLogger(__name__)

def get_face_service(request: Request) -> FaceService:
    return request.app.state.face_service

@router.post("", response_model=FaceComparisonResponse)
async def compare_faces(
    file1: UploadFile = File(...),
    file2: UploadFile = File(...),
    request: Request = Depends(lambda: None),
    settings: Settings = Depends(lambda: Settings())
):
    """
    Compare two face images

    Args:
        file1: First face image
        file2: Second face image

    Returns:
        Face comparison result with similarity score

    Raises:
        HTTPException: If validation fails or comparison fails
    """
    try:
        logger.info("Face comparison requested")

        # Validate files
        validate_image_file(file1, settings)
        validate_image_file(file2, settings)

        # Read images
        image1 = read_image_file(file1)
        image2 = read_image_file(file2)

        # Get face service from app state
        face_service = get_face_service(request)

        # Generate embeddings
        embedding1 = face_service.generate_face_embedding(image1)
        embedding2 = face_service.generate_face_embedding(image2)

        # Compare faces
        similarity = face_service.compare_faces(embedding1, embedding2)
        is_match = similarity >= settings.SIMILARITY_THRESHOLD

        logger.info(f"Face comparison completed. Similarity: {similarity:.4f}")

        return FaceComparisonResponse(
            similarity_score=similarity,
            is_match=is_match,
            threshold=settings.SIMILARITY_THRESHOLD
        )

    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"Error comparing faces: {str(e)}")
        raise HTTPException(
            status_code=500,
            detail=f"Internal server error: {str(e)}"
        )