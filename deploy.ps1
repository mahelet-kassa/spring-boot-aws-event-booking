# Event Booking System Deployment Script (PowerShell)
# This script deploys the entire infrastructure and services

param(
    [string]$Environment = "production",
    [string]$Region = "us-east-1"
)

$StackName = "event-booking-system-$Environment"

Write-Host "🚀 Deploying Event Booking System" -ForegroundColor Green
Write-Host "Environment: $Environment"
Write-Host "Region: $Region"
Write-Host "Stack Name: $StackName"

# Check if AWS CLI is installed
try {
    aws --version | Out-Null
} catch {
    Write-Host "❌ AWS CLI is not installed. Please install it first." -ForegroundColor Red
    exit 1
}

# Check if Docker is installed
try {
    docker --version | Out-Null
} catch {
    Write-Host "❌ Docker is not installed. Please install it first." -ForegroundColor Red
    exit 1
}

# Prompt for required parameters
$DBPassword = Read-Host "Enter database password" -AsSecureString
$DBPasswordPlain = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
    [Runtime.InteropServices.Marshal]::SecureStringToBSTR($DBPassword)
)
$NotificationEmail = Read-Host "Enter notification email"
$AWSAccountID = Read-Host "Enter AWS Account ID"

# Build and push Docker images
Write-Host "📦 Building Docker images..." -ForegroundColor Yellow

Set-Location event-service
docker build -t event-service:latest .
docker tag event-service:latest "$AWSAccountID.dkr.ecr.$Region.amazonaws.com/event-service:latest"
Set-Location ..

Set-Location booking-processor
docker build -t booking-processor:latest .
docker tag booking-processor:latest "$AWSAccountID.dkr.ecr.$Region.amazonaws.com/booking-processor:latest"
Set-Location ..

# Login to ECR
Write-Host "🔐 Logging into ECR..." -ForegroundColor Yellow
$ecrPassword = aws ecr get-login-password --region $Region
$ecrPassword | docker login --username AWS --password-stdin "$AWSAccountID.dkr.ecr.$Region.amazonaws.com"

# Create ECR repositories if they don't exist
Write-Host "📝 Creating ECR repositories..." -ForegroundColor Yellow
try {
    aws ecr describe-repositories --repository-names event-service --region $Region 2>$null
} catch {
    aws ecr create-repository --repository-name event-service --region $Region
}

try {
    aws ecr describe-repositories --repository-names booking-processor --region $Region 2>$null
} catch {
    aws ecr create-repository --repository-name booking-processor --region $Region
}

# Push images
Write-Host "⬆️  Pushing Docker images..." -ForegroundColor Yellow
docker push "$AWSAccountID.dkr.ecr.$Region.amazonaws.com/event-service:latest"
docker push "$AWSAccountID.dkr.ecr.$Region.amazonaws.com/booking-processor:latest"

# Deploy CloudFormation stack
Write-Host "☁️  Deploying CloudFormation stack..." -ForegroundColor Yellow

$stackExists = aws cloudformation describe-stacks --stack-name $StackName --region $Region 2>$null

if ($stackExists) {
    Write-Host "Updating existing stack..." -ForegroundColor Yellow
    aws cloudformation update-stack `
        --stack-name $StackName `
        --template-body file://cloudformation/main.yml `
        --parameters `
            ParameterKey=Environment,ParameterValue=$Environment `
            ParameterKey=DBPassword,ParameterValue=$DBPasswordPlain `
            ParameterKey=NotificationEmail,ParameterValue=$NotificationEmail `
            ParameterKey=EventServiceImageUri,ParameterValue="$AWSAccountID.dkr.ecr.$Region.amazonaws.com/event-service:latest" `
            ParameterKey=BookingProcessorImageUri,ParameterValue="$AWSAccountID.dkr.ecr.$Region.amazonaws.com/booking-processor:latest" `
        --capabilities CAPABILITY_NAMED_IAM `
        --region $Region
    
    Write-Host "⏳ Waiting for stack update to complete..." -ForegroundColor Yellow
    aws cloudformation wait stack-update-complete --stack-name $StackName --region $Region
} else {
    Write-Host "Creating new stack..." -ForegroundColor Yellow
    aws cloudformation create-stack `
        --stack-name $StackName `
        --template-body file://cloudformation/main.yml `
        --parameters `
            ParameterKey=Environment,ParameterValue=$Environment `
            ParameterKey=DBPassword,ParameterValue=$DBPasswordPlain `
            ParameterKey=NotificationEmail,ParameterValue=$NotificationEmail `
            ParameterKey=EventServiceImageUri,ParameterValue="$AWSAccountID.dkr.ecr.$Region.amazonaws.com/event-service:latest" `
            ParameterKey=BookingProcessorImageUri,ParameterValue="$AWSAccountID.dkr.ecr.$Region.amazonaws.com/booking-processor:latest" `
        --capabilities CAPABILITY_NAMED_IAM `
        --region $Region
    
    Write-Host "⏳ Waiting for stack creation to complete..." -ForegroundColor Yellow
    aws cloudformation wait stack-create-complete --stack-name $StackName --region $Region
}

# Get outputs
Write-Host "✅ Deployment complete!" -ForegroundColor Green
Write-Host ""
Write-Host "📊 Stack Outputs:" -ForegroundColor Cyan
aws cloudformation describe-stacks `
    --stack-name $StackName `
    --region $Region `
    --query 'Stacks[0].Outputs' `
    --output table

Write-Host ""
Write-Host "🎉 Event Booking System is now deployed!" -ForegroundColor Green
Write-Host "API Endpoint: Check CloudFormation outputs for APIEndpoint" -ForegroundColor Cyan

