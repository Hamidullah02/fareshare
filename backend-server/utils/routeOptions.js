/**
 * Google Routes API — Compute Route Options
 * Calls computeRoutes with alternativeRoutes enabled
 * and returns parsed route options with fare estimates.
 */

const ROUTES_API_URL =
    "https://routes.googleapis.com/directions/v2:computeRoutes";

// ── Fare estimation constants (BDT) ──────────────────────────────
const BASE_FARE = 30;        // flat base fare
const PER_KM_RATE = 12;      // per-kilometre charge
const MIN_FARE = 50;         // minimum fare floor

/**
 * Fetch route options from Google Routes API.
 *
 * @param {{ lat: number, lng: number }} origin
 * @param {{ lat: number, lng: number }} destination
 * @param {{ avoidTolls?: boolean, avoidHighways?: boolean }} prefs
 * @returns {Promise<Array>} parsed route option objects
 */
async function getRouteOptions(origin, destination, prefs = {}) {
    const apiKey = process.env.GOOGLE_MAPS_API_KEY;
    if (!apiKey) {
        throw Object.assign(
            new Error("GOOGLE_MAPS_API_KEY is not set in .env"),
            { status: 500 }
        );
    }

    const body = {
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
            avoidTolls: prefs.avoidTolls || false,
            avoidHighways: prefs.avoidHighways || false,
            avoidFerries: false,
        },
        languageCode: "en",
        units: "METRIC",
    };

    const fieldMask = [
        "routes.duration",
        "routes.distanceMeters",
        "routes.polyline.encodedPolyline",
        "routes.description",
        "routes.routeLabels",
    ].join(",");

    const response = await fetch(ROUTES_API_URL, {
        method: "POST",
        headers: {
            "Content-Type": "application/json",
            "X-Goog-Api-Key": apiKey,
            "X-Goog-FieldMask": fieldMask,
        },
        body: JSON.stringify(body),
    });

    const data = await response.json();

    if (!response.ok) {
        const msg =
            data?.error?.message || `Routes API error (${response.status})`;
        throw Object.assign(new Error(msg), { status: response.status });
    }

    if (!data.routes || data.routes.length === 0) {
        throw Object.assign(
            new Error("No routes found between the given locations"),
            { status: 404 }
        );
    }

    // ── Parse & enrich each route ────────────────────────────────
    return data.routes.map((route, index) => {
        const durationSec = parseInt(route.duration?.replace("s", "") || "0");
        const distanceM = route.distanceMeters || 0;
        const distanceKm = +(distanceM / 1000).toFixed(1);
        const durationMin = Math.round(durationSec / 60);

        // Fare estimate
        const fare = Math.max(
            MIN_FARE,
            Math.round(BASE_FARE + distanceKm * PER_KM_RATE)
        );

        return {
            routeIndex: index,
            description: route.description || `Route ${index + 1}`,
            labels: route.routeLabels || [],
            duration: route.duration,
            durationMinutes: durationMin,
            distanceMeters: distanceM,
            distanceKm,
            encodedPolyline: route.polyline?.encodedPolyline || "",
            estimatedFare: fare,
        };
    });
}

module.exports = { getRouteOptions };
