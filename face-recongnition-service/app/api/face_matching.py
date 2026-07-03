import logging
from fastapi import APIRouter, UploadFile, File, Depends, HTTPException, Request
from app.models.schemas import FaceMatchingRequest, FaceMatchingResponse
from app.services.face_service import FaceService
from app.config.config import Settings
from app.utils.image_utils import validate_image_file, read_image_file

router = APIRouter(prefix="/match-photo", tags=["Face Matching"])
logger = logging.getLogger(__name__)

def get_face_service(req: Request) -> FaceService:
    return req.app.state.face_service

@router.post("", response_model=FaceMatchingResponse)
async def match_photo(
    matching_request: FaceMatchingRequest,
    file: UploadFile = File(...),
    request: Request = Depends(lambda: None),
    settings: Settings = Depends(lambda: Settings())
):
    """
    Match faces in a photo against guest embeddings

    Args:
        request: Face matching request with guest embeddings
        file: Event photo to analyze

    Returns:
        Face matching results

    Raises:
        HTTPException: If validation fails or matching fails
    """
    try:
        logger.info("Face matching requested")

        # Validate file
        validate_image_file(file, settings)

        # Read image
        image = read_image_file(file)

        # Get face service from app state
        face_service = get_face_service(request)

        # Match faces
        results = face_service.match_faces(
            image=image,
            guest_embeddings=matching_request.guest_embeddings,
            threshold=settings.SIMILARITY_THRESHOLD
        )

        logger.info(f"Face matching completed. Found {len(results)} matches.")

        return FaceMatchingResponse(matches=results)

    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"Error matching faces: {str(e)}")
        raise HTTPException(
            status_code=500,
            detail=f"Internal server error: {str(e)}"
        )