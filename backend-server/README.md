# FareShare API — Developer Reference

**Base URL:** `https://fareshare-xqua.onrender.com`  
**Format:** All requests and responses are JSON unless noted (file uploads use `multipart/form-data`).  
**Authentication:** Bearer token required on all endpoints marked 🔒. Pass in the `Authorization` header:
```
Authorization: Bearer <access_token>
```

---

## Authentication Flow

```
1. Send Firebase phone number → get OTP (done client-side via Firebase SDK)
2. Verify OTP with Firebase → get Firebase ID token
3. POST /api/auth/session  { firebaseToken }  → get access_token + refresh_token
4. Use access_token on every 🔒 endpoint (expires in 15 min)
5. When expired → POST /api/auth/refresh  { refreshToken }  → new access_token
6. On logout → POST /api/auth/logout  { refreshToken }
```

---

## Auth Endpoints

### POST `/api/auth/session` — Login
Exchange a Firebase ID token for JWT tokens.

**Request:**
```json
{ "firebaseToken": "eyJhbGci..." }
```

**Response `200`:**
```json
{
  "accessToken": "eyJhbGci...",
  "refreshToken": "eyJhbGci...",
  "user": {
    "id": "uuid",
    "phone_number": "+8801XXXXXXXXX",
    "full_name": null,
    "nid_status": "not_submitted",
    "trust_score": 100,
    "profile_complete": false
  }
}
```

**Errors:** `400` missing token · `401` invalid Firebase token · `403` user blocked

---

### POST `/api/auth/refresh` — Refresh Access Token
**Request:**
```json
{ "refreshToken": "eyJhbGci..." }
```

**Response `200`:**
```json
{ "accessToken": "eyJhbGci..." }
```

**Errors:** `401` expired or invalid refresh token

---

### POST `/api/auth/logout` — Logout
Revokes the refresh token. Always call this on sign-out.

**Request:**
```json
{ "refreshToken": "eyJhbGci..." }
```

**Response `200`:**
```json
{ "message": "Logged out" }
```

---

## User Endpoints 🔒

### GET `/api/users/me` — Get My Profile

**Response `200`:**
```json
{
  "id": "uuid",
  "firebase_uid": "...",
  "phone_number": "+8801XXXXXXXXX",
  "full_name": "Rahul Ahmed",
  "gender": "male",
  "date_of_birth": "1998-05-14",
  "community_tag": "BUET",
  "profile_photo_url": "https://...",
  "nid_status": "verified",
  "trust_score": 87.5,
  "profile_complete": true,
  "role": "user",
  "created_at": "2026-01-01T00:00:00Z"
}
```

`nid_status` values: `"not_submitted"` · `"pending"` · `"verified"` · `"rejected"`

---

### PATCH `/api/users/me` — Update My Profile

**Request (all fields optional):**
```json
{
  "full_name": "Rahul Ahmed",
  "gender": "male",
  "date_of_birth": "1998-05-14",
  "community_tag": "BUET"
}
```
`gender` accepts: `"male"` · `"female"` · `"other"`  
`date_of_birth` format: `"YYYY-MM-DD"` · must be 16+ years old

**Response `200`:** Updated user object (same shape as GET /me)

---

### POST `/api/users/me/photo` — Upload Profile Photo
**Content-Type:** `multipart/form-data`  
**Field:** `image` (JPEG/PNG, max 5 MB)

**Response `200`:**
```json
{ "profile_photo_url": "https://..." }
```

---

### POST `/api/users/me/nid` — Upload NID Photos
**Content-Type:** `multipart/form-data`  
**Fields:** `front` and `back` (JPEG/PNG, max 5 MB each)

**Response `200`:**
```json
{ "message": "NID uploaded, pending review", "nid_status": "pending" }
```

---

### POST `/api/users/me/selfie` — Upload Selfie
**Content-Type:** `multipart/form-data`  
**Field:** `selfie` (JPEG/PNG, max 5 MB)

**Response `200`:**
```json
{ "selfie_url": "https://..." }
```

---

### POST `/api/users/me/fcm-token` — Register FCM Token
Send after login so the server can push notifications to this device.

