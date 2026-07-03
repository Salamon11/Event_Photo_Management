#!/usr/bin/env python3
"""
Test script to verify the face recognition service project structure and basic functionality
"""

import os
import sys
from pathlib import Path

def test_project_structure():
    """Test that all required files and directories exist"""
    print("🔍 Testing project structure...")

    required_files = [
        "main.py",
        "requirements.txt",
        "Dockerfile",
        "docker-compose.yml",
        ".env.example",
        "README.md",
        "app/api/health.py",
        "app/api/face_validation.py",
        "app/api/face_registration.py",
        "app/api/face_matching.py",
        "app/api/face_comparison.py",
        "app/services/face_service.py",
        "app/models/schemas.py",
        "app/utils/image_utils.py",
        "app/utils/logger.py",
        "app/config/config.py"
    ]

    missing_files = []
    for file_path in required_files:
        if not os.path.exists(file_path):
            missing_files.append(file_path)

    if missing_files:
        print(f"❌ Missing files: {missing_files}")
        return False
    else:
        print("✅ All required files exist")
        return True

def test_imports():
    """Test that all Python modules can be imported"""
    print("\n🔍 Testing imports...")

    try:
        # Test main imports
        import main
        from app.api import health, face_validation, face_registration, face_matching, face_comparison
        from app.services.face_service import FaceService
        from app.models.schemas import HealthResponse, FaceValidationResponse
        from app.config.config import Settings
        from app.utils.logger import setup_logging

        print("✅ All imports successful")
        return True

    except ImportError as e:
        print(f"❌ Import error: {e}")
        return False
    except Exception as e:
        print(f"❌ Unexpected error: {e}")
        return False

def test_configuration():
    """Test configuration loading"""
    print("\n🔍 Testing configuration...")

    try:
        from app.config.config import Settings

        settings = Settings()
        print(f"✅ Configuration loaded successfully")
        print(f"   - App Name: {settings.APP_NAME}")
        print(f"   - App Version: {settings.APP_VERSION}")
        print(f"   - Max Upload Size: {settings.MAX_UPLOAD_SIZE} bytes")
        print(f"   - Similarity Threshold: {settings.SIMILARITY_THRESHOLD}")
        return True

    except Exception as e:
        print(f"❌ Configuration error: {e}")
        return False

def test_logging_setup():
    """Test logging setup"""
    print("\n🔍 Testing logging setup...")

    try:
        from app.utils.logger import setup_logging
        setup_logging()

        import logging
        logger = logging.getLogger(__name__)
        logger.info("Test log message")

        print("✅ Logging setup successful")
        return True

    except Exception as e:
        print(f"❌ Logging setup error: {e}")
        return False

def main():
    """Run all tests"""
    print("🚀 Face Recognition Service - Project Structure Test")
    print("=" * 60)

    tests = [
        test_project_structure,
        test_imports,
        test_configuration,
        test_logging_setup
    ]

    results = []
    for test in tests:
        results.append(test())

    print("\n" + "=" * 60)
    print("📊 Test Results:")
    print(f"   Passed: {sum(results)}/{len(results)}")

    if all(results):
        print("🎉 All tests passed! Project structure is valid.")
        return 0
    else:
        print("❌ Some tests failed. Please check the errors above.")
        return 1

if __name__ == "__main__":
    sys.exit(main())