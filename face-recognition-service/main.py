#!/usr/bin/env python3

import os
import sys
import logging
import numpy as np
import cv2
import insightface
from insightface.app import FaceAnalysis
import pickle
import json
from typing import List, Dict, Optional
from fastapi import FastAPI, UploadFile, File, HTTPException
from fastapi.middleware.cors import CORSMiddleware
import uvicorn
from pydantic import BaseModel
import base64
import io
from PIL import Image
from concurrent.futures import ThreadPoolExecutor
import hashlib
from datetime import datetime

# Configure logging
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s - %(name)s - %(levelname)s - %(message)s",
    handlers=[
        logging.StreamHandler(sys.stdout)
    ]
)
logger = logging.getLogger("face_recognition_service")

# Initialize FaceAnalysis
try:
    face_analyzer = FaceAnalysis(
        name='buffalo_s',
        providers=['CPUExecutionProvider'],
        allowed_modules=['detection', 'recognition']
    )
    face_analyzer.prepare(ctx_id=0, det_size=(640, 640))
    logger.info("Face analysis model loaded successfully")
except Exception as e:
    logger.error(f"Failed to initialize face analysis: {e}")
    sys.exit(1)

app = FastAPI(
    title="Face Recognition Service",
    description="API for face detection, recognition, and embedding generation",
    version="1.0.0"
)

# CORS configuration
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

class FaceDetectionResult(BaseModel):
    success: bool
    faces_detected: int
    message: Optional[str] = None
    face_embeddings: Optional[List[List[float]]] = None
    face_boxes: Optional[List[List[int]]] = None

class FaceRecognitionRequest(BaseModel):
    image_data: str  # base64 encoded image
    known_embeddings: Optional[Dict[str, List[float]]] = None

class FaceRecognitionResult(BaseModel):
    success: bool
    recognized_faces: Optional[List[Dict]] = None
    message: Optional[str] = None

class FaceEmbeddingRequest(BaseModel):
    image_data: str  # base64 encoded image

class FaceEmbeddingResult(BaseModel):
    success: bool
    embedding: Optional[List[float]] = None
    message: Optional[str] = None

class FaceValidationResult(BaseModel):
    success: bool
    is_valid: bool
    message: Optional[str] = None
    issues: Optional[List[str]] = None

class BatchProcessRequest(BaseModel):
    files: List[str]  # List of base64 encoded images
    known_embeddings: Optional[Dict[str, List[float]]] = None
    event_id: Optional[str] = None

class BatchProcessResult(BaseModel):
    success: bool
    results: List[Dict]
    message: Optional[str] = None
    processing_time_ms: float

# Cache for recognition results
recognition_cache = {}

def decode_image(image_data: str):
    """Decode base64 image data to numpy array"""
    try:
        # Remove prefix if present
        if "," in image_data:
            image_data = image_data.split(",")[1]

        decoded_bytes = base64.b64decode(image_data)
        image = Image.open(io.BytesIO(decoded_bytes))
        return np.array(image)
    except Exception as e:
        logger.error(f"Error decoding image: {e}")
        raise HTTPException(status_code=400, detail=f"Invalid image data: {e}")

def convert_to_rgb(image: np.ndarray):
    """Convert image to RGB format if needed"""
    if image.ndim == 2:  # Grayscale
        return cv2.cvtColor(image, cv2.COLOR_GRAY2RGB)
    elif image.shape[2] == 4:  # RGBA
        return cv2.cvtColor(image, cv2.COLOR_RGBA2RGB)
    elif image.shape[2] == 3:  # BGR
        return cv2.cvtColor(image, cv2.COLOR_BGR2RGB)
    return image

@app.post("/api/v1/detect-faces", response_model=FaceDetectionResult)
async def detect_faces(file: UploadFile = File(...)):
    """Detect faces in an uploaded image"""
    try:
        # Read and decode the image
        contents = await file.read()
        image = cv2.imdecode(np.frombuffer(contents, np.uint8), cv2.IMREAD_COLOR)

        if image is None:
            raise HTTPException(status_code=400, detail="Invalid image file")

        # Convert to RGB
        image_rgb = convert_to_rgb(image)

        # Detect faces
        faces = face_analyzer.get(image_rgb)

        if len(faces) == 0:
            return FaceDetectionResult(
                success=True,
                faces_detected=0,
                message="No faces detected"
            )

        # Extract embeddings and bounding boxes
        embeddings = [face.embedding.tolist() for face in faces]
        boxes = [face.bbox.astype(int).tolist() for face in faces]

        return FaceDetectionResult(
            success=True,
            faces_detected=len(faces),
            face_embeddings=embeddings,
            face_boxes=boxes
        )

    except Exception as e:
        logger.error(f"Error detecting faces: {e}")
        raise HTTPException(status_code=500, detail=f"Face detection failed: {e}")

