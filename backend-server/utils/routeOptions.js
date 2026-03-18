const https = require("https");

const GOOGLE_ROUTES_API_KEY = process.env.GOOGLE_MAPS_API_KEY;

/**
 * Call Google Routes API and return up to 3 route alternatives.
 *
 * @param {{ lat: number, lng: number }} origin
 * @param {{ lat: number, lng: number }} destination
 * @param {{ avoidTolls?: boolean, avoidHighways?: boolean }} options
 * @returns {Promise<Array>}
 */
async function getRouteOptions(origin, destination, options = {}) {
    if (!GOOGLE_ROUTES_API_KEY) {
        throw Object.assign(
            new Error("GOOGLE_MAPS_API_KEY is not set in environment variables"),
            { status: 500 }
        );
    }

    const { avoidTolls = false, avoidHighways = false } = options;

    const body = JSON.stringify({
        origin: {
            location: {
                latLng: { latitude: origin.lat, longitude: origin.lng },
            },
        },
        destination: {
            location: {
                latLng: { latitude: destination.lat, longitude: destination.lng },
            },
        },
        travelMode: "DRIVE",
        routingPreference: "TRAFFIC_AWARE",
        computeAlternativeRoutes: true,
        routeModifiers: {
            avoidTolls,
            avoidHighways,
        },
        polylineEncoding: "ENCODED_POLYLINE",
    });

    const apiResponse = await new Promise((resolve, reject) => {
        const req = https.request(
            {
                hostname: "routes.googleapis.com",
                path: "/directions/v2:computeRoutes",
                method: "POST",
                headers: {
                    "Content-Type": "application/json",
                    "X-Goog-Api-Key": GOOGLE_ROUTES_API_KEY,
                    "X-Goog-FieldMask":
                        "routes.duration,routes.distanceMeters,routes.polyline.encodedPolyline",
                },
            },
            (res) => {
                let data = "";
                res.on("data", (chunk) => (data += chunk));
                res.on("end", () => {
                    try {
                        resolve({ status: res.statusCode, body: JSON.parse(data) });
                    } catch (e) {
                        reject(new Error("Failed to parse Google Routes API response"));
                    }
                });
            }
        );
        req.on("error", reject);
        req.write(body);
        req.end();
    });

    if (apiResponse.status !== 200 || !apiResponse.body.routes) {
        const msg =
            apiResponse.body?.error?.message ||
            "Google Routes API request failed";
        throw Object.assign(new Error(msg), { status: 502 });
    }

    const BASE_FARE = 50;          // BDT base fare
    const PER_KM_RATE = 15;        // BDT per km

    return apiResponse.body.routes.map((route, index) => {
        const distanceKm = (route.distanceMeters || 0) / 1000;
        const durationSeconds = parseInt(route.duration?.replace("s", "") || "0", 10);
        const estimatedFare = Math.round(BASE_FARE + distanceKm * PER_KM_RATE);

        return {
            index,
            encoded_polyline: route.polyline?.encodedPolyline || "",
            distance_m: route.distanceMeters || 0,
            duration_s: durationSeconds,
            estimated_fare: estimatedFare,
        };
    });
}

module.exports = { getRouteOptions };
