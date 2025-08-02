# Storage Service API Documentation

## Overview
The Storage Service is a RESTful API built with Spring Boot that provides file storage capabilities using MinIO object storage. It supports file upload, download URL generation, and file deletion operations.

**Base URL:** `http://localhost:9003`  
**API Version:** v1  
**Content-Type:** `application/json` (except for file uploads)

---

## Authentication
The API supports optional authentication via headers:
- `Authorization: Bearer <token>` - JWT token for authentication
- `X-User-ID: <userId>` - User identifier for file organization

---

## Endpoints

### 1. Upload File

**Endpoint:** `POST /api/files/upload`

**Description:** Uploads a file to MinIO storage and returns a downloadable URL.

**Content-Type:** `multipart/form-data`

**Headers:**
```http
Authorization: Bearer <token> (optional)
X-User-ID: <userId> (optional, defaults to "anonymous")
```

**Request Parameters:**
- `file` (required): The file to upload (multipart file)
- `fileType` (required): Category/type of the file (e.g., "images", "documents", "videos")

**Example Request:**
```bash
curl -X POST http://localhost:9003/api/files/upload \
  -H "Authorization: Bearer your-jwt-token" \
  -H "X-User-ID: user123" \
  -F "file=@photo.jpg" \
  -F "fileType=images"
```

**Success Response (200 OK):**
```json
{
  "objectName": "user123/images/a1b2c3d4-e5f6-7890-abcd-ef1234567890.jpg",
  "downloadUrl": "http://localhost:7000/storage-bucket/user123/images/a1b2c3d4-e5f6-7890-abcd-ef1234567890.jpg?X-Amz-Algorithm=AWS4-HMAC-SHA256&X-Amz-Credential=...",
  "message": "File uploaded successfully"
}
```

**Error Response (500 Internal Server Error):**
```json
{
  "error": "Failed to upload file: Connection refused"
}
```

---

### 2. Get File Download URL

**Endpoint:** `GET /api/files/url/{objectName}`

**Description:** Generates a presigned download URL for an existing file (expires in 7 days).

**Headers:**
```http
Authorization: Bearer <token> (optional)
```

**Path Parameters:**
- `objectName` (required): The object name returned from upload

**Example Request:**
```bash
curl -X GET http://localhost:9003/api/files/url/user123/images/uuid-filename.jpg \
  -H "Authorization: Bearer your-jwt-token"
```

**Success Response (200 OK):**
```json
{
  "objectName": "user123/images/uuid-filename.jpg",
  "downloadUrl": "http://localhost:7000/storage-bucket/user123/images/uuid-filename.jpg?X-Amz-Algorithm=...",
  "expiresIn": "7 days"
}
```

**Error Response (500 Internal Server Error):**
```json
{
  "error": "Failed to generate download URL: Object not found"
}
```

---

### 3. Get File Download URL with Custom Expiry

**Endpoint:** `GET /api/files/url/{objectName}/{expiryHours}`

**Description:** Generates a presigned download URL with custom expiration time.

**Headers:**
```http
Authorization: Bearer <token> (optional)
```

**Path Parameters:**
- `objectName` (required): The object name returned from upload
- `expiryHours` (required): Expiration time in hours (1-168)

**Example Request:**
```bash
curl -X GET http://localhost:9003/api/files/url/user123/images/uuid-filename.jpg/24 \
  -H "Authorization: Bearer your-jwt-token"
```

**Success Response (200 OK):**
```json
{
  "objectName": "user123/images/uuid-filename.jpg",
  "downloadUrl": "http://localhost:7000/storage-bucket/user123/images/uuid-filename.jpg?X-Amz-Algorithm=...",
  "expiresIn": "24 hours"
}
```

---

### 4. Delete File

**Endpoint:** `DELETE /api/files/delete`

**Description:** Permanently deletes a file from MinIO storage.

**Headers:**
```http
Content-Type: application/json
Authorization: Bearer <token> (optional)
X-User-ID: <userId> (optional, used for authorization)
```

**Request Body:**
```json
{
  "objectName": "user123/images/uuid-filename.jpg"
}
```

**Example Request:**
```bash
curl -X DELETE http://localhost:9003/api/files/delete \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer your-jwt-token" \
  -H "X-User-ID: user123" \
  -d '{
    "objectName": "user123/images/uuid-filename.jpg"
  }'
```

**Success Response (200 OK):**
```json
{
  "message": "File deleted successfully",
  "deletedObject": "user123/images/uuid-filename.jpg"
}
```

**Error Responses:**

*Missing Object Name (400 Bad Request):*
```json
{
  "error": "Object name is required"
}
```

*Unauthorized (403 Forbidden):*
```json
{
  "error": "Unauthorized: Cannot delete file belonging to another user"
}
```

