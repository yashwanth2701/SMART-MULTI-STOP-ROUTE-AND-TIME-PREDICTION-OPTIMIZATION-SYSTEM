# Smart Multi-Stop Route and Time Prediction Optimization System

Existing route optimization is retained. The new free ML travel-time prediction module is in `ml-service/`.

Read `ml-service/README.md` for setup, Google Maps reference-data collection (manual; no Google API), training, and run instructions.

**Accuracy note:** the model only becomes a trained ML predictor after it has been trained on real Google Maps reference observations. Before that, the application clearly labels its displayed OSRM duration as a baseline.

## Collecting Google Maps reference observations

1. Start MongoDB, the Spring Boot backend, the Python ML service, and the React frontend as usual.
2. Optimize a route. The backend response now includes `mlInput`, containing the exact nine feature values sent to the ML service (including the OSRM route-summary distance and duration).
3. Open the optimized route in Google Maps. Check the driving duration for the same origin, same priority-aware stop order, and same travel mode.
4. In the result panel, enter the Google Maps duration in minutes and select **Save training data**. The observation is appended to `ml-service/training_data.csv`.
5. Collect at least 30 valid real observations before training; 100–200+ across different routes, times, traffic and weather conditions are preferable.
6. From the `ml-service` folder with its virtual environment activated, run `python train_model.py`. Restart the ML service afterward so it loads the newly trained model.

Do not enter estimated or invented Google Maps times. Record the time shown for the exact route and conditions. The collector stores a reference observation; it does not scrape Google Maps automatically.