@app.post("/api/v1/generate-embedding", response_model=FaceEmbeddingResult)
async def generate_embedding(request: FaceEmbeddingRequest):
    """Generate face embedding from image data"""
    try:
        # Decode image
        image = decode_image(request.image_data)
        image_rgb = convert_to_rgb(image)

        # Detect faces
        faces = face_analyzer.get(image_rgb)

        if len(faces) == 0:
            return FaceEmbeddingResult(
                success=False,
                message="No faces detected in the image"
            )

        if len(faces) > 1:
            return FaceEmbeddingResult(
                success=False,
                message="Multiple faces detected. Please provide an image with only one face."
            )

        # Return the embedding
        embedding = faces[0].embedding.tolist()

        return FaceEmbeddingResult(
            success=True,
            embedding=embedding,
            message="Face embedding generated successfully"
        )

    except Exception as e:
        logger.error(f"Error generating embedding: {e}")
        raise HTTPException(status_code=500, detail=f"Embedding generation failed: {e}")

@app.post("/api/v1/recognize-faces", response_model=FaceRecognitionResult)
async def recognize_faces(request: FaceRecognitionRequest):
    """Recognize faces in an image against known embeddings"""
    try:
        # Decode image
        image = decode_image(request.image_data)
        image_rgb = convert_to_rgb(image)

        # Detect faces
        faces = face_analyzer.get(image_rgb)

        if len(faces) == 0:
            return FaceRecognitionResult(
                success=True,
                recognized_faces=[],
                message="No faces detected"
            )

        if request.known_embeddings is None or len(request.known_embeddings) == 0:
            return FaceRecognitionResult(
                success=False,
                message="No known embeddings provided for recognition"
            )

        recognized_faces = []

        for i, face in enumerate(faces):
            embedding = face.embedding
            bbox = face.bbox.astype(int).tolist()

            best_match = None
            best_score = -1.0
            best_name = "Unknown"

            # Compare against known embeddings
            for name, known_embedding in request.known_embeddings.items():
                known_emb_array = np.array(known_embedding)
                similarity = np.dot(embedding, known_emb_array) / (
                    np.linalg.norm(embedding) * np.linalg.norm(known_emb_array)
                )

                if similarity > best_score:
                    best_score = similarity
                    best_name = name

            # Only consider as recognized if similarity is above threshold
            confidence = (best_score + 1) / 2 * 100
            if best_score > 0.5:  # Similarity threshold
                recognized_faces.append({
                    "face_index": i,
                    "name": best_name,
                    "confidence": confidence,
                    "bounding_box": bbox,
                    "embedding": embedding.tolist()
                })
            else:
                recognized_faces.append({
                    "face_index": i,
                    "name": "Unknown",
                    "confidence": confidence,
                    "bounding_box": bbox,
                    "embedding": embedding.tolist()
                })

        return FaceRecognitionResult(
            success=True,
            recognized_faces=recognized_faces,
            message=f"Recognized {len([f for f in recognized_faces if f['name'] != 'Unknown'])} faces"
        )

    except Exception as e:
        logger.error(f"Error recognizing faces: {e}")
        raise HTTPException(status_code=500, detail=f"Face recognition failed: {e}")

@app.post("/api/v1/validate-face", response_model=FaceValidationResult)
async def validate_face(file: UploadFile = File(...)):
    """Validate face requirements for registration"""
    try:
        # Read and decode the image
        contents = await file.read()
        image = cv2.imdecode(np.frombuffer(contents, np.uint8), cv2.IMREAD_COLOR)

        if image is None:
            raise HTTPException(status_code=400, detail="Invalid image file")

        # Convert to RGB
        image_rgb = convert_to_rgb(image)

        # Detect faces
        faces = face_analyzer.get(image_rgb)

        issues = []

        if len(faces) == 0:
            issues.append("No faces detected")
            return FaceValidationResult(
                success=True,
                is_valid=False,
                issues=issues,
                message="Face validation failed"
            )

        if len(faces) > 1:
            issues.append("Multiple faces detected - please use a single face image")

        # Check face size (should be reasonably large)
        face = faces[0]
        bbox = face.bbox
        face_width = bbox[2] - bbox[0]
        face_height = bbox[3] - bbox[1]
        image_height, image_width = image.shape[:2]

        min_face_size_ratio = 0.2  # Face should be at least 20% of image size
        if face_width < image_width * min_face_size_ratio or face_height < image_height * min_face_size_ratio:
            issues.append("Face is too small - please move closer to the camera")

        # Check face position (should be centered)
        face_center_x = (bbox[0] + bbox[2]) / 2
        face_center_y = (bbox[1] + bbox[3]) / 2

        if abs(face_center_x - image_width/2) > image_width * 0.2:
            issues.append("Face is not centered - please position your face in the center")

        if abs(face_center_y - image_height/2) > image_height * 0.2:
            issues.append("Face is not centered vertically - please position your face in the center")

        # Check lighting (simple brightness check)
        gray_face = cv2.cvtColor(image, cv2.COLOR_BGR2GRAY)
        face_region = gray_face[int(bbox[1]):int(bbox[3]), int(bbox[0]):int(bbox[2])]
        avg_brightness = np.mean(face_region)

        if avg_brightness < 80:
            issues.append("Image is too dark - please improve lighting")
        elif avg_brightness > 200:
            issues.append("Image is too bright - please adjust lighting")

        is_valid = len(issues) == 0

        return FaceValidationResult(
            success=True,
            is_valid=is_valid,
            issues=issues if not is_valid else None,
            message="Face validation completed"
        )

    except Exception as e:
        logger.error(f"Error validating face: {e}")
        raise HTTPException(status_code=500, detail=f"Face validation failed: {e}")