**Request:**
```json
{ "fcmToken": "fcm-device-token-string" }
```

**Response `200`:**
```json
{ "message": "FCM token saved" }
```

---

### GET `/api/users/me/emergency-contacts` — List Emergency Contacts

**Response `200`:**
```json
[
  { "id": "uuid", "name": "Mum", "phone": "+8801XXXXXXXXX", "relation": "mother" }
]
```

---

### POST `/api/users/me/emergency-contacts` — Add Emergency Contact

**Request:**
```json
{ "name": "Mum", "phone": "+8801XXXXXXXXX", "relation": "mother" }
```

**Response `201`:** Created contact object

---

### DELETE `/api/users/me/emergency-contacts/:id` — Remove Emergency Contact

**Response `200`:**
```json
{ "message": "Contact removed" }
```

---

### GET `/api/users/:id/public` — Get Public Profile (read-only)
Safe subset — no private data.

**Response `200`:**
```json
{
  "id": "uuid",
  "full_name": "Rahul Ahmed",
  "profile_photo_url": "https://...",
  "nid_status": "verified",
  "trust_score": 87.5,
  "gender": "male",
  "community_tag": "BUET"
}
```

---

## Ride Endpoints 🔒

### POST `/api/rides` — Create a Ride
Creator posts a new ride offer.

**Request:**
```json
{
  "pickup_address": "Mirpur-10, Dhaka",
  "pickup_lat": 23.8103,
  "pickup_lng": 90.3690,
  "destination_address": "Motijheel, Dhaka",
  "destination_lat": 23.7220,
  "destination_lng": 90.4185,
  "encoded_polyline": "abc123...",
  "vehicle_type": "CNG",
  "max_passengers": 2,
  "estimated_fare": 150,
  "scheduled_at": "2026-03-07T08:30:00Z",
  "gender_preference": "any",
  "community_only": false,
  "notes": "No smoking please"
}
```

`vehicle_type` values: `"CNG"` · `"Car"` · `"Bike"` · `"Rickshaw"` · `"EasyBike"`  
`gender_preference` values: `"any"` · `"male"` · `"female"`  
`encoded_polyline`: Get this from the Google Maps Directions API response (`routes[0].overview_polyline.points`)

**Response `201`:**
```json
{ "message": "Ride created", "ride": { ...ride object... } }
```

---

### GET `/api/rides/nearby` — Get Nearby Rides

**Query params:**
| Param | Type | Description |
|---|---|---|
| `lat` | float | User's latitude |
| `lng` | float | User's longitude |
| `radius` | int | Search radius in metres (default: 2000) |

**Example:** `GET /api/rides/nearby?lat=23.8103&lng=90.369&radius=2000`

**Response `200`:** Array of ride objects (see ride shape below)

---

### GET `/api/rides/mine` — Get My Rides
Returns all rides the user created OR joined (approved).

**Response `200`:** Array of ride objects

---

### GET `/api/rides/:id` — Get Ride by ID

**Response `200`:** Single ride object including `passengers` array

---

### PATCH `/api/rides/:id` — Update Ride Details
Creator only. Only allowed when status is `OPEN`.

**Request (all optional):**
```json
{
  "scheduled_at": "2026-03-07T09:00:00Z",
  "estimated_fare": 180,
  "notes": "Updated note"
}
```

**Response `200`:** Updated ride object

---

### DELETE `/api/rides/:id` — Cancel Ride
Creator only. Sets status to `CANCELLED`.

**Response `200`:**
```json
{ "message": "Ride cancelled" }
```

---

### PATCH `/api/rides/:id/lock` — Lock / Start Ride
Creator only. Call when departing. Sets status to `LOCKED` (no new passengers can join).

**Response `200`:**
```json
{ "message": "Ride locked" }
```

---

### PATCH `/api/rides/:id/complete` — Complete Ride
Creator only. Sets status to `COMPLETED`. This triggers the rating flow.

**Response `200`:**
```json
{ "message": "Ride completed" }
```

---

### POST `/api/rides/:id/join` — Request to Join a Ride
Passenger requests to join. Creator must approve.

