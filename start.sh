#!/bin/bash

# Build and run the Storage Service with Docker Compose

echo "🚀 Starting Storage Service with MinIO..."

# Build the Docker image
echo "📦 Building Docker image..."
docker-compose build

# Start all services
echo "🔄 Starting services..."
docker-compose up -d

# Wait for services to be ready
echo "⏳ Waiting for services to start..."
sleep 10

# Check service status
echo "📊 Service Status:"
docker-compose ps

echo ""
echo "✅ Services are starting up!"
echo ""
echo "🔗 Access URLs:"
echo "   • Storage Service: http://localhost:9003"
echo "   • MinIO Console: http://localhost:7001 (admin/minioadmin)"
echo "   • MinIO API: http://localhost:7000"
echo "   • Health Check: http://localhost:9003/actuator/health"
echo ""
echo "📋 Useful commands:"
echo "   • View logs: docker-compose logs -f storage-service"
echo "   • Stop services: docker-compose down"
echo "   • Rebuild: docker-compose build --no-cache"
