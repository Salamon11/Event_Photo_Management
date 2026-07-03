# Face Recognition Service

A production-ready Python microservice for face detection, validation, registration, and matching using InsightFace and ONNX Runtime.

## Features

- **Face Validation**: Validate images for single clear faces
- **Face Registration**: Generate face embeddings for guest registration
- **Face Matching**: Match faces in event photos against registered guests
- **Face Comparison**: Compare two face images for similarity
- **High Performance**: Optimized with ONNX Runtime CPU execution
- **Production Ready**: Dockerized, configurable, and scalable

## Tech Stack

- **Python 3.11+**
- **FastAPI** - Web framework
- **InsightFace** - Face recognition models
- **ONNX Runtime** - High-performance inference
- **OpenCV** - Image processing
- **NumPy** - Numerical operations
- **Pillow** - Image handling
- **Uvicorn** - ASGI server
- **Pydantic** - Data validation
- **Docker** - Containerization

## API Endpoints

### GET `/health`
Health check endpoint

**Response:**
```json
{
  "status": "healthy",
  "version": "1.0.0",
  "message": "Face recognition service is running"
}
```

### POST `/validate-face`
Validate a face image

**Request:** Multipart form with image file

**Response:**
```json
{
  "is_valid": true,
  "message": "Face is valid",
  "num_faces": 1,
  "is_blurry": false
}
```

### POST `/register-face`
Register a face and generate embedding

**Request:** Multipart form with:
- `guest_id` (string)
- `event_id` (string)
- `file` (image)

**Response:**
```json
{
  "guest_id": "guest123",
  "event_id": "event456",
  "embedding": [0.123, 0.456, ...],
  "embedding_size": 512
}
```

### POST `/match-photo`
Match faces in photo against guest embeddings

**Request:** JSON body + multipart file:
```json
{
  "guest_embeddings": [
    {
      "guest_id": "guest123",
      "embedding": [0.123, 0.456, ...]
    }
  ]
}
```
+ `file` (event photo)

**Response:**
```json
{
  "matches": [
    {
      "face_index": 0,
      "bounding_box": {"x": 100, "y": 150, "width": 200, "height": 250},
      "best_match": {
        "guest_id": "guest123",
        "similarity": 0.85,
        "is_match": true
      },
      "confidence": 0.95
    }
  ]
}
```

### POST `/compare`
Compare two face images

**Request:** Multipart form with:
- `file1` (first face image)
- `file2` (second face image)

**Response:**
```json
{
  "similarity_score": 0.87,
  "is_match": true,
  "threshold": 0.6
}
```

## Installation

### Prerequisites
- Python 3.11+
- Docker (for containerized deployment)
- Git

### Local Installation

```bash
# Clone repository
git clone https://github.com/your-repo/face-recognition-service.git
cd face-recognition-service

# Create virtual environment
python -m venv venv
source venv/bin/activate  # On Windows: venv\Scripts\activate

# Install dependencies
pip install -r requirements.txt

# Run the service
uvicorn main:app --host 0.0.0.0 --port 8000 --reload
```

### Docker Deployment

```bash
# Build and start containers
docker compose up --build

# Access the service
curl http://localhost:8000/health

# Stop containers
docker compose down
```

## Configuration

Create a `.env` file based on `.env.example`:

```bash
cp .env.example .env
```

Edit the `.env` file to customize settings:

- `MAX_UPLOAD_SIZE` - Maximum file upload size in bytes
- `SIMILARITY_THRESHOLD` - Minimum similarity score for face matching
- `INSIGHTFACE_MODEL` - InsightFace model name
- `LOG_LEVEL` - Logging level (DEBUG, INFO, WARNING, ERROR)

## Development

### Running Tests

```bash
# Install test dependencies
pip install pytest pytest-asyncio

# Run tests
pytest
```

### API Documentation

Access interactive Swagger UI at:
```
http://localhost:8000/docs
```

Access ReDoc documentation at:
```
http://localhost:8000/redoc
```

## Error Handling

The service implements comprehensive error handling with appropriate HTTP status codes:

- `400 Bad Request` - Invalid input data
- `413 Payload Too Large` - File exceeds size limit
- `415 Unsupported Media Type` - Invalid file type
- `422 Unprocessable Entity` - Validation errors
- `500 Internal Server Error` - Server-side errors

## Performance Optimization

- **Model Caching**: InsightFace model loaded once at startup
- **ONNX Runtime**: Optimized inference with CPU execution
- **Image Processing**: Efficient resizing and normalization
- **Concurrent Requests**: Uvicorn workers for parallel processing
- **Memory Management**: Proper cleanup and resource handling

## Security

- **Input Validation**: Strict validation of all inputs
- **File Upload Limits**: Size and type restrictions
- **No Data Storage**: Embeddings not stored permanently
- **Logging**: Sensitive data never logged

## Deployment

### Production Deployment

```bash
# Build production image
docker build -t face-recognition-service:prod .

# Run production container
docker run -d -p 8000:8000 \
  -e APP_NAME="Production Face Recognition" \
  -e LOG_LEVEL="INFO" \
  --restart unless-stopped \
  face-recognition-service:prod
```

### Scaling

For high traffic, use multiple workers:

```bash
uvicorn main:app --host 0.0.0.0 --port 8000 --workers 8
```

Or use Docker with multiple replicas.

## Monitoring

- **Logs**: Access logs in `./logs/face_recognition.log`
- **Health Check**: `GET /health` endpoint
- **Metrics**: Integrate with Prometheus/Grafana for monitoring

## Troubleshooting

**Model Download Issues**:
- Ensure internet connectivity for first run
- Models are cached in `./models` directory

**Performance Issues**:
- Reduce `MAX_FACES_PER_IMAGE` for large photos
- Adjust `SIMILARITY_THRESHOLD` for better matching

**Memory Issues**:
- Limit concurrent workers
- Reduce maximum upload size

## License

MIT License

## Support

For issues and feature requests, please open a GitHub issue.