**Request:**
```json
{
  "pickup_lat": 23.8200,
  "pickup_lng": 90.3700
}
```
The pickup coordinates are where the passenger wants to be picked up (must be within the route corridor).

**Response `201`:**
```json
{ "message": "Join request sent" }
```

**Errors:** `400` already joined · `400` pickup too far from route · `403` gender/community mismatch · `409` ride full

---

### DELETE `/api/rides/:id/leave` — Leave a Ride
Passenger cancels their own request (any status).

**Response `200`:**
```json
{ "message": "Left ride" }
```

---

### GET `/api/rides/:id/join` — Get Join Requests
Creator only. Lists all join requests for a ride.

**Response `200`:** Array of passenger objects (see passenger shape below)

---

### POST `/api/rides/:id/join/:reqId/approve` — Approve a Join Request
Creator only.

**Response `200`:**
```json
{ "message": "Passenger approved" }
```

---

### POST `/api/rides/:id/join/:reqId/reject` — Reject a Join Request
Creator only.

**Response `200`:**
```json
{ "message": "Passenger rejected" }
```

---

### POST `/api/rides/:id/rate` — Rate Co-Riders
Call after ride is `COMPLETED`. Rate all co-riders in one request.

**Request:**
```json
{
  "ratings": [
    { "ratee_id": "uuid-of-user", "score": 5 },
    { "ratee_id": "uuid-of-user-2", "score": 4 }
  ]
}
```
`score`: integer `1` to `5`.  
Each user can only rate a given ride once. Ratings update the recipient's `trust_score`.

**Response `200`:**
```json
{ "message": "Ratings submitted" }
```

---

## Data Shapes

### Ride Object
```json
{
  "id": "uuid",
  "creator_id": "uuid",
  "status": "OPEN",
  "vehicle_type": "CNG",
  "pickup_address": "Mirpur-10, Dhaka",
  "pickup_lat": 23.8103,
  "pickup_lng": 90.3690,
  "destination_address": "Motijheel, Dhaka",
  "destination_lat": 23.7220,
  "destination_lng": 90.4185,
  "max_passengers": 2,
  "approved_count": 1,
  "estimated_fare": 150,
  "fare_per_person": 75,
  "scheduled_at": "2026-03-07T08:30:00Z",
  "gender_preference": "any",
  "community_only": false,
  "notes": "No smoking",
  "creator_nid_status": "verified",
  "passengers": [ ...passenger objects... ],
  "created_at": "2026-03-06T12:00:00Z"
}
```

`status` values: `"OPEN"` · `"LOCKED"` · `"COMPLETED"` · `"CANCELLED"`

---

### Passenger Object
```json
{
  "id": "uuid",
  "user_id": "uuid",
  "full_name": "Rahul Ahmed",
  "profile_photo_url": "https://...",
  "nid_status": "verified",
  "trust_score": 87.5,
  "status": "approved",
  "pickup_lat": 23.8200,
  "pickup_lng": 90.3700,
  "joined_at": "2026-03-06T12:05:00Z"
}
```

`status` values: `"pending"` · `"approved"` · `"rejected"` · `"left"`

---

## Error Responses

All errors follow this shape:
```json
{ "message": "Human-readable error description" }
```

| Code | Meaning |
|---|---|
| `400` | Bad request — missing or invalid fields |
| `401` | Unauthorised — missing, expired, or invalid token |
| `403` | Forbidden — authenticated but not allowed (e.g. not the creator) |
| `404` | Resource not found |
| `409` | Conflict — duplicate action (e.g. already joined) |
| `429` | Rate limited — too many requests (auth endpoints) |
| `500` | Server error |

---

## Notes for Android Developers

- **Get `encoded_polyline`:** Call the Google Maps Directions API from the device, extract `routes[0].overview_polyline.points`, and send that string when creating a ride.
- **Token refresh:** When any 🔒 endpoint returns `401`, silently call `/api/auth/refresh` with the stored refresh token, update the stored access token, and retry the original request.
- **Trust Score:** Displayed out of 100. Colour coding suggestion: ≥ 80 = green, 50–79 = amber, < 50 = red.
- **Fare per person:** Always display `fare_per_person` to passengers. `estimated_fare` is the total — it's only relevant to the creator.
