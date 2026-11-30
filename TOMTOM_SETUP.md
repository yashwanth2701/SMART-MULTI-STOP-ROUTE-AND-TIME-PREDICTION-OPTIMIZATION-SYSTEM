# TomTom traffic-aware ETA setup

The existing priority-aware optimizer still chooses the stop sequence. The backend sends the origin followed by those stops, in exactly that order, to TomTom Routing API. TomTom is not asked to optimize or reorder the waypoints.

## Get an API key
1. Register/sign in: https://developer.tomtom.com/
2. Create an application and copy its API key.
3. Ensure Routing API is enabled for your plan.
4. Check current free usage and limits: https://docs.tomtom.com/pricing

## Windows PowerShell
Set the key in the backend terminal before starting Spring Boot:
```powershell
$env:TOMTOM_API_KEY="YOUR_TOMTOM_API_KEY"
cd backend
mvn spring-boot:run
```
For IntelliJ, add `TOMTOM_API_KEY` to the backend Run Configuration environment variables.

Never paste the key into source code, GitHub, screenshots or chat.

## Behavior
TomTom calculates a traffic-aware driving route with `traffic=true`, `departAt=now` and `routeType=fastest`. The UI displays TomTom duration, distance, no-traffic duration and traffic delay when returned. OSRM remains available as a baseline. Python ML is not required for this ETA.

TomTom's estimate may differ from Google Maps; exact matching is not guaranteed. If the API key is missing or invalid, the existing route optimization continues and the UI displays a clear status.
