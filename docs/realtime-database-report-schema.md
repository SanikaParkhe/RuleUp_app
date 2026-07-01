# RuleUp Realtime Database Report Schema

Path: `reports/{pushId}`

Each report node must include the following fields:

- `userId`: String (Firebase Auth UID)
- `type`: String (`Garbage` | `Pothole` | `Traffic` | `Noise`)
- `latitude`: Double
- `longitude`: Double
- `description`: String (optional, can be empty)
- `imageUrl`: String (Firebase Storage download URL, empty string if no image)
- `timestamp`: Long (`System.currentTimeMillis()`)
- `address`: String (human-readable address from reverse geocoding)
- `status`: String (always `open` on creation)

Rules to configure in Firebase Realtime Database:

```json
{
  "rules": {
    "reports": {
      ".read": "auth != null",
      "$reportId": {
        ".write": "auth != null",
        ".validate": "newData.hasChildren(['userId','type','latitude','longitude','timestamp'])"
      }
    }
  }
}
```
