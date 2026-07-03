import os
import logging
import numpy as np
import cv2
import insightface
from insightface.app import FaceAnalysis
from insightface.data import get_image as insightface_get_image
import onnxruntime as ort
from typing import List, Dict, Any, Optional, Tuple
from app.config.config import Settings
from app.models.schemas import FaceDetectionResult, BoundingBox
from app.utils.image_utils import is_image_blurry, resize_image, normalize_image

logger = logging.getLogger(__name__)

class FaceService:
    """Service for face detection, recognition, and comparison using InsightFace"""

    def __init__(self, model_name: str = "buffalo_l", model_path: str = "models",
                 providers: List[str] = None):
        """
        Initialize face service and load models

        Args:
            model_name: InsightFace model name
            model_path: Path to store models
            providers: ONNX runtime providers
        """
        self.model_name = model_name
        self.model_path = model_path
        self.providers = providers or ["CPUExecutionProvider"]

        # Create models directory if it doesn't exist
        os.makedirs(self.model_path, exist_ok=True)

        # Initialize face analysis
        self.face_app = self._initialize_face_analysis()

        logger.info(f"FaceService initialized with model: {model_name}")

    def _initialize_face_analysis(self) -> FaceAnalysis:
        """Initialize InsightFace face analysis with ONNX runtime"""
        try:
            # Set ONNX runtime providers
            insightface.model_zoo.set_providers(self.providers)

            # Initialize face analysis
            face_app = FaceAnalysis(
                name=self.model_name,
                root=self.model_path,
                providers=self.providers
            )

            # Prepare model for inference
            face_app.prepare(ctx_id=0, det_size=(640, 640))

            logger.info("InsightFace model loaded successfully")
            return face_app

        except Exception as e:
            logger.error(f"Failed to initialize face analysis: {str(e)}")
            raise RuntimeError(f"Failed to initialize face analysis: {str(e)}")

    def detect_faces(self, image: np.ndarray) -> List[FaceDetectionResult]:
        """
        Detect faces in an image

        Args:
            image: Input image as numpy array

        Returns:
            List of face detection results
        """
        try:
            # Preprocess image
            processed_image = self._preprocess_image(image)

            # Detect faces
            faces = self.face_app.get(processed_image)

            # Convert to our schema
            results = []
            for face in faces:
                bbox = face.bbox.astype(int)
                results.append(FaceDetectionResult(
                    bounding_box=BoundingBox(
                        x=int(bbox[0]),
                        y=int(bbox[1]),
                        width=int(bbox[2] - bbox[0]),
                        height=int(bbox[3] - bbox[1])
                    ),
                    confidence=float(face.det_score),
                    embedding=face.embedding.tolist() if face.embedding is not None else None
                ))

            logger.info(f"Detected {len(results)} faces in image")
            return results

        except Exception as e:
            logger.error(f"Error detecting faces: {str(e)}")
            raise RuntimeError(f"Error detecting faces: {str(e)}")

    def validate_face_image(self, image: np.ndarray) -> Dict[str, Any]:
        """
        Validate a face image for registration

        Args:
            image: Input image as numpy array

        Returns:
            Validation result dictionary
        """
        try:
            # Check if image is blurry
            is_blurry = is_image_blurry(image)

            # Detect faces
            faces = self.detect_faces(image)
            num_faces = len(faces)

            # Validation logic
            is_valid = True
            message = "Face is valid"

            if num_faces == 0:
                is_valid = False
                message = "No face detected"
            elif num_faces > 1:
                is_valid = False
                message = "Multiple faces detected"
            elif is_blurry:
                is_valid = False
                message = "Face is blurry"

            return {
                "is_valid": is_valid,
                "message": message,
                "num_faces": num_faces,
                "is_blurry": is_blurry,
                "faces": faces
            }

        except Exception as e:
            logger.error(f"Error validating face image: {str(e)}")
            raise RuntimeError(f"Error validating face image: {str(e)}")

    def generate_face_embedding(self, image: np.ndarray) -> np.ndarray:
        """
        Generate face embedding for a single face image

        Args:
            image: Input image with exactly one face

        Returns:
            Face embedding as numpy array

        Raises:
            RuntimeError: If no face or multiple faces are detected
        """
        try:
            # Validate image
            validation = self.validate_face_image(image)

            if not validation["is_valid"]:
                raise RuntimeError(validation["message"])

            if len(validation["faces"]) != 1:
                raise RuntimeError(f"Expected exactly 1 face, found {len(validation['faces'])}")

            # Get the face embedding
            face = validation["faces"][0]
            if face.embedding is None:
                raise RuntimeError("No embedding generated for detected face")

            return np.array(face.embedding)

        except Exception as e:
            logger.error(f"Error generating face embedding: {str(e)}")
            raise RuntimeError(f"Error generating face embedding: {str(e)}")

    def compare_faces(self, embedding1: np.ndarray, embedding2: np.ndarray) -> float:
        """
        Compare two face embeddings using cosine similarity

        Args:
            embedding1: First face embedding
            embedding2: Second face embedding

        Returns:
            Similarity score between 0 and 1
        """
        try:
            # Normalize embeddings
            embedding1 = embedding1 / np.linalg.norm(embedding1)
            embedding2 = embedding2 / np.linalg.norm(embedding2)

            # Calculate cosine similarity
            similarity = np.dot(embedding1, embedding2)

            return float(similarity)

        except Exception as e:
            logger.error(f"Error comparing faces: {str(e)}")
            raise RuntimeError(f"Error comparing faces: {str(e)}")

    def match_faces(self, image: np.ndarray, guest_embeddings: List[Dict[str, Any]],
                    threshold: float = 0.6) -> List[Dict[str, Any]]:
        """
        Match faces in an image against a list of guest embeddings

        Args:
            image: Input image to analyze
            guest_embeddings: List of guest embeddings with metadata
            threshold: Similarity threshold for matching

        Returns:
            List of match results
        """
        try:
            # Detect all faces in the image
            faces = self.detect_faces(image)

            if not faces:
                return []

            # Prepare guest embeddings
            guest_embedding_dict = {}
            for guest in guest_embeddings:
                guest_id = guest["guest_id"]
                embedding = np.array(guest["embedding"])
                guest_embedding_dict[guest_id] = embedding

            # Match each detected face against all guest embeddings
            results = []
            for i, face in enumerate(faces):
                if face.embedding is None:
                    continue

                face_embedding = np.array(face.embedding)
                best_match = None
                best_score = 0.0

                # Compare against all guest embeddings
                for guest_id, guest_embedding in guest_embedding_dict.items():
                    similarity = self.compare_faces(face_embedding, guest_embedding)

                    if similarity > best_score:
                        best_score = similarity
                        best_match = {
                            "guest_id": guest_id,
                            "similarity": similarity,
                            "is_match": similarity >= threshold
                        }

                if best_match:
                    results.append({
                        "face_index": i,
                        "bounding_box": face.bounding_box.dict(),
                        "best_match": best_match,
                        "confidence": face.confidence
                    })

            logger.info(f"Matched {len(results)} faces against {len(guest_embeddings)} guest embeddings")
            return results

        except Exception as e:
            logger.error(f"Error matching faces: {str(e)}")
            raise RuntimeError(f"Error matching faces: {str(e)}")

    def _preprocess_image(self, image: np.ndarray) -> np.ndarray:
        """Preprocess image for face detection"""
        try:
            # Resize if too large
            image = resize_image(image)

            # Normalize image
            image = normalize_image(image)

            return image

        except Exception as e:
            logger.error(f"Error preprocessing image: {str(e)}")
            raise RuntimeError(f"Error preprocessing image: {str(e)}")

    def get_model_info(self) -> Dict[str, Any]:
        """Get information about the loaded model"""
        return {
            "model_name": self.model_name,
            "model_path": self.model_path,
            "providers": self.providers,
            "embedding_size": self.face_app.models['recognition'].output_shape[1]
        }