*File Not Found (500 Internal Server Error):*
```json
{
  "error": "Failed to delete file: Object not found"
}
```

---

### 5. Health Check

**Endpoint:** `GET /actuator/health`

**Description:** Returns the health status of the service.

**Example Request:**
```bash
curl -X GET http://localhost:9003/actuator/health
```

**Success Response (200 OK):**
```json
{
  "status": "UP"
}
```

---

## File Naming Convention

Files are stored with the following naming pattern:
```
{userId}/{fileType}/{uuid}-{originalFilename}
```

**Example:**
- Original: `photo.jpg`
- Stored as: `user123/images/a1b2c3d4-e5f6-7890-abcd-ef1234567890.jpg`

This ensures:
- **User Isolation**: Files are organized by user
- **Category Organization**: Files are grouped by type
- **Unique Names**: UUID prevents filename conflicts
- **Original Name Preservation**: Original filename is maintained for reference

---

## Security Features

### User Authorization
- Users can only delete files they own (based on `X-User-ID` header)
- File paths must start with the user's ID to prevent unauthorized access

### Presigned URLs
- URLs are temporary and expire automatically
- Default expiry: 7 days
- Custom expiry: 1-168 hours
- Direct access to MinIO without exposing credentials

---

## Error Handling

All endpoints return consistent error responses:

**Error Response Format:**
```json
{
  "error": "Descriptive error message"
}
```

**Common HTTP Status Codes:**
- `200 OK` - Request successful
- `400 Bad Request` - Invalid request parameters
- `403 Forbidden` - Unauthorized access
- `500 Internal Server Error` - Server or MinIO connection issues

---

## Integration Examples

### Node.js Integration
```javascript
const FormData = require('form-data');
const fetch = require('node-fetch');

// Upload file
async function uploadFile(filePath, userId, fileType, token) {
  const form = new FormData();
  form.append('file', fs.createReadStream(filePath));
  form.append('fileType', fileType);
  
  const response = await fetch('http://localhost:9003/api/files/upload', {
    method: 'POST',
    headers: {
      'Authorization': `Bearer ${token}`,
      'X-User-ID': userId
    },
    body: form
  });
  
  return response.json();
}

// Delete file
async function deleteFile(objectName, token, userId) {
  const response = await fetch('http://localhost:9003/api/files/delete', {
    method: 'DELETE',
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${token}`,
      'X-User-ID': userId
    },
    body: JSON.stringify({ objectName })
  });
  
  return response.json();
}
```

### Python Integration
```python
import requests

# Upload file
def upload_file(file_path, user_id, file_type, token):
    with open(file_path, 'rb') as f:
        files = {'file': f}
        data = {'fileType': file_type}
        headers = {
            'Authorization': f'Bearer {token}',
            'X-User-ID': user_id
        }
        
        response = requests.post(
            'http://localhost:9003/api/files/upload',
            files=files,
            data=data,
            headers=headers
        )
        
        return response.json()

# Get download URL
def get_download_url(object_name, token):
    headers = {'Authorization': f'Bearer {token}'}
    response = requests.get(
        f'http://localhost:9003/api/files/url/{object_name}',
        headers=headers
    )
    return response.json()
```

---

## Configuration

### Environment Variables
- `MINIO_ENDPOINT` - MinIO server endpoint (default: http://localhost:7000)
- `MINIO_ACCESS_KEY` - MinIO access key (default: minioadmin)
- `MINIO_SECRET_KEY` - MinIO secret key (default: minioadmin)
- `MINIO_BUCKET_NAME` - Storage bucket name (default: test)

### Application Properties
```properties
server.port=9003
minio.endpoint=http://localhost:7000
minio.access-key=minioadmin
minio.secret-key=minioadmin
minio.bucket-name=test
```

---

## Docker Usage

**Build and Run:**
```bash
# Build Docker image
docker build -t storage-service .

# Run container
docker run -p 9003:9003 \
  -e MINIO_ENDPOINT=http://your-minio:9000 \
  -e MINIO_ACCESS_KEY=your-access-key \
  -e MINIO_SECRET_KEY=your-secret-key \
  storage-service
```

**Health Check:**
```bash
# Check if service is running
curl http://localhost:9003/actuator/health
```

---

## Troubleshooting

### Common Issues

**1. Connection Refused**
- Check if MinIO is running
- Verify MinIO endpoint URL
- Ensure network connectivity

**2. Unauthorized Access**
- Verify MinIO credentials
- Check bucket permissions
- Validate access/secret keys

**3. File Not Found**
- Confirm object name is correct
- Check if file was successfully uploaded
- Verify bucket name configuration

**4. Presigned URL Not Working**
- Check URL expiration time
- Verify MinIO accessibility
- Ensure bucket is not private

---

*This documentation covers Storage Service API v1. For updates and changes, please refer to the latest version.*
