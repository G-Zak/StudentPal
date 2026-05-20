# Maps and Events

StudentPal offers location-aware study spot discovery and event discovery inside the app.

## Maps integration

The primary map implementation lives in `ExploreFragment`.

### Key map features

- Uses Google Maps via `SupportMapFragment`.
- Initializes the Places API with `BuildConfig.MAPS_API_KEY`.
- Requests `ACCESS_FINE_LOCATION` and uses `FusedLocationProviderClient` to get the user's last known location.
- If location is available, the map centers on the user and fetches nearby study places.
- If location is unavailable, the app falls back to the stored city (`Casablanca` by default).

### Nearby study spots

- The app fetches places from the Google Places Nearby Search API.
- Supported types include `library`, `cafe`, and `coworking_space`.
- Results are deduplicated and sorted by distance.
- Place cards are rendered in a list and as map markers.
- Users can request directions or save favorite locations.

### Map UI behavior

- The map enables zoom controls, compass, and normal map type.
- Clicking info windows can trigger save or open actions.
- A custom `ExploreInfoWindowAdapter` is used for marker popups.

## Events feed

`ExploreFragment` also loads events from Firestore.

- Queries `events` where `city` matches the user's city and `date` is in the future.
- Constructs `EventCard` objects with fields like `title`, `description`, `venueName`, `price`, and `attendees`.
- Events appear alongside place recommendations in the explore feed.
- Users can save events and open `EventDetailActivity` for more information.

## Event creation and feed updates

- The fragment listens for results from `AddEventBottomSheetDialogFragment`.
- When a new event is saved, `loadCurrentLocationAndPlaces()` refreshes the UI.

## Notes

This module combines offline Firestore event discovery with online Google Maps/Places requests to provide a hybrid experience for study location planning and event discovery.
