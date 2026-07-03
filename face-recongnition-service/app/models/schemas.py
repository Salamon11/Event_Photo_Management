from pydantic import BaseModel, Field
from typing import List, Optional, Dict, Any
import uuid

class HealthResponse(BaseModel):
    """Health check response model"""
    status: str = Field(..., description="Service status")
    version: str = Field(..., description="Service version")
    message: str = Field(..., description="Status message")

class FaceValidationRequest(BaseModel):
    """Request model for face validation"""
    pass  # Image is uploaded as form data

class FaceValidationResponse(BaseModel):
    """Response model for face validation"""
    is_valid: bool = Field(..., description="Whether the face is valid")
    message: str = Field(..., description="Validation message")
    num_faces: Optional[int] = Field(None, description="Number of faces detected")
    is_blurry: Optional[bool] = Field(None, description="Whether face is blurry")

class FaceRegistrationRequest(BaseModel):
    """Request model for face registration"""
    guest_id: str = Field(..., description="Guest ID")
    event_id: str = Field(..., description="Event ID")

class FaceRegistrationResponse(BaseModel):
    """Response model for face registration"""
    guest_id: str = Field(..., description="Guest ID")
    event_id: str = Field(..., description="Event ID")
    embedding: List[float] = Field(..., description="Face embedding vector")
    embedding_size: int = Field(..., description="Size of embedding vector")

class FaceEmbedding(BaseModel):
    """Model for face embedding with metadata"""
    guest_id: str = Field(..., description="Guest ID")
    embedding: List[float] = Field(..., description="Face embedding vector")

class FaceMatchingRequest(BaseModel):
    """Request model for face matching"""
    guest_embeddings: List[FaceEmbedding] = Field(..., description="List of guest embeddings to match against")

class FaceMatchingResponse(BaseModel):
    """Response model for face matching"""
    matches: List[Dict[str, Any]] = Field(..., description="List of matched faces with details")

class FaceComparisonRequest(BaseModel):
    """Request model for face comparison"""
    pass  # Images are uploaded as form data

class FaceComparisonResponse(BaseModel):
    """Response model for face comparison"""
    similarity_score: float = Field(..., description="Similarity score between faces")
    is_match: bool = Field(..., description="Whether faces match")
    threshold: float = Field(..., description="Matching threshold used")

class BoundingBox(BaseModel):
    """Model for face bounding box coordinates"""
    x: int = Field(..., description="X coordinate")
    y: int = Field(..., description="Y coordinate")
    width: int = Field(..., description="Width")
    height: int = Field(..., description="Height")

class FaceDetectionResult(BaseModel):
    """Model for face detection result"""
    bounding_box: BoundingBox = Field(..., description="Face bounding box")
    confidence: float = Field(..., description="Detection confidence")
    embedding: Optional[List[float]] = Field(None, description="Face embedding")

class ErrorResponse(BaseModel):
    """Standard error response model"""
    error: str = Field(..., description="Error type")
    message: str = Field(..., description="Error message")
    details: Optional[Dict[str, Any]] = Field(None, description="Additional error details")