import logging
from fastapi import APIRouter, UploadFile, File, Depends, HTTPException, Request
from app.models.schemas import FaceValidationResponse
from app.services.face_service import FaceService
from app.config.config import Settings
from app.utils.image_utils import validate_image_file, read_image_file

router = APIRouter(prefix="/validate-face", tags=["Face Validation"])
logger = logging.getLogger(__name__)

def get_face_service(request: Request) -> FaceService:
    return request.app.state.face_service

@router.post("", response_model=FaceValidationResponse)
async def validate_face(
    file: UploadFile = File(...),
    request: Request = Depends(lambda: None),
    settings: Settings = Depends(lambda: Settings())
):
    """
    Validate a face image

    Args:
        file: Image file to validate

    Returns:
        Face validation result

    Raises:
        HTTPException: If image validation fails or face detection fails
    """
    try:
        logger.info(f"Face validation requested for file: {file.filename}")

        # Validate file
        validate_image_file(file, settings)

        # Read image
        image = read_image_file(file)

        # Get face service from app state
        face_service = get_face_service(request)

        # Validate face
        validation_result = face_service.validate_face_image(image)

        logger.info(f"Face validation completed: {validation_result['message']}")

        return FaceValidationResponse(
            is_valid=validation_result["is_valid"],
            message=validation_result["message"],
            num_faces=validation_result["num_faces"],
            is_blurry=validation_result["is_blurry"]
        )

    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"Error validating face: {str(e)}")
        raise HTTPException(
            status_code=500,
            detail=f"Internal server error: {str(e)}"
        )