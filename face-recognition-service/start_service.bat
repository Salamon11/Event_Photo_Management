@echo off
echo Starting Face Recognition Service...
echo Make sure you have Python 3.8+ installed and the required packages.

:: Create virtual environment if it doesn't exist
if not exist "venv" (
    echo Creating virtual environment...
    python -m venv venv
)

:: Activate virtual environment
call venv\Scripts\activate

:: Install requirements
echo Installing requirements...
pip install -r requirements.txt

:: Start the service
echo Starting service on port 5000...
python main.py