import logging
from fastapi import APIRouter, UploadFile, File, Depends, HTTPException, Form, Request
from app.models.schemas import FaceRegistrationRequest, FaceRegistrationResponse
from app.services.face_service import FaceService
from app.config.config import Settings
from app.utils.image_utils import validate_image_file, read_image_file

router = APIRouter(prefix="/register-face", tags=["Face Registration"])
logger = logging.getLogger(__name__)

def get_face_service(request: Request) -> FaceService:
    return request.app.state.face_service

@router.post("", response_model=FaceRegistrationResponse)
async def register_face(
    guest_id: str = Form(...),
    event_id: str = Form(...),
    file: UploadFile = File(...),
    request: Request = Depends(lambda: None),
    settings: Settings = Depends(lambda: Settings())
):
    """
    Register a face by generating its embedding

    Args:
        guest_id: Guest ID
        event_id: Event ID
        file: Face image file

    Returns:
        Face registration result with embedding

    Raises:
        HTTPException: If validation fails or embedding generation fails
    """
    try:
        logger.info(f"Face registration requested for guest {guest_id}, event {event_id}")

        # Validate file
        validate_image_file(file, settings)

        # Read image
        image = read_image_file(file)

        # Get face service from app state
        face_service = get_face_service(request)

        # Generate face embedding
        embedding = face_service.generate_face_embedding(image)

        logger.info(f"Successfully generated embedding for guest {guest_id}")

        return FaceRegistrationResponse(
            guest_id=guest_id,
            event_id=event_id,
            embedding=embedding.tolist(),
            embedding_size=len(embedding)
        )

    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"Error registering face: {str(e)}")
        raise HTTPException(
            status_code=500,
            detail=f"Internal server error: {str(e)}"
        )