def process_single_image_with_caching(image_data: str, known_embeddings: Dict[str, List[float]], use_cache: bool = True):
    """Process a single image with optional caching"""
    try:
        # Create cache key
        cache_key = hashlib.md5(image_data.encode()).hexdigest() if use_cache else None

        # Check cache
        if use_cache and cache_key in recognition_cache:
            logger.info(f"Cache hit for image {cache_key[:8]}")
            return recognition_cache[cache_key]

        # Decode image
        image = decode_image(image_data)
        image_rgb = convert_to_rgb(image)

        # Detect faces
        faces = face_analyzer.get(image_rgb)

        recognized_faces = []

        if len(faces) > 0:
            for i, face in enumerate(faces):
                embedding = face.embedding
                bbox = face.bbox.astype(int).tolist()

                best_match = None
                best_score = -1.0
                best_name = "Unknown"

                # Compare against known embeddings
                for name, known_embedding in known_embeddings.items():
                    known_emb_array = np.array(known_embedding)
                    similarity = np.dot(embedding, known_emb_array) / (
                        np.linalg.norm(embedding) * np.linalg.norm(known_emb_array)
                    )

                    if similarity > best_score:
                        best_score = similarity
                        best_name = name

                # Only consider as recognized if similarity is above threshold
                confidence = (best_score + 1) / 2 * 100
                if best_score > 0.5:  # Similarity threshold
                    recognized_faces.append({
                        "face_index": i,
                        "name": best_name,
                        "confidence": confidence,
                        "bounding_box": bbox,
                        "embedding": embedding.tolist()
                    })
                else:
                    recognized_faces.append({
                        "face_index": i,
                        "name": "Unknown",
                        "confidence": confidence,
                        "bounding_box": bbox,
                        "embedding": embedding.tolist()
                    })

        result = {
            "success": True,
            "faces_detected": len(faces),
            "recognized_faces": recognized_faces,
            "message": f"Processed {len(faces)} faces, recognized {len([f for f in recognized_faces if f['name'] != 'Unknown'])}"
        }

        # Cache result
        if use_cache and cache_key:
            recognition_cache[cache_key] = result

        return result

    except Exception as e:
        logger.error(f"Error processing image: {e}")
        return {
            "success": False,
            "faces_detected": 0,
            "recognized_faces": [],
            "message": f"Processing failed: {e}"
        }

@app.post("/api/v1/batch-process", response_model=BatchProcessResult)
async def batch_process_faces(request: BatchProcessRequest):
    """Process multiple images in parallel with face recognition"""
    try:
        if not request.files or len(request.files) == 0:
            raise HTTPException(status_code=400, detail="No files provided")

        if request.known_embeddings is None or len(request.known_embeddings) == 0:
            raise HTTPException(status_code=400, detail="No known embeddings provided")

        logger.info(f"Starting batch processing of {len(request.files)} images")

        start_time = datetime.now()

        # Process images in parallel
        with ThreadPoolExecutor(max_workers=min(4, len(request.files))) as executor:
            futures = []
            for image_data in request.files:
                future = executor.submit(
                    process_single_image_with_caching,
                    image_data,
                    request.known_embeddings
                )
                futures.append(future)

            results = [future.result() for future in futures]

        processing_time = (datetime.now() - start_time).total_seconds() * 1000

        logger.info(f"Completed batch processing in {processing_time:.1f}ms")

        return BatchProcessResult(
            success=True,
            results=results,
            message=f"Processed {len(request.files)} images, found {sum(r['faces_detected'] for r in results)} faces",
            processing_time_ms=processing_time
        )

    except Exception as e:
        logger.error(f"Batch processing failed: {e}")
        raise HTTPException(status_code=500, detail=f"Batch processing failed: {e}")

@app.get("/api/v1/health")
async def health_check():
    """Health check endpoint"""
    return {"status": "healthy", "service": "face-recognition"}

if __name__ == "__main__":
    port = int(os.environ.get("PORT", 5000))
    logger.info(f"Starting face recognition service on port {port}")
    uvicorn.run(app, host="0.0.0.0", port